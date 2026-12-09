-- Q-510 (2026-12-09): gộp loại phiếu đối chiếu "trở về từ bệnh viện" và "rà soát chuyên môn" thành "đối chiếu toa mới"
-- (NEW_PRESCRIPTION). Hai giá trị cũ giữ cho phiếu đã lập. Thêm giá trị vào cuối ENUM, cú pháp dùng được ở MySQL 8.0 và 8.4.
ALTER TABLE medication_reconciliation
    MODIFY reason ENUM ('ADMISSION', 'HOSPITAL_RETURN', 'PROFESSIONAL_REQUEST', 'NEW_PRESCRIPTION') NOT NULL
        COMMENT 'Reason for reconciliation (HOSPITAL_RETURN, PROFESSIONAL_REQUEST: legacy, Q-510)';
