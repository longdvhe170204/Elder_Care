-- Dữ liệu demo (chỉ profile demo; Q-508, 2026-12-10): việc kỹ thuật điều dưỡng của phụ phí chăm sóc (V900_23). Mỗi loại
-- công việc gắn một dịch vụ phụ phí và giờ làm hằng ngày; người cao tuổi có dịch vụ trong hợp đồng có việc ở mỗi giờ khi
-- Trưởng tầng gửi việc của ca. Điều dưỡng làm, không tính phí theo lần (phụ phí đã thu theo tháng).
-- Cú pháp dùng được ở MySQL 8.0 và 8.4.

INSERT INTO catalog_item (catalog_type, module, name, sort_order, status, attributes)
SELECT 'M04.TASK_TYPE', 'M04', t.name, t.sort_order, 'ACTIVE',
       JSON_OBJECT('group', 'OTHER', 'professional', CAST('true' AS JSON), 'resultType', 'PERFORMED',
                   'defaultRole', 'NURSING_STAFF', 'defaultImportance', t.importance,
                   'windowBeforeMinutes', NULL, 'windowAfterMinutes', NULL,
                   'billable', CAST('false' AS JSON), 'serviceId', t.service_id, 'upperLimit', NULL,
                   'vitalSignType', NULL, 'certificates', JSON_ARRAY(), 'legacy', NULL,
                   'estimatedMinutes', t.minutes, 'serviceTimes', CAST(t.times AS JSON))
FROM (SELECT 'Cho ăn qua sonde' AS name, 15 AS sort_order, 'MANDATORY' AS importance, 9331 AS service_id,
             20 AS minutes, '["06:00", "11:00", "17:00", "21:00"]' AS times
      UNION ALL SELECT 'Chăm sóc sonde tiểu', 16, 'IMPORTANT', 9332, 15, '["08:00", "20:00"]'
      UNION ALL SELECT 'Thay băng vết thương', 17, 'IMPORTANT', 9333, 15, '["09:00"]'
      UNION ALL SELECT 'Thay băng vết loét', 18, 'IMPORTANT', 9334, 20, '["09:00", "21:00"]'
      UNION ALL SELECT 'Chăm sóc mở khí quản', 19, 'MANDATORY', 9335, 20, '["08:00", "14:00", "20:00"]'
      UNION ALL SELECT 'Theo dõi thở oxy, hút đàm', 20, 'MANDATORY', 9336, 15, '["07:00", "13:00", "19:00"]') t
WHERE EXISTS (SELECT 1 FROM catalog_item s WHERE s.id = t.service_id AND s.catalog_type = 'M02.SERVICE')
  AND NOT EXISTS (SELECT 1 FROM catalog_item c WHERE c.catalog_type = 'M04.TASK_TYPE' AND c.name = t.name);
