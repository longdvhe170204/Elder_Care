-- CFG-M13-02 (BR-M13-03, Q-97): chủ dự án 2026-12-19 bỏ giờ yên tĩnh 21:00–07:00; thông báo Nhẹ, Trung bình cho người
-- thân, người cao tuổi gửi ngay mọi lúc. Hai mốc bằng nhau là không có giờ yên tĩnh (QuietHours). Thông báo đang giữ được
-- đưa về tới hạn để việc 20 giây RELEASE_QUIET_HOURS gửi ngay sau khi khởi động.
-- Lịch sử tham số ghi ở status_history loại M15.PARAMETER như V099_36. Cú pháp MySQL 8.0 và 8.4.
UPDATE parameter
SET description   = 'Giờ yên tĩnh cho thông báo người thân (hai mốc bằng nhau: không áp dụng)',
    default_value = '{"from":"00:00","to":"00:00"}',
    current_value = '{"from":"00:00","to":"00:00"}',
    version       = version + 1
WHERE code = 'CFG-M13-02';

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
WHERE code IN ('CFG-M13-02');

UPDATE notification
SET scheduled_send_at = UTC_TIMESTAMP(6)
WHERE status = 'HELD_FOR_QUIET_HOURS'
  AND scheduled_send_at > UTC_TIMESTAMP(6);
