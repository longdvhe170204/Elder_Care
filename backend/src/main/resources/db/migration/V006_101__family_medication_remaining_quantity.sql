-- Thuốc gia đình gửi trừ số lượng khi Điều dưỡng ghi liều Đã dùng (D yêu cầu 2026-12-22, thay Q-393 phần "không trừ số
-- lượng"): lô lưu thêm số lượng còn, lô đang mở khởi đầu bằng số lượng lúc tiếp nhận, lô đã đóng nhận 0 (trigger
-- trg_family_medication_batch_guard không cho sửa lô đã đóng); liều cũ không trừ ngược. Cú pháp dùng được ở MySQL 8.0
-- và 8.4 (research R-01 của 000).

ALTER TABLE family_medication_batch
    ADD COLUMN remaining_quantity DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT 'Số lượng còn, trừ khi ghi liều Đã dùng';

UPDATE family_medication_batch
SET remaining_quantity = initial_quantity
WHERE status NOT IN ('DEPLETED', 'RETURNED', 'DISPOSED');
