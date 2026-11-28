-- 019, BF-18 (2026-11-29, Q-463): hóa đơn thực tế vượt quá CFG-M11-07 không còn bị chặn mà ghi được kèm lý do, Quản lý viện
-- chấp nhận phần vượt trước khi Kế toán đối chiếu (BR-M11-18); "yêu cầu hoàn tiền" khi ghi lệch phải được Kế toán xác nhận đã
-- hoàn trước khi yêu cầu đóng (BR-M11-19). Cú pháp MySQL 8.0 và 8.4.
ALTER TABLE procurement_request
    ADD COLUMN excess_reason                 VARCHAR(2000) NULL COMMENT 'Lý do Phụ trách bộ phận ghi khi thực tế vượt quá CFG-M11-07',
    ADD COLUMN excess_approved_at            DATETIME(6)   NULL COMMENT 'Quản lý viện chấp nhận phần vượt',
    ADD COLUMN excess_approved_by_staff_id   BIGINT        NULL,
    ADD COLUMN refund_confirmed_at           DATETIME(6)   NULL COMMENT 'Kế toán xác nhận bộ phận đã hoàn tiền',
    ADD COLUMN refund_confirmed_by_staff_id  BIGINT        NULL;
