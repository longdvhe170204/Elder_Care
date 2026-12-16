-- 019, BF-18 (2026-12-16, Q-543): rút gọn luồng mua sắm. Kế toán quyết toán tiền ngay khi xác nhận khớp: phần chênh
-- = số thực tế − số đã tạm ứng; dương ghi ở reimbursed_* (đã trả thêm cho người mua), âm ghi ở refunded_* (bộ phận đã hoàn
-- lại); không tạm ứng thì được ghi viện đã trả thẳng nhà cung cấp. Cột excess_*, discrepancy_*, refund_requested_at,
-- awaiting_reimbursement_at giữ cho yêu cầu cũ, không ghi mới. Cú pháp MySQL 8.0 và 8.4.
ALTER TABLE procurement_request
    ADD COLUMN refunded_amount        DECIMAL(15, 0) NULL COMMENT 'Bộ phận đã hoàn lại phần tạm ứng thừa (Q-543)',
    ADD COLUMN refunded_on            DATE NULL,
    ADD COLUMN refund_method          ENUM ('CASH', 'BANK_TRANSFER') NULL,
    ADD COLUMN supplier_paid_directly BOOLEAN NOT NULL DEFAULT FALSE
        COMMENT 'Kế toán ghi viện đã trả thẳng nhà cung cấp khi đối chiếu (Q-543)',
    ADD CONSTRAINT chk_procurement_request_refunded_amount CHECK (refunded_amount IS NULL OR refunded_amount > 0);
