-- Phụ lục 25 thêm CFG-M07-12 (2026-11-30, Q-474, BR-M07-34): báo Trưởng tầng trước giờ thuốc khi người cao tuổi chưa được
-- phân công Điều dưỡng. Đặt sau V099_14, cùng cách ghi lịch sử tham số như V099_10. Cú pháp MySQL 8.0 và 8.4.

INSERT INTO parameter (code, description, kind, unit, constraints, default_value, current_value, used_in, version)
VALUES ('CFG-M07-12', 'Báo trước giờ thuốc khi người cao tuổi chưa được phân công Điều dưỡng', 'DURATION', 'MINUTES', '{"min":1}', '{"value":30,"unit":"MINUTES"}', '{"value":30,"unit":"MINUTES"}', 'BR-M07-34', 0);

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
WHERE code IN ('CFG-M07-12');
