-- Q-528 (chủ dự án 2026-12-15): tầng làm việc của nhân viên; lịch ca tầng chỉ nhận Điều dưỡng, Nhân viên chăm sóc
-- có tầng làm việc thuộc phạm vi lịch. Giữ id logic của tầng (003), không khóa ngoại sang bảng module khác.
ALTER TABLE staff_profile ADD COLUMN work_floor_id BIGINT NULL AFTER position;
