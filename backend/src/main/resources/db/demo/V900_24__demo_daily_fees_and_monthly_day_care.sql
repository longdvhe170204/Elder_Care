-- Dữ liệu demo (chỉ profile demo; Q-462, chủ dự án duyệt 2026-11-28): đủ dịch vụ cho các kỳ tính phí theo loại lưu trú.
-- Phí lưu trú giá ngày cho hai loại phòng (nội trú ngắn ngày giá ngày): giá tham khảo cao hơn giá tháng chia đều, như
-- thường lệ ở ngắn ngày. Buổi bán trú kỳ tính tháng (bán trú giá tháng; giá buổi 9321 vẫn dùng cho hợp đồng giá buổi và buổi
-- phát sinh). Mở từ 2025-01-01. Phụ phí chăm sóc đã có ở V900_23.

INSERT INTO catalog_item (id, catalog_type, module, name, sort_order, status, attributes)
SELECT s.id, 'M02.SERVICE', 'M02', s.name, 0, 'ACTIVE',
       JSON_OBJECT('type', s.type, 'unit', s.unit, 'billingPeriod', s.period, 'careLevelCode', NULL,
                   'roomTypeId', s.room_type_id, 'medicationId', NULL)
FROM (SELECT 9337 AS id, 'Phí lưu trú phòng đôi theo ngày' AS name, 'RESIDENCY_FEE' AS type, 'ngày' AS unit,
             'DAY' AS period, 9001 AS room_type_id
      UNION ALL SELECT 9338, 'Phí lưu trú phòng bốn giường theo ngày', 'RESIDENCY_FEE', 'ngày', 'DAY', 9002
      UNION ALL SELECT 9339, 'Bán trú theo tháng', 'DAY_CARE_SESSION', 'tháng', 'MONTH', NULL) s;

INSERT INTO price_version (service_id, unit_price, effective_from, effective_to) VALUES
    (9337, 180000, '2025-01-01', NULL), (9338, 110000, '2025-01-01', NULL), (9339, 4500000, '2025-01-01', NULL);
