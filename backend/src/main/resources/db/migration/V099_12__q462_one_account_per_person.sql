-- Q-462 (chủ dự án chốt 2026-11-29, bỏ FR-003 của 002): một người một tài khoản. Người vừa là nhân viên vừa là người
-- thân dùng một tài khoản STAFF liên kết cả hồ sơ nhân viên (008) và hồ sơ người thân (012); phiên lưu cổng đang chọn.
-- Đặt ở V099 vì phần gộp đọc staff_profile (008) và family_member (012). Cú pháp dùng được ở MySQL 8.0 và 8.4.

-- account: tài khoản STAFF được kèm family_member_id. Tài khoản người thân cũ đã gộp: Đã khóa nguyên nhân MERGED, bỏ
-- liên kết hồ sơ (hồ sơ chuyển sang tài khoản nhân viên), giữ dòng (FR-005) và ghi tài khoản nhận.
ALTER TABLE account
    MODIFY lock_cause ENUM ('MANUAL', 'RESIGNATION', 'EXPIRED_AFTER_RESIDENCY_END', 'RELATIONSHIP_ENDED',
        'RESIDENT_RESIDENCY_ENDED', 'RESIDENT_REQUESTED', 'WITH_REASON', 'FAMILY_REQUEST', 'MERGED') NULL,
    ADD COLUMN merged_into_account_id BIGINT NULL COMMENT 'Tài khoản đã nhận hồ sơ khi gộp (Q-462)' AFTER lock_cause,
    DROP CHECK chk_account_link;

ALTER TABLE account
    ADD CONSTRAINT chk_account_link CHECK (
        (type = 'STAFF' AND staff_id IS NOT NULL AND resident_id IS NULL)
            OR (type = 'FAMILY_MEMBER' AND staff_id IS NULL AND resident_id IS NULL
            AND (family_member_id IS NOT NULL OR lock_cause <=> 'MERGED'))
            OR (type = 'RESIDENT' AND resident_id IS NOT NULL AND staff_id IS NULL AND family_member_id IS NULL)),
    ADD CONSTRAINT chk_account_merged CHECK ((lock_cause <=> 'MERGED') = (merged_into_account_id IS NOT NULL));

-- Cổng đang chọn của phiên; NULL: tài khoản chỉ có một cổng (theo loại) hoặc chưa chọn.
ALTER TABLE login_session
    ADD COLUMN portal ENUM ('STAFF', 'FAMILY_MEMBER') NULL COMMENT 'Cổng đang chọn (Q-462)' AFTER channel;

-- Gộp dữ liệu cũ: cặp tài khoản nhân viên + tài khoản người thân có số điện thoại trùng (cùng khóa so số của FR-052a:
-- chỉ chữ số, đầu 84 của số 11 chữ số coi như 0). Chỉ gộp cặp một-một; số khớp nhiều tài khoản thì sửa dữ liệu.
CREATE TEMPORARY TABLE q462_merge AS
SELECT staff_account_id, family_account_id, family_member_id, family_status
FROM (SELECT s.id                                    AS staff_account_id,
             f.id                                    AS family_account_id,
             f.family_member_id,
             f.status                                AS family_status,
             COUNT(*) OVER (PARTITION BY s.id)       AS per_staff,
             COUNT(*) OVER (PARTITION BY f.id)       AS per_family
      FROM account s
               JOIN (SELECT id,
                            IF(LENGTH(d) = 11 AND d LIKE '84%', CONCAT('0', SUBSTRING(d, 3)), d) AS phone_key
                     FROM (SELECT id, REGEXP_REPLACE(normalized_phone, '[^0-9]', '') AS d
                           FROM staff_profile
                           WHERE normalized_phone IS NOT NULL) sd) sk ON sk.id = s.staff_id
               JOIN (SELECT id,
                            IF(LENGTH(d) = 11 AND d LIKE '84%', CONCAT('0', SUBSTRING(d, 3)), d) AS phone_key
                     FROM (SELECT id, REGEXP_REPLACE(phone_number, '[^0-9]', '') AS d
                           FROM family_member
                           WHERE phone_number IS NOT NULL) fd) fk ON fk.phone_key = sk.phone_key
               JOIN account f ON f.family_member_id = fk.id AND f.type = 'FAMILY_MEMBER'
      WHERE s.type = 'STAFF'
        AND s.family_member_id IS NULL
        AND sk.phone_key <> '') pairs
WHERE per_staff = 1
  AND per_family = 1;

-- Tài khoản người thân cũ: Đã khóa MERGED, bỏ liên kết, kết thúc phiên và quyền đang hiệu lực.
UPDATE account f JOIN q462_merge m ON m.family_account_id = f.id
SET f.family_member_id       = NULL,
    f.status                 = 'LOCKED',
    f.lock_cause             = 'MERGED',
    f.locked_until           = NULL,
    f.merged_into_account_id = m.staff_account_id,
    f.version                = f.version + 1,
    f.permission_version     = f.permission_version + 1;

UPDATE login_session ls JOIN q462_merge m ON m.family_account_id = ls.account_id
SET ls.ended_at   = UTC_TIMESTAMP(6),
    ls.end_reason = 'ACCOUNT_LEFT_ACTIVE'
WHERE ls.ended_at IS NULL;

UPDATE permission_assignment pa JOIN q462_merge m ON m.family_account_id = pa.account_id
SET pa.effective_to = UTC_TIMESTAMP(6)
WHERE pa.effective_to IS NULL;

INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, value, starts_at, actor_id, by_system,
                            details, unique_key)
SELECT 'M15.ACCOUNT', m.family_account_id, 'STATUS', 'M15', 'POINT', 'LOCKED', UTC_TIMESTAMP(6), NULL, TRUE,
       JSON_OBJECT('lockCause', 'MERGED', 'mergedIntoAccountId', m.staff_account_id),
       CONCAT('M15.ASH:', m.family_account_id, ':', DATE_FORMAT(UTC_TIMESTAMP(6), '%Y-%m-%dT%H:%i:%s.%f'))
FROM q462_merge m;

-- Tài khoản nhân viên nhận hồ sơ người thân; vai trò Người thân chỉ khi tài khoản cũ còn dùng được (chưa Đã khóa).
UPDATE account s JOIN q462_merge m ON m.staff_account_id = s.id
SET s.family_member_id   = m.family_member_id,
    s.version            = s.version + 1,
    s.permission_version = s.permission_version + 1;

INSERT INTO permission_assignment (kind, applies_to, account_id, role, effective_from, actor_id, reason)
SELECT 'ROLE_ASSIGNMENT', 'ACCOUNT', m.staff_account_id, 'AC-10', UTC_TIMESTAMP(6), NULL,
       CONCAT('Gộp tài khoản người thân ', m.family_account_id, ' (Q-462)')
FROM q462_merge m
WHERE m.family_status <> 'LOCKED';

DROP TEMPORARY TABLE q462_merge;
