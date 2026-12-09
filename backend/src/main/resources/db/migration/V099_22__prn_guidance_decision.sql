-- Q-504 (2026-12-08): người đại diện xác nhận hoặc báo sai hướng dẫn dùng thuốc khi cần mà viện đã ghi theo lời gia đình
-- (cổng người thân). Không chặn việc dùng thuốc; báo sai thì báo Điều dưỡng phụ trách và Bác sĩ trực xem lại đơn.
-- Bảng chỉ thêm, mỗi đơn một ý kiến. Cú pháp MySQL 8.0 và 8.4.
CREATE TABLE prn_guidance_decision
(
    id               BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    prescription_id  BIGINT        NOT NULL COMMENT 'Đơn dùng khi cần theo hướng dẫn gia đình',
    family_member_id BIGINT        NOT NULL COMMENT 'Người đại diện cho ý kiến',
    decision         VARCHAR(10)   NOT NULL COMMENT 'AGREE | DISPUTE',
    note             VARCHAR(2000) NULL,
    decided_at       DATETIME(6)   NOT NULL,
    CONSTRAINT uq_prn_guidance_decision_prescription UNIQUE (prescription_id),
    CONSTRAINT chk_prn_guidance_decision CHECK (decision IN ('AGREE', 'DISPUTE'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT = 'DataGroup=RECORD';

DELIMITER $$
CREATE TRIGGER trg_prn_guidance_decision_no_update
    BEFORE UPDATE
    ON prn_guidance_decision
    FOR EACH ROW
BEGIN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'prn_guidance_decision is append-only (Q-504)';
END$$
DELIMITER ;

GRANT INSERT ON prn_guidance_decision TO 'eldercare_app'@'%';
GRANT DELETE ON prn_guidance_decision TO 'eldercare_retention'@'%';
