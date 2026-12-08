-- Dữ liệu demo (chỉ profile demo): xoa bóp mặc định không tính phí.
-- V900_31 gắn hai mốc "Luyện tập xoa bóp vật lý trị liệu buổi sáng/chiều" vào loại "Tập phục hồi chức năng", loại có tính
-- phí (dịch vụ Phục hồi chức năng). Mốc có loại công việc thành việc mặc định của mọi người cao tuổi (Q-475) nên mỗi lần
-- ghi nhận sinh một nguồn chi phí, trái Q-464 (xoa bóp, tập nhẹ đã gồm trong phí chăm sóc theo mức).
--   1. Thêm loại công việc "Xoa bóp, tập nhẹ" không tính phí (vai trò, mức quan trọng như loại cũ: Điều dưỡng, Quan trọng).
--      "Tập phục hồi chức năng" giữ tính phí cho người đăng ký dịch vụ phục hồi riêng.
--   2. Hai mốc xoa bóp đổi sang loại mới từ hôm nay: phiên bản cuối đã áp từ hôm nay thì sửa phiên bản đó (mỗi ngày chỉ một
--      phiên bản, như DailyRoutineAttributes.with), không thì thêm phiên bản mới.
--   3. Việc xoa bóp đã lập từ hai mốc mà chưa đóng: bỏ tính phí (giữ loại công việc đã ghi trên việc).
-- Cú pháp dùng được ở MySQL 8.0 và 8.4.

SET @today = DATE(UTC_TIMESTAMP(6) + INTERVAL 7 HOUR);
SET @rehabilitation = (SELECT id FROM catalog_item
                       WHERE catalog_type = 'M04.TASK_TYPE' AND name = 'Tập phục hồi chức năng' AND status = 'ACTIVE'
                       ORDER BY id LIMIT 1);

-- 1. Loại công việc mới
INSERT INTO catalog_item (catalog_type, module, name, sort_order, status, attributes)
SELECT 'M04.TASK_TYPE', 'M04', 'Xoa bóp, tập nhẹ', 14, 'ACTIVE',
       JSON_OBJECT('group', 'REHABILITATION', 'professional', CAST('true' AS JSON), 'resultType', 'PERFORMED',
                   'defaultRole', 'NURSING_STAFF', 'defaultImportance', 'IMPORTANT',
                   'windowBeforeMinutes', NULL, 'windowAfterMinutes', NULL,
                   'billable', CAST('false' AS JSON), 'serviceId', NULL, 'upperLimit', NULL, 'vitalSignType', NULL,
                   'certificates', JSON_ARRAY(), 'legacy', NULL, 'estimatedMinutes', 30)
WHERE @rehabilitation IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM catalog_item WHERE catalog_type = 'M04.TASK_TYPE' AND name = 'Xoa bóp, tập nhẹ');
SET @massage = (SELECT id FROM catalog_item
                WHERE catalog_type = 'M04.TASK_TYPE' AND name = 'Xoa bóp, tập nhẹ' ORDER BY id LIMIT 1);

-- 2. Hai mốc xoa bóp (đang dùng, phiên bản cuối gắn loại phục hồi có tính phí)
CREATE TEMPORARY TABLE demo_massage_routine AS
SELECT id FROM catalog_item
WHERE catalog_type = 'M04.DAILY_ROUTINE'
  AND status = 'ACTIVE'
  AND name LIKE '%xoa bóp%'
  AND CAST(JSON_EXTRACT(attributes, '$.versions[last].taskTypeId') AS UNSIGNED) = @rehabilitation
  AND @massage IS NOT NULL;

UPDATE catalog_item
SET attributes = JSON_SET(attributes, '$.versions[last].taskTypeId', @massage),
    version    = version + 1
WHERE id IN (SELECT id FROM demo_massage_routine)
  AND JSON_UNQUOTE(JSON_EXTRACT(attributes, '$.versions[last].from')) >= DATE_FORMAT(@today, '%Y-%m-%d');

UPDATE catalog_item
SET attributes = JSON_ARRAY_APPEND(attributes, '$.versions',
        JSON_OBJECT('from', DATE_FORMAT(@today, '%Y-%m-%d'),
                    'name', JSON_UNQUOTE(JSON_EXTRACT(attributes, '$.versions[last].name')),
                    'time', JSON_UNQUOTE(JSON_EXTRACT(attributes, '$.versions[last].time')),
                    'active', CAST('true' AS JSON),
                    'taskTypeId', @massage)),
    version    = version + 1
WHERE id IN (SELECT id FROM demo_massage_routine)
  AND JSON_UNQUOTE(JSON_EXTRACT(attributes, '$.versions[last].from')) < DATE_FORMAT(@today, '%Y-%m-%d');

-- 3. Việc chưa đóng lập từ hai mốc: bỏ tính phí
UPDATE care_task
SET data    = JSON_SET(data, '$.billable', CAST('false' AS JSON), '$.serviceId', NULL),
    version = version + 1
WHERE basis_type = 'DAILY_ROUTINE'
  AND basis_id IN (SELECT id FROM demo_massage_routine)
  AND status IN ('DRAFT', 'NOT_YET_DUE', 'DUE', 'OVERDUE')
  AND locked_at IS NULL
  AND JSON_EXTRACT(data, '$.billable') = CAST('true' AS JSON);

DROP TEMPORARY TABLE demo_massage_routine;
