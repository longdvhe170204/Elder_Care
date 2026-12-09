-- Sửa sau CI PR #291 (2026-12-09).
-- (1) FR-010, BR-M15-03: prn_doctor_confirmation (V099_21) và prn_guidance_decision (V099_22) là bảng nhóm 3 nên phải có
--     cả trigger chặn xóa như mọi bảng nhóm 3 (RecordGroupTriggerIT); hai migration đó mới có trigger chặn sửa. Job loại
--     bỏ dữ liệu (tài khoản eldercare_retention, đã được cấp DELETE ở V099_21, V099_22) vẫn xóa được (FR-051).
-- (2) Q-512: Phụ lục 27 dòng "Phát thuốc, thuốc khi cần" đổi cột Bác sĩ từ X sang T (Bác sĩ đồng ý, xác nhận lại lần dùng
--     thuốc khi cần). VIEW đã có từ V002_04; bổ sung CREATE, UPDATE, CONFIRM, PROFESSIONAL như ô T của Điều dưỡng, phạm
--     vi toàn viện như các ô khác của Bác sĩ. Đối chiếu bằng PermissionMatrixMatchesSourceIT.
-- Cú pháp MySQL 8.0 và 8.4.

DELIMITER $$
CREATE TRIGGER trg_prn_doctor_confirmation_no_delete
    BEFORE DELETE
    ON prn_doctor_confirmation
    FOR EACH ROW
BEGIN
    IF SUBSTRING_INDEX(USER(), '@', 1) <> 'eldercare_retention' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'prn_doctor_confirmation is append-only (Q-512)';
    END IF;
END$$

CREATE TRIGGER trg_prn_guidance_decision_no_delete
    BEFORE DELETE
    ON prn_guidance_decision
    FOR EACH ROW
BEGIN
    IF SUBSTRING_INDEX(USER(), '@', 1) <> 'eldercare_retention' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'prn_guidance_decision is append-only (Q-512)';
    END IF;
END$$
DELIMITER ;

INSERT INTO permission_matrix (role, function_code, operation, scope, footnote_codes, source)
VALUES ('AC-03', 'MEDICATION_ADMINISTRATION', 'CREATE', 'FACILITY', '[]', 'APPENDIX_27'),
       ('AC-03', 'MEDICATION_ADMINISTRATION', 'UPDATE', 'FACILITY', '[]', 'APPENDIX_27'),
       ('AC-03', 'MEDICATION_ADMINISTRATION', 'CONFIRM', 'FACILITY', '[]', 'APPENDIX_27'),
       ('AC-03', 'MEDICATION_ADMINISTRATION', 'PROFESSIONAL', 'FACILITY', '[]', 'APPENDIX_27');
