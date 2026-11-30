-- Phụ lục 25 thêm CFG-M02-19 (2026-11-30, Q-479; 004 FR-030): số tháng phí cố định của khoản cần đặt cọc, hệ thống tính khi
-- lưu hợp đồng. Mẫu V099_09: lịch sử tham số ở status_history loại M15.PARAMETER. Cú pháp MySQL 8.0 và 8.4.

INSERT INTO parameter (code, description, kind, unit, constraints, default_value, current_value, used_in, version)
VALUES ('CFG-M02-19', 'Số tháng phí cố định của khoản cần đặt cọc', 'INTEGER', 'MONTHS', '{"min":1}', '1', '1', '6.5, Q-479', 0);

-- Giá trị đầu là một lần đổi của Bộ lập lịch (actor_id NULL), như V099_09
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
WHERE code = 'CFG-M02-19';
