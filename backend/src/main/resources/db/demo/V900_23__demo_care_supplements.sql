-- Dữ liệu demo (chỉ profile demo; Q-464, chủ dự án chốt 2026-11-29): phụ phí chăm sóc theo tháng cho người yếu, đơn giá
-- tham khảo bảng giá công khai của các viện tư nhân (sonde 1 triệu, thay băng 1–3 triệu, mở khí quản 2 triệu, oxy
-- 1,5 triệu mỗi tháng), mở từ 2025-01-01. Dịch vụ tiêm 9326 đã Ngừng hiệu lực ở V004_97.

INSERT INTO catalog_item (id, catalog_type, module, name, sort_order, status, attributes)
SELECT s.id, 'M02.SERVICE', 'M02', s.name, 0, 'ACTIVE',
       JSON_OBJECT('type', 'CARE_SUPPLEMENT', 'unit', 'tháng', 'billingPeriod', 'MONTH', 'careLevelCode', NULL,
                   'roomTypeId', NULL, 'medicationId', NULL)
FROM (SELECT 9331 AS id, 'Nuôi ăn qua sonde' AS name
      UNION ALL SELECT 9332, 'Chăm sóc sonde tiểu'
      UNION ALL SELECT 9333, 'Thay băng vết thương thông thường'
      UNION ALL SELECT 9334, 'Thay băng vết loét'
      UNION ALL SELECT 9335, 'Chăm sóc mở khí quản'
      UNION ALL SELECT 9336, 'Chăm sóc thở oxy, hút đàm') s;

INSERT INTO price_version (service_id, unit_price, effective_from, effective_to) VALUES
    (9331, 1000000, '2025-01-01', NULL), (9332, 1000000, '2025-01-01', NULL), (9333, 1000000, '2025-01-01', NULL),
    (9334, 2000000, '2025-01-01', NULL), (9335, 2000000, '2025-01-01', NULL), (9336, 1500000, '2025-01-01', NULL);
