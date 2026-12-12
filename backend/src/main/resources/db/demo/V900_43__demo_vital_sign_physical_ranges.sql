-- Dữ liệu demo (chỉ profile demo; chủ dự án 2026-12-13): khoảng hợp lệ vật lý của chỉ số (CFG-M06-03, "Theo danh mục chỉ
-- số"), làm thay Quản lý viện để Bác sĩ lập được ngưỡng và giá trị phi vật lý bị chặn. Đây là khoảng loại lỗi gõ, rộng
-- hơn nhiều so với ngưỡng cảnh báo, không phải chỉ định y khoa. Đổi tham số ghi như V900_13. Cú pháp dùng được ở MySQL
-- 8.0 và 8.4.

SET @demo_at = UTC_TIMESTAMP(6);
SET @manager = (SELECT id FROM account WHERE username = 'demo.quanly');
SET @ranges = JSON_OBJECT(
    'BLOOD_PRESSURE', JSON_OBJECT('SYSTOLIC', JSON_OBJECT('min', 50, 'max', 300),
                                  'DIASTOLIC', JSON_OBJECT('min', 20, 'max', 200)),
    'HEART_RATE', JSON_OBJECT('VALUE', JSON_OBJECT('min', 20, 'max', 300)),
    'BODY_TEMPERATURE', JSON_OBJECT('VALUE', JSON_OBJECT('min', 30, 'max', 45)),
    'SPO2', JSON_OBJECT('VALUE', JSON_OBJECT('min', 50, 'max', 100)),
    'BLOOD_GLUCOSE', JSON_OBJECT('VALUE', JSON_OBJECT('min', 1, 'max', 50)),
    'WEIGHT', JSON_OBJECT('VALUE', JSON_OBJECT('min', 20, 'max', 250)));

UPDATE parameter
SET current_value = @ranges, version = version + 1, changed_at = @demo_at, changed_by = @manager
WHERE code = 'CFG-M06-03';

INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, starts_at, command, actor_id, by_system,
                            reason, details, unique_key)
VALUES ('M15.PARAMETER', 0, 'CFG-M06-03', 'M15', 'POINT', @demo_at, 'CHANGE', @manager, FALSE,
        'Cài đặt ban đầu của viện (dữ liệu demo)', JSON_OBJECT('value', @ranges),
        CONCAT('M15.PARAMETER:CFG-M06-03:', DATE_FORMAT(@demo_at, '%Y-%m-%dT%H:%i:%s.%f')));
