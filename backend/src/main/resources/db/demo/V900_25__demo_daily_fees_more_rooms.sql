-- Dữ liệu demo (chỉ profile demo; Q-462): phí lưu trú giá ngày cho hai loại phòng thêm ở V900_14 (phòng đơn 9003, phòng ba
-- giường 9004; cả hai phục vụ nội trú ngắn ngày). Tách khỏi V900_24 vì V900_24 đã chạy trên máy kiểm. Mở từ 2025-01-01.

INSERT INTO catalog_item (id, catalog_type, module, name, sort_order, status, attributes)
SELECT s.id, 'M02.SERVICE', 'M02', s.name, 0, 'ACTIVE',
       JSON_OBJECT('type', 'RESIDENCY_FEE', 'unit', 'ngày', 'billingPeriod', 'DAY', 'careLevelCode', NULL,
                   'roomTypeId', s.room_type_id, 'medicationId', NULL)
FROM (SELECT 9340 AS id, 'Phí lưu trú phòng đơn theo ngày' AS name, 9003 AS room_type_id
      UNION ALL SELECT 9341, 'Phí lưu trú phòng ba giường theo ngày', 9004) s;

INSERT INTO price_version (service_id, unit_price, effective_from, effective_to) VALUES
    (9340, 280000, '2025-01-01', NULL), (9341, 140000, '2025-01-01', NULL);
