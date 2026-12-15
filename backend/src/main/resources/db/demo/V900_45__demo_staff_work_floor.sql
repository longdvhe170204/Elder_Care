-- Dữ liệu demo (chỉ profile demo; Q-528, 2026-12-15): tầng làm việc của Điều dưỡng, Nhân viên chăm sóc demo là tầng
-- họ có nhiều ca nhất trong tháng đang chạy (lịch demo đã công bố), để lịch tầng nhận lại đúng người. Người không có ca
-- tầng nào thì để trống, Quản lý viện gán ở hồ sơ nhân viên. Cú pháp dùng được ở MySQL 8.0 và 8.4.
UPDATE staff_profile sp
JOIN (
    SELECT staff_id, scope_id
    FROM (
        SELECT ss.staff_id,
               w.scope_id,
               ROW_NUMBER() OVER (PARTITION BY ss.staff_id ORDER BY COUNT(*) DESC, w.scope_id) AS rn
        FROM shift_staff ss
        JOIN work_shift w ON w.id = ss.shift_id
        WHERE w.scope_type = 'FLOOR'
          AND w.status <> 'CANCELLED'
          AND w.starts_at >= DATE_FORMAT(UTC_TIMESTAMP(), '%Y-%m-01')
          AND w.starts_at < DATE_FORMAT(UTC_TIMESTAMP(), '%Y-%m-01') + INTERVAL 1 MONTH
        GROUP BY ss.staff_id, w.scope_id
    ) ranked
    WHERE rn = 1
) home ON home.staff_id = sp.id
SET sp.work_floor_id = home.scope_id
WHERE sp.work_floor_id IS NULL
  AND sp.position IN ('Điều dưỡng', 'Nhân viên chăm sóc');
