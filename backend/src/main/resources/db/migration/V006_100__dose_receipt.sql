-- 006, Q-463 (2026-11-29): Nhận thuốc bắt buộc, lưu lại; thay Nhận liều của Q-428 (V006_16). Cú pháp MySQL 8.0 và 8.4.
-- Người nhận, thời điểm nhận không hết hạn; Trả lại thuốc xóa cả hai, nhật ký 000 giữ lần nhận, trả lại.
ALTER TABLE medication_dose
    CHANGE COLUMN claimed_by_id received_by_id BIGINT NULL COMMENT 'Điều dưỡng Nhận thuốc của liều (BR-M07-26, Q-463)',
    DROP COLUMN claim_expires_at,
    ADD COLUMN received_at DATETIME(6) NULL COMMENT 'Thời điểm Nhận thuốc (BR-M07-26, Q-463)';
