-- Dữ liệu demo (chỉ profile demo; chủ dự án yêu cầu 2026-12-01): đổi lịch sinh hoạt hằng ngày theo "Lịch sinh hoạt hằng
-- ngày" của Viện dưỡng lão ALH (duonglaoalh.com, trang Bảng giá dịch vụ). Không sửa V900_13, V900_16 vì đã áp trên các máy
-- chạy demo (Flyway kiểm checksum).
--   1. Mốc sinh hoạt cố định (005 FR-056, M04.DAILY_ROUTINE): mọi mốc đang Hiệu lực thêm phiên bản ngừng từ hôm nay và
--      chuyển Ngừng hiệu lực (như lệnh Ngừng của Quản lý viện); thêm 10 mốc của ALH áp dụng từ hôm nay. Giờ uống thuốc
--      (7h30, 11h00, 18h00) không thành mốc: lịch không hiện thuốc (FR-055). Giờ bữa không thành mốc: lịch lấy giờ bữa ở 011.
--   2. Giờ bữa dự kiến CFG-M08-04: sáng 07:00, trưa 11:00, bữa xế (AFTERNOON_SNACK) 14:00, tối 17:00; chỉ đổi mã bữa đã có
--      trong mealTimes. Ghi như ParameterStore: tăng version, thêm dòng lịch sử M15.PARAMETER.
-- Cú pháp dùng được ở MySQL 8.0 và 8.4.

SET @demo_at = UTC_TIMESTAMP(6);
SET @today = DATE(@demo_at + INTERVAL 7 HOUR);
SET @manager = (SELECT id FROM account WHERE username = 'demo.quanly');

-- 1a. Ngừng các mốc cũ (giữ tên, giờ, loại công việc của phiên bản cuối)
UPDATE catalog_item
SET attributes = JSON_ARRAY_APPEND(attributes, '$.versions',
        JSON_OBJECT('from', DATE_FORMAT(@today, '%Y-%m-%d'),
                    'name', JSON_UNQUOTE(JSON_EXTRACT(attributes, '$.versions[last].name')),
                    'time', JSON_UNQUOTE(JSON_EXTRACT(attributes, '$.versions[last].time')),
                    'active', CAST('false' AS JSON),
                    'taskTypeId', JSON_EXTRACT(attributes, '$.versions[last].taskTypeId'))),
    status = 'INACTIVE',
    version = version + 1
WHERE catalog_type = 'M04.DAILY_ROUTINE' AND status = 'ACTIVE';

-- 1b. Mốc của ALH. Khung 8h30 và 15h00 tách theo người làm: mốc có loại công việc (Q-475) thành mục mặc định của kế hoạch
--     chăm sóc đầu tiên, vai trò theo loại công việc (Tắm: Nhân viên chăm sóc; Tập phục hồi chức năng: Điều dưỡng, có
--     tính phí); "Sinh hoạt chung" không gắn loại, chỉ hiển thị. Không tìm thấy loại công việc thì mốc chỉ hiển thị.
SET @bathing = (SELECT id FROM catalog_item
                WHERE catalog_type = 'M04.TASK_TYPE' AND name = 'Tắm' AND status = 'ACTIVE' ORDER BY id LIMIT 1);
SET @rehabilitation = (SELECT id FROM catalog_item
                       WHERE catalog_type = 'M04.TASK_TYPE' AND name = 'Tập phục hồi chức năng' AND status = 'ACTIVE'
                       ORDER BY id LIMIT 1);

INSERT INTO catalog_item (catalog_type, module, name, sort_order, status, attributes)
SELECT 'M04.DAILY_ROUTINE', 'M04', r.name, r.sort_order, 'ACTIVE',
       JSON_OBJECT('versions', JSON_ARRAY(JSON_OBJECT('from', DATE_FORMAT(@today, '%Y-%m-%d'), 'name', r.name,
                                                      'time', r.at, 'active', CAST('true' AS JSON),
                                                      'taskTypeId', r.task_type_id)))
FROM (SELECT 'Tắm' AS name, '08:30' AS at, 1 AS sort_order, @bathing AS task_type_id
      UNION ALL SELECT 'Luyện tập xoa bóp vật lý trị liệu buổi sáng', '08:30', 2, @rehabilitation
      UNION ALL SELECT 'Sinh hoạt chung buổi sáng', '08:30', 3, NULL
      UNION ALL SELECT 'Ngủ trưa', '12:00', 4, NULL
      UNION ALL SELECT 'Thức dậy', '14:00', 5, NULL
      UNION ALL SELECT 'Luyện tập xoa bóp vật lý trị liệu buổi chiều', '15:00', 6, @rehabilitation
      UNION ALL SELECT 'Sinh hoạt chung buổi chiều', '15:00', 7, NULL
      UNION ALL SELECT 'Xem tivi', '18:00', 8, NULL
      UNION ALL SELECT 'Nghỉ ngơi', '19:00', 9, NULL
      UNION ALL SELECT 'Đi ngủ', '21:00', 10, NULL) r;

-- 2. Giờ bữa dự kiến
UPDATE parameter
SET current_value = JSON_REPLACE(current_value,
                                 '$.mealTimes.BREAKFAST', '07:00',
                                 '$.mealTimes.LUNCH', '11:00',
                                 '$.mealTimes.AFTERNOON_SNACK', '14:00',
                                 '$.mealTimes.DINNER', '17:00'),
    version = version + 1, changed_at = @demo_at, changed_by = @manager
WHERE code = 'CFG-M08-04' AND JSON_TYPE(JSON_EXTRACT(current_value, '$.mealTimes')) = 'OBJECT';
SET @meal_times_changed = ROW_COUNT();

INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, starts_at, command, actor_id, by_system,
                            reason, details, unique_key)
SELECT 'M15.PARAMETER', 0, p.code, 'M15', 'POINT', @demo_at, 'CHANGE', @manager, FALSE,
       'Giờ bữa theo lịch sinh hoạt hằng ngày của viện (dữ liệu demo)', JSON_OBJECT('value', p.current_value),
       CONCAT('M15.PARAMETER:', p.code, ':', DATE_FORMAT(@demo_at, '%Y-%m-%dT%H:%i:%s.%f'))
FROM parameter p
WHERE p.code = 'CFG-M08-04' AND @meal_times_changed > 0;
