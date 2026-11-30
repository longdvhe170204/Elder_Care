-- Q-483 (chủ dự án chốt 2026-12-01): ghi nhận chuyển khoản (tiền nộp, tiền cọc) kèm ảnh chụp hoặc bản scan bill, bỏ mã
-- giao dịch ngân hàng. Mọi dòng của một lệnh ghi cùng bill; giao dịch trước Q-483 giữ mã đã nhập.
ALTER TABLE balance_transaction
    ADD COLUMN bill_file_id BIGINT NULL COMMENT 'Bill chuyển khoản (Q-483), tệp gắn với giao dịch đầu của lệnh' AFTER bank_transaction_code;

ALTER TABLE balance_transaction DROP CHECK chk_balance_transaction_bank_code;
ALTER TABLE balance_transaction ADD CONSTRAINT chk_balance_transaction_bank_code CHECK(
    type NOT IN ('BANK_TRANSFER_PAYMENT','DEPOSIT_RECEIPT') OR method<>'BANK_TRANSFER'
    OR bank_transaction_code IS NOT NULL OR bill_file_id IS NOT NULL);
