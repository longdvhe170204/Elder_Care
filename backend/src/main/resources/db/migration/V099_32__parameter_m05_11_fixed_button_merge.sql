-- Thêm CFG-M05-11 (BR-47): khoảng thời gian nút khẩn cấp cố định bấm lại thì gộp vào cảnh báo đang mở (10 phút).
-- Lịch sử tham số ghi ở status_history loại M15.PARAMETER như V099_16 (bảng parameter_history đã gộp vào status_history
-- ở V099_06). Cú pháp MySQL 8.0 và 8.4.
INSERT INTO parameter (code, description, kind, unit, constraints, default_value, current_value, used_in, version)
VALUES ('CFG-M05-11', 'Khoảng thời gian nút khẩn cấp cố định bấm lại thì gộp vào cảnh báo đang mở', 'DURATION', 'MINUTES', '{"min":1}', '{"value":10,"unit":"MINUTES"}', '{"value":10,"unit":"MINUTES"}', 'BR-47', 0);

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
WHERE code IN ('CFG-M05-11');
