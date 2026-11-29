-- 019, BF-18 (2026-11-29, Q-468): mốc Quản lý viện yêu cầu bộ phận hoàn tiền, để nhắc Kế toán khi chờ hoàn tiền quá
-- CFG-M11-09 (BR-M11-20). Cú pháp MySQL 8.0 và 8.4.
ALTER TABLE procurement_request
    ADD COLUMN refund_requested_at DATETIME(6) NULL COMMENT 'Mốc yêu cầu hoàn tiền khi xử lý lệch (CFG-M11-09)';
