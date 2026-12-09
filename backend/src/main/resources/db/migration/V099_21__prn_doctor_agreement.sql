-- Q-504 (2026-12-08): thuốc dùng khi cần theo hướng dẫn gia đình, Bác sĩ xác nhận an toàn từng lần dùng (không kê đơn).
-- (1) Đơn có dấu "Cần Bác sĩ đồng ý" (mặc định không), sửa được như chỉ định, chỉ số cần đo.
-- (2) Lần dùng (dose_result chỉ INSERT) ghi Bác sĩ đã đồng ý và lý do cần đồng ý ngay lúc ghi.
-- (3) Bác sĩ xác nhận lại trên hệ thống: bảng chỉ thêm, mỗi lần dùng một xác nhận (như prn_effectiveness).
-- (4) CFG-M07-13: số ngày liên tiếp dùng cùng một đơn thì báo Bác sĩ và người thân đề nghị đi khám.
-- Cú pháp MySQL 8.0 và 8.4.

ALTER TABLE prescription
    ADD COLUMN requires_doctor_agreement BOOLEAN NOT NULL DEFAULT FALSE COMMENT 'Q-504: mỗi lần dùng khi cần phải có Bác sĩ đồng ý';

ALTER TABLE dose_result
    ADD COLUMN agreed_doctor_id         BIGINT      NULL COMMENT 'Q-504: tài khoản Bác sĩ đã đồng ý cho lần dùng',
    ADD COLUMN doctor_agreement_reason  VARCHAR(30) NULL COMMENT 'Q-504: ORDER_REQUIRES | CONDITION_NOT_MET | BOTH';

CREATE TABLE prn_doctor_confirmation
(
    id                BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    dose_result_id    BIGINT        NOT NULL COMMENT 'Lần dùng PRN (dose_result.kind = PRN)',
    doctor_id         BIGINT        NOT NULL COMMENT 'Tài khoản Bác sĩ xác nhận',
    note              VARCHAR(2000) NULL,
    confirmed_at      DATETIME(6)   NOT NULL,
    CONSTRAINT uq_prn_doctor_confirmation_result UNIQUE (dose_result_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT = 'DataGroup=RECORD';

DELIMITER $$
CREATE TRIGGER trg_prn_doctor_confirmation_no_update
    BEFORE UPDATE
    ON prn_doctor_confirmation
    FOR EACH ROW
BEGIN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'prn_doctor_confirmation is append-only (Q-504)';
END$$
DELIMITER ;

GRANT INSERT ON prn_doctor_confirmation TO 'eldercare_app'@'%';
GRANT DELETE ON prn_doctor_confirmation TO 'eldercare_retention'@'%';

INSERT INTO parameter (code, description, kind, unit, constraints, default_value, current_value, used_in, version)
VALUES ('CFG-M07-13', 'Số ngày liên tiếp dùng cùng một đơn thuốc khi cần thì báo Bác sĩ và người thân đề nghị đi khám',
        'DURATION', 'DAYS', '{"min":1}', '{"value":3,"unit":"DAYS"}', '{"value":3,"unit":"DAYS"}', 'BR-M07-33', 0);

INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, starts_at, command, actor_id, by_system,
                            reason, details, unique_key)
SELECT 'M15.PARAMETER',
       0,
       code,
       'M15',
       'POINT',
       UTC_TIMESTAMP(6),
       'CHANGE',
       NULL,
       TRUE,
       NULL,
       JSON_OBJECT('value', current_value),
       CONCAT('M15.PARAMETER:', code, ':', DATE_FORMAT(UTC_TIMESTAMP(6), '%Y-%m-%dT%H:%i:%s.%f'))
FROM parameter
WHERE code = 'CFG-M07-13';
