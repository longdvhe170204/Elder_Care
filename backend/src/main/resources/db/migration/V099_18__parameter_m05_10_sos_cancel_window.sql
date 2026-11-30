-- CFG-M05-10: thời gian cụ được tự hủy SOS sau lần bấm đầu khi chưa ai tiếp nhận (30 giây). Cách nạp như V000_08.
INSERT INTO parameter (code, description, kind, unit, constraints, default_value, current_value, used_in, version)
VALUES ('CFG-M05-10', 'Thời gian cụ được tự hủy SOS sau lần bấm đầu, khi chưa ai tiếp nhận', 'DURATION', 'SECONDS', '{"min":1}', '{"value":30,"unit":"SECONDS"}', '{"value":30,"unit":"SECONDS"}', 'BR-M05-28', 0);

INSERT INTO parameter_history (code, value, effective_from, actor_id, reason, is_default_restore)
SELECT code, current_value, UTC_TIMESTAMP(6), NULL, NULL, FALSE FROM parameter
WHERE code = 'CFG-M05-10';
