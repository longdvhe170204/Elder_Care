-- Dữ liệu demo (chỉ profile demo; chủ dự án yêu cầu 2026-12-01):
--   1. Thêm 3 Điều dưỡng (demo.dieuduong6 → 8, 9026 → 9028, giấy phép NURSING_LICENSE) và 10 Nhân viên chăm sóc
--      (demo.chamsoc6 → 15, 9029 → 9038), mật khẩu chung "Demo2026!" như V900_15; tài khoản, vai trò, hồ sơ, bộ phận ghi
--      như V900_15.
--   2. Xếp vào mọi ca chưa kết thúc của Tầng 1 (9001): ca ngày 07:00–18:00 thêm 9026, 9027 và 9029 → 9034; ca đêm
--      18:00–07:00 thêm 9028 và 9035 → 9038.
--   3. Sửa phân công người cao tuổi trong ca: V900_29 dời giường (kèm người) sang tầng đúng mức chăm sóc nhưng không dời
--      phân công của V900_17, nên ca Tầng 1 còn phân công 9001, 9101, 9102, 9103 (nay ở Tầng 2, Tầng 3). Trưởng tầng chỉ xem
--      hồ sơ người ở tầng mình, nên màn Phân công ca hiện "Người cao tuổi · mã …". Phân công chưa kết thúc ở ca của tầng
--      khác tầng đang ở chuyển Hủy; người đang ở chưa có Điều dưỡng phụ trách hoặc Nhân viên chăm sóc trong ca chưa kết thúc
--      của tầng mình thì phân công như V900_17, chia vòng theo thành viên của ca (Điều dưỡng: người phụ trách ca trước).
-- Cú pháp dùng được ở MySQL 8.0 và 8.4.

SET @demo_at = UTC_TIMESTAMP(6);
SET @created_at = @demo_at - INTERVAL 1 DAY;
SET @manager = (SELECT id FROM account WHERE username = 'demo.quanly');
SET @night_template = (SELECT id FROM catalog_item
                       WHERE catalog_type = 'M09.SHIFT_TEMPLATE' AND name = 'Ca đêm' ORDER BY id LIMIT 1);
SET @hash = '$argon2id$v=19$m=16384,t=2,p=1$17mqxm8hOdIjyC60bGYBQw$ja8n7hsdD4zLhrpMS2eSF1MPLbM1/KY00izjSCQkh9c';

-- 1. Nhân viên mới (002, 008)
CREATE TEMPORARY TABLE demo_staff (
    id BIGINT PRIMARY KEY, username VARCHAR(40), full_name VARCHAR(100), position VARCHAR(60), phone VARCHAR(12),
    role VARCHAR(8), department VARCHAR(60), license VARCHAR(40), license_number VARCHAR(20), night BOOLEAN);
INSERT INTO demo_staff VALUES
    (9026, 'demo.dieuduong6', 'Nguyễn Thị Hồng', 'Điều dưỡng', '0900000026', 'AC-04', 'Y tế', 'NURSING_LICENSE',
     'DD-DEMO-0006', FALSE),
    (9027, 'demo.dieuduong7', 'Trần Văn Phúc', 'Điều dưỡng', '0900000027', 'AC-04', 'Y tế', 'NURSING_LICENSE',
     'DD-DEMO-0007', FALSE),
    (9028, 'demo.dieuduong8', 'Lê Thị Ngọc', 'Điều dưỡng', '0900000028', 'AC-04', 'Y tế', 'NURSING_LICENSE',
     'DD-DEMO-0008', TRUE),
    (9029, 'demo.chamsoc6', 'Phạm Thị Hương', 'Nhân viên chăm sóc', '0900000029', 'AC-05', 'Chăm sóc', NULL, NULL,
     FALSE),
    (9030, 'demo.chamsoc7', 'Đỗ Văn Tâm', 'Nhân viên chăm sóc', '0900000030', 'AC-05', 'Chăm sóc', NULL, NULL, FALSE),
    (9031, 'demo.chamsoc8', 'Hoàng Thị Yến', 'Nhân viên chăm sóc', '0900000031', 'AC-05', 'Chăm sóc', NULL, NULL,
     FALSE),
    (9032, 'demo.chamsoc9', 'Bùi Văn Quang', 'Nhân viên chăm sóc', '0900000032', 'AC-05', 'Chăm sóc', NULL, NULL,
     FALSE),
    (9033, 'demo.chamsoc10', 'Vũ Thị Nga', 'Nhân viên chăm sóc', '0900000033', 'AC-05', 'Chăm sóc', NULL, NULL, FALSE),
    (9034, 'demo.chamsoc11', 'Đặng Văn Toàn', 'Nhân viên chăm sóc', '0900000034', 'AC-05', 'Chăm sóc', NULL, NULL,
     FALSE),
    (9035, 'demo.chamsoc12', 'Lương Thị Phương', 'Nhân viên chăm sóc', '0900000035', 'AC-05', 'Chăm sóc', NULL, NULL,
     TRUE),
    (9036, 'demo.chamsoc13', 'Trương Văn Hiếu', 'Nhân viên chăm sóc', '0900000036', 'AC-05', 'Chăm sóc', NULL, NULL,
     TRUE),
    (9037, 'demo.chamsoc14', 'Dương Thị Liên', 'Nhân viên chăm sóc', '0900000037', 'AC-05', 'Chăm sóc', NULL, NULL,
     TRUE),
    (9038, 'demo.chamsoc15', 'Hồ Văn Thắng', 'Nhân viên chăm sóc', '0900000038', 'AC-05', 'Chăm sóc', NULL, NULL,
     TRUE);

INSERT INTO account (username, type, staff_id, status, password_hash, must_change_password, inactivity_reference_at,
                     created_at, created_by)
SELECT s.username, 'STAFF', s.id, 'ACTIVE', @hash, FALSE, @created_at, @created_at, NULL FROM demo_staff s;

INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, value, starts_at, actor_id, by_system,
                            details, unique_key)
SELECT 'M15.ACCOUNT', a.id, 'STATUS', 'M15', 'POINT', 'ACTIVE', @created_at, NULL, TRUE,
       JSON_OBJECT('lockCause', NULL, 'auditLogId', NULL),
       CONCAT('M15.ASH:', a.id, ':', DATE_FORMAT(@created_at, '%Y-%m-%dT%H:%i:%s.%f'))
FROM account a JOIN demo_staff s ON s.username = a.username;

INSERT INTO permission_assignment (kind, applies_to, account_id, role, effective_from, actor_id, reason)
SELECT 'ROLE_ASSIGNMENT', 'ACCOUNT', a.id, s.role, @created_at, NULL, 'Dữ liệu mẫu demo (nhân sự Tầng 1)'
FROM account a JOIN demo_staff s ON s.username = a.username;

INSERT INTO staff_profile (id, full_name, position, start_date, phone_number, normalized_phone, account_id,
                           created_at, created_by)
SELECT s.id, s.full_name, s.position, '2025-01-02', s.phone, s.phone, a.id, @demo_at, NULL
FROM demo_staff s JOIN account a ON a.username = s.username;

INSERT INTO staff_department (staff_id, department_id, starts_at, actor_id, reason)
SELECT s.id, d.id, @demo_at, @manager, 'Lập hồ sơ nhân viên'
FROM demo_staff s
         JOIN catalog_item d ON d.catalog_type = 'M09.DEPARTMENT' AND d.name = s.department AND d.status = 'ACTIVE';

INSERT INTO credential (staff_id, credential_type_id, credential_number, issuing_authority, issue_date, expiry_date,
                        created_at, created_by)
SELECT s.id, t.id, s.license_number, 'Sở Y tế', '2024-01-15', '2029-01-15', @demo_at, @manager
FROM demo_staff s JOIN catalog_item t ON t.catalog_type = 'M09.CREDENTIAL_TYPE' AND t.code = s.license
WHERE s.license IS NOT NULL;

-- 2. Thành viên ca Tầng 1 (008): ca ngày nhận người night = FALSE, ca đêm nhận người night = TRUE
INSERT INTO shift_staff (shift_id, staff_id)
SELECT w.id, s.id
FROM work_shift w
         JOIN demo_staff s ON s.night = (w.template_id = @night_template)
WHERE w.scope_type = 'FLOOR' AND w.scope_id = 9001 AND w.status IN ('PUBLISHED', 'IN_PROGRESS')
  AND w.ends_at > @demo_at AND w.template_id IN (9001, @night_template);

DROP TEMPORARY TABLE demo_staff;

-- 3. Phân công người cao tuổi trong ca theo tầng đang ở (008)
CREATE TEMPORARY TABLE demo_resident_floor (resident_id BIGINT PRIMARY KEY, floor_id BIGINT NOT NULL);
INSERT INTO demo_resident_floor (resident_id, floor_id)
SELECT a.resident_id, MIN(rm.floor_id)
FROM bed_allocation a
         JOIN bed b ON b.id = a.bed_id
         JOIN room rm ON rm.id = b.room_id
         JOIN resident r ON r.id = a.resident_id
WHERE a.status = 'ACTIVE'
  AND r.status IN ('IN_RESIDENCE', 'TEMPORARILY_ABSENT', 'HOSPITALIZED', 'OFF_SITE_ACTIVITY')
GROUP BY a.resident_id;

-- 3a. Phân công ở ca của tầng khác tầng đang ở (hoặc người không còn ở viện): Hủy
UPDATE staff_assignment x
    JOIN work_shift w ON w.id = x.shift_id
    LEFT JOIN demo_resident_floor f ON f.resident_id = x.target_id
SET x.status = 'CANCELLED',
    x.end_reason = 'Dữ liệu demo: người cao tuổi đã chuyển tầng (V900_29)',
    x.version = x.version + 1
WHERE x.kind = 'CARE' AND x.target_type = 'RESIDENT' AND x.status IN ('DRAFT', 'SCHEDULED', 'ACTIVE')
  AND w.scope_type = 'FLOOR' AND w.ends_at > @demo_at AND NOT (f.floor_id <=> w.scope_id);

-- 3b. Thành viên ca theo vai trò, đánh số trong từng ca (Điều dưỡng: người phụ trách ca đứng đầu)
CREATE TEMPORARY TABLE demo_shift_member (
    shift_id BIGINT NOT NULL, staff_id BIGINT NOT NULL, role VARCHAR(20) NOT NULL, k INT NOT NULL, n INT NOT NULL,
    PRIMARY KEY (shift_id, role, k));
INSERT INTO demo_shift_member (shift_id, staff_id, role, k, n)
SELECT m.shift_id, m.staff_id, IF(p.position = 'Điều dưỡng', 'NURSING_STAFF', 'CAREGIVER'),
       ROW_NUMBER() OVER (PARTITION BY m.shift_id, p.position
                          ORDER BY m.staff_id <> w.lead_staff_id, m.staff_id) - 1,
       COUNT(*) OVER (PARTITION BY m.shift_id, p.position)
FROM shift_staff m
         JOIN work_shift w ON w.id = m.shift_id
         JOIN staff_profile p ON p.id = m.staff_id
WHERE NOT m.on_duty_doctor AND m.absent_at IS NULL
  AND p.position IN ('Điều dưỡng', 'Nhân viên chăm sóc')
  AND w.scope_type = 'FLOOR' AND w.status IN ('PUBLISHED', 'IN_PROGRESS') AND w.ends_at > @demo_at;

-- 3c. Người cao tuổi đánh số trong từng tầng
CREATE TEMPORARY TABLE demo_resident_rank (resident_id BIGINT PRIMARY KEY, floor_id BIGINT NOT NULL, k INT NOT NULL);
INSERT INTO demo_resident_rank (resident_id, floor_id, k)
SELECT f.resident_id, f.floor_id, ROW_NUMBER() OVER (PARTITION BY f.floor_id ORDER BY f.resident_id) - 1
FROM demo_resident_floor f;

-- 3d. Phân công còn thiếu theo vai trò: người thứ k của tầng nhận thành viên thứ (k mod n) của ca
INSERT INTO staff_assignment (shift_id, staff_id, target_type, target_id, role, assignment_kind, assigned_nurse,
                              starts_at, ends_at, status, created_by)
SELECT w.id, m.staff_id, 'RESIDENT', r.resident_id, m.role, 'PRIMARY', m.role = 'NURSING_STAFF', w.starts_at,
       w.ends_at, IF(w.starts_at <= @demo_at, 'ACTIVE', 'SCHEDULED'), @manager
FROM demo_resident_rank r
         JOIN work_shift w ON w.scope_type = 'FLOOR' AND w.scope_id = r.floor_id
    AND w.status IN ('PUBLISHED', 'IN_PROGRESS') AND w.ends_at > @demo_at
         JOIN demo_shift_member m ON m.shift_id = w.id AND m.k = MOD(r.k, m.n)
WHERE NOT EXISTS (SELECT 1 FROM staff_assignment x
                  WHERE x.shift_id = w.id AND x.kind = 'CARE' AND x.target_type = 'RESIDENT'
                    AND x.target_id = r.resident_id AND x.role = m.role
                    AND x.status IN ('DRAFT', 'SCHEDULED', 'ACTIVE'));

DROP TEMPORARY TABLE demo_resident_rank;
DROP TEMPORARY TABLE demo_shift_member;
DROP TEMPORARY TABLE demo_resident_floor;
