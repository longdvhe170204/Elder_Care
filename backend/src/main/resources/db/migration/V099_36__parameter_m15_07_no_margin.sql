-- CFG-M15-07 (BR-M15-02, Q-14): chủ dự án 2026-12-18 bỏ khoảng 2 giờ trước và sau giờ ca; phạm vi theo ca đúng giờ ca,
-- người nhận bàn giao thấy việc ngay khi nhận. Mặc định, giá trị hiện hành về 0 giờ và cho phép đặt lại từ 0 giờ.
-- Lịch sử tham số ghi ở status_history loại M15.PARAMETER như V099_32. Cú pháp MySQL 8.0 và 8.4.
UPDATE parameter
SET constraints   = '{"min":0}',
    default_value = '{"value":0,"unit":"HOURS"}',
    current_value = '{"value":0,"unit":"HOURS"}',
    version       = version + 1
WHERE code = 'CFG-M15-07';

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
WHERE code IN ('CFG-M15-07');
