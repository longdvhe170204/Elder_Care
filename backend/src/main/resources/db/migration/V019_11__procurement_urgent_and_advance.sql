-- 019, BF-18 (2026-11-29, Q-469, Q-470): bảng Hàng được phép mua gấp của từng bộ phận (BR-M11-24), mua gấp theo bảng
-- (căn cứ duyệt URGENT_LIST), hai đường chi tiền: tạm ứng (Kế toán ghi đã đưa tiền) và tự ứng (Chờ thanh toán cho người
-- mua, BR-M11-25). Cú pháp MySQL 8.0 và 8.4. Giá trị mới của status thêm ở cuối ENUM để không đổi thứ tự các giá trị cũ.
ALTER TABLE procurement_request
    MODIFY COLUMN status ENUM ('DRAFT', 'PENDING_APPROVAL', 'APPROVED', 'PENDING_RECONCILIATION', 'DISCREPANCY',
        'RECONCILED', 'REJECTED', 'CANCELLED', 'AWAITING_REIMBURSEMENT') NOT NULL DEFAULT 'DRAFT',
    ADD COLUMN approval_basis ENUM ('MANAGER', 'URGENT_LIST') NOT NULL DEFAULT 'MANAGER'
        COMMENT 'URGENT_LIST: mua gấp theo bảng Hàng được phép mua gấp, mặc nhiên được duyệt (BR-M11-24)',
    ADD COLUMN urgent_reason VARCHAR(2000) NULL COMMENT 'Lý do không chờ duyệt được; chỉ khi URGENT_LIST',
    ADD COLUMN self_advanced BOOLEAN NOT NULL DEFAULT FALSE COMMENT 'Người mua tự ứng tiền túi (BR-M11-25)',
    ADD COLUMN advance_amount DECIMAL(15, 0) NULL COMMENT 'Kế toán ghi đã đưa tiền cho bộ phận',
    ADD COLUMN advance_on DATE NULL,
    ADD COLUMN advance_method ENUM ('CASH', 'BANK_TRANSFER') NULL,
    ADD COLUMN advance_recorded_by_staff_id BIGINT NULL,
    ADD COLUMN advance_recipient_staff_id BIGINT NULL COMMENT 'Phụ trách bộ phận lúc ghi',
    ADD COLUMN reimbursed_amount DECIMAL(15, 0) NULL COMMENT 'Kế toán ghi đã thanh toán cho người mua (tự ứng)',
    ADD COLUMN reimbursed_on DATE NULL,
    ADD COLUMN reimbursement_method ENUM ('CASH', 'BANK_TRANSFER') NULL,
    ADD COLUMN reimbursement_reason VARCHAR(2000) NULL COMMENT 'Bắt buộc khi thanh toán ít hơn số đã ghi mua',
    ADD COLUMN reimbursed_by_staff_id BIGINT NULL,
    ADD COLUMN awaiting_reimbursement_at DATETIME(6) NULL COMMENT 'Mốc vào Chờ thanh toán cho người mua (CFG-M11-09)',
    ADD CONSTRAINT chk_procurement_request_advance_or_self CHECK (NOT (self_advanced AND advance_amount IS NOT NULL)),
    ADD CONSTRAINT chk_procurement_request_urgent_basis CHECK (approval_basis <> 'URGENT_LIST'
        OR (self_advanced AND urgent_reason IS NOT NULL)),
    ADD CONSTRAINT chk_procurement_request_advance_amount CHECK (advance_amount IS NULL OR advance_amount > 0),
    ADD CONSTRAINT chk_procurement_request_reimbursed_amount CHECK (reimbursed_amount IS NULL OR reimbursed_amount > 0);

CREATE TABLE procurement_urgent_item
(
    id                  BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    department_id       BIGINT         NOT NULL,
    name                VARCHAR(200)   NOT NULL,
    type                ENUM ('INGREDIENT', 'SERVICE', 'OTHER') NOT NULL COMMENT 'Không có ASSET: tài sản mua mới không mua gấp theo bảng',
    max_amount          DECIMAL(15, 0) NOT NULL COMMENT 'Hạn mức mỗi lần mua (đồng)',
    note                VARCHAR(1000)  NULL,
    status              ENUM ('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    version             INT            NOT NULL DEFAULT 0,
    created_at          DATETIME(6)    NOT NULL,
    created_by_staff_id BIGINT         NOT NULL,
    updated_at          DATETIME(6)    NOT NULL,
    updated_by_staff_id BIGINT         NOT NULL,
    CONSTRAINT uq_procurement_urgent_item_name UNIQUE (department_id, name),
    CONSTRAINT chk_procurement_urgent_item_amount CHECK (max_amount > 0),
    KEY ix_procurement_urgent_item_department (department_id, status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT = 'DataGroup=BUSINESS';

GRANT INSERT, UPDATE ON procurement_urgent_item TO 'eldercare_app'@'%';
