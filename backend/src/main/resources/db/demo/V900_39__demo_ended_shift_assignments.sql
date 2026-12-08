-- Dữ liệu demo (chỉ profile demo; chủ dự án báo lỗi 2026-12-08): V900_32 chỉ sửa phân công người cao tuổi ở ca chưa kết
-- thúc, nên ca đã kết thúc lúc nạp dữ liệu (ví dụ ca ngày khi nạp sau 18:00) còn phân công V900_17 theo tầng cũ trước
-- V900_29: màn Phân công ca của tầng hiện "Người cao tuổi · mã …" (người nay ở tầng khác, Trưởng tầng không xem được hồ
-- sơ) và người ở tầng thì không có người phụ trách.
--   1. Phân công chưa kết thúc ở ca đã kết thúc mà người cao tuổi lúc đầu ca ở tầng khác tầng của ca: Hủy (như V900_32
--      3a). Lúc nạp, phân công của ca đã qua giờ chưa chuyển Đã kết thúc (việc định kỳ chạy sau); phân công đã Đã kết thúc
--      thì không sửa được (trigger FR-024/027), CSDL nạp trước file này phải nạp lại.
--   2. Người ở tầng lúc đầu ca chưa có phân công theo vai trò: phân công như V900_32 3d, trạng thái Đã kết thúc.
-- Chạy lại không đổi gì thêm. Cú pháp dùng được ở MySQL 8.0 và 8.4.

SET @demo_at = UTC_TIMESTAMP(6);
SET @manager = (SELECT id FROM account WHERE username = 'demo.quanly');

-- Ca tầng đã kết thúc (lúc nạp, ca qua giờ còn Đã công bố: việc định kỳ đóng ca chạy sau)
CREATE TEMPORARY TABLE demo_ended_shift (id BIGINT PRIMARY KEY, floor_id BIGINT NOT NULL, starts_at DATETIME(6) NOT NULL,
                                         ends_at DATETIME(6) NOT NULL);
INSERT INTO demo_ended_shift (id, floor_id, starts_at, ends_at)
SELECT id, scope_id, starts_at, ends_at
FROM work_shift
WHERE scope_type = 'FLOOR' AND status IN ('PUBLISHED', 'IN_PROGRESS', 'CLOSED') AND ends_at <= @demo_at;

-- Tầng của người cao tuổi lúc đầu từng ca (người còn ở viện)
CREATE TEMPORARY TABLE demo_shift_resident (shift_id BIGINT NOT NULL, resident_id BIGINT NOT NULL, floor_id BIGINT NOT NULL,
                                            PRIMARY KEY (shift_id, resident_id));
INSERT INTO demo_shift_resident (shift_id, resident_id, floor_id)
SELECT w.id, v.resident_id, MIN(v.floor_id)
FROM demo_ended_shift w
         JOIN v_current_allocation v ON v.status IN ('ACTIVE', 'CLOSED') AND v.start_at <= w.starts_at
    AND (v.end_at IS NULL OR v.end_at > w.starts_at)
         JOIN resident r ON r.id = v.resident_id
WHERE r.status IN ('IN_RESIDENCE', 'TEMPORARILY_ABSENT', 'HOSPITALIZED', 'OFF_SITE_ACTIVITY')
GROUP BY w.id, v.resident_id;

-- 1. Phân công ở tầng khác tầng người đang ở lúc đầu ca: Hủy
UPDATE staff_assignment x
    JOIN demo_ended_shift w ON w.id = x.shift_id
    JOIN demo_shift_resident f ON f.shift_id = w.id AND f.resident_id = x.target_id
SET x.status = 'CANCELLED',
    x.end_reason = 'Dữ liệu demo: người cao tuổi đã chuyển tầng (V900_29)',
    x.version = x.version + 1
WHERE x.kind = 'CARE' AND x.target_type = 'RESIDENT' AND x.status IN ('DRAFT', 'SCHEDULED', 'ACTIVE')
  AND f.floor_id <> w.floor_id;

-- 2a. Thành viên ca theo vai trò, đánh số trong từng ca (Điều dưỡng: người phụ trách ca đứng đầu)
CREATE TEMPORARY TABLE demo_shift_member (
    shift_id BIGINT NOT NULL, staff_id BIGINT NOT NULL, role VARCHAR(20) NOT NULL, k INT NOT NULL, n INT NOT NULL,
    PRIMARY KEY (shift_id, role, k));
INSERT INTO demo_shift_member (shift_id, staff_id, role, k, n)
SELECT m.shift_id, m.staff_id, IF(p.position = 'Điều dưỡng', 'NURSING_STAFF', 'CAREGIVER'),
       ROW_NUMBER() OVER (PARTITION BY m.shift_id, p.position
                          ORDER BY m.staff_id <> s.lead_staff_id, m.staff_id) - 1,
       COUNT(*) OVER (PARTITION BY m.shift_id, p.position)
FROM shift_staff m
         JOIN demo_ended_shift w ON w.id = m.shift_id
         JOIN work_shift s ON s.id = m.shift_id
         JOIN staff_profile p ON p.id = m.staff_id
WHERE NOT m.on_duty_doctor AND m.absent_at IS NULL
  AND p.position IN ('Điều dưỡng', 'Nhân viên chăm sóc');

-- 2b. Người cao tuổi ở tầng của ca, đánh số trong từng ca
CREATE TEMPORARY TABLE demo_resident_rank (shift_id BIGINT NOT NULL, resident_id BIGINT NOT NULL, k INT NOT NULL,
                                           PRIMARY KEY (shift_id, resident_id));
INSERT INTO demo_resident_rank (shift_id, resident_id, k)
SELECT f.shift_id, f.resident_id, ROW_NUMBER() OVER (PARTITION BY f.shift_id ORDER BY f.resident_id) - 1
FROM demo_shift_resident f
         JOIN demo_ended_shift w ON w.id = f.shift_id
WHERE f.floor_id = w.floor_id;

-- 2c. Phân công còn thiếu theo vai trò: người thứ k của ca nhận thành viên thứ (k mod n)
INSERT INTO staff_assignment (shift_id, staff_id, target_type, target_id, role, assignment_kind, assigned_nurse,
                              starts_at, ends_at, status, created_by)
SELECT w.id, m.staff_id, 'RESIDENT', r.resident_id, m.role, 'PRIMARY', m.role = 'NURSING_STAFF', w.starts_at,
       w.ends_at, 'ENDED', @manager
FROM demo_resident_rank r
         JOIN demo_ended_shift w ON w.id = r.shift_id
         JOIN demo_shift_member m ON m.shift_id = w.id AND m.k = MOD(r.k, m.n)
WHERE NOT EXISTS (SELECT 1 FROM staff_assignment x
                  WHERE x.shift_id = w.id AND x.kind = 'CARE' AND x.target_type = 'RESIDENT'
                    AND x.target_id = r.resident_id AND x.role = m.role AND x.status <> 'CANCELLED');

DROP TEMPORARY TABLE demo_resident_rank;
DROP TEMPORARY TABLE demo_shift_member;
DROP TEMPORARY TABLE demo_shift_resident;
DROP TEMPORARY TABLE demo_ended_shift;
