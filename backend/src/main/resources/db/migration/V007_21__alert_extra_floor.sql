-- 007 (FR-047f, đề xuất 2026-11-30): tầng người cao tuổi báo đang ở khi bấm SOS, khác tầng giường. Tầng này được báo thêm
-- và xem được cảnh báo để ai gần thì tới giúp; người chịu trách nhiệm vẫn là tầng giường (floor_area_id).
ALTER TABLE alert
    ADD COLUMN extra_floor_area_id BIGINT NULL,
    ADD KEY idx_alert_extra_floor_status (extra_floor_area_id, status);
