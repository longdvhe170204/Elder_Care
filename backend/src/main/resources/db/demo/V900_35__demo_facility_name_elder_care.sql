-- Dữ liệu demo (chủ dự án yêu cầu 2026-12-04, demo BF-16): tên viện in trên chứng từ là "Elder Care", bỏ địa chỉ, mã số
-- thuế, điện thoại (CFG-M11-11; tài liệu PDF, Excel bỏ qua trường trống); tên chủ tài khoản thu trong VietQR, sao kê là
-- "ELDER CARE" (CFG-M11-10). Ghi như V900_13: cập nhật current_value, tăng version, thêm lịch sử M15.PARAMETER.
-- Cú pháp dùng được ở MySQL 8.0 và 8.4.
SET @demo_at = UTC_TIMESTAMP(6);
SET @manager = (SELECT id FROM account WHERE username = 'demo.quanly');
SET @reason = 'Đổi thông tin viện trên chứng từ (dữ liệu demo)';

UPDATE parameter
SET current_value = JSON_REMOVE(JSON_SET(current_value, '$.name', 'Elder Care'),
                                '$.address', '$.taxCode', '$.phone'),
    version = version + 1, changed_at = @demo_at, changed_by = @manager
WHERE code = 'CFG-M11-11' AND current_value IS NOT NULL;

UPDATE parameter
SET current_value = JSON_SET(current_value, '$.accountHolder', 'ELDER CARE'),
    version = version + 1, changed_at = @demo_at, changed_by = @manager
WHERE code = 'CFG-M11-10' AND current_value IS NOT NULL;

INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, starts_at, command, actor_id, by_system,
                            reason, details, unique_key)
SELECT 'M15.PARAMETER', 0, p.code, 'M15', 'POINT', @demo_at, 'CHANGE', @manager, FALSE, @reason,
       JSON_OBJECT('value', p.current_value),
       CONCAT('M15.PARAMETER:', p.code, ':', DATE_FORMAT(@demo_at, '%Y-%m-%dT%H:%i:%s.%f'))
FROM parameter p
WHERE p.code IN ('CFG-M11-10', 'CFG-M11-11') AND p.current_value IS NOT NULL;
