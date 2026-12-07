-- Dữ liệu demo (chỉ profile demo): hợp đồng nội trú mẫu thiếu dòng phí lưu trú nên phí bị tính theo giá danh mục hiện
-- hành (tăng ở V900_29), trái quy tắc giữ giá theo hợp đồng (Q-25). Dòng phiên bản cũ đã khóa nên thêm một phiên bản nội
-- dung cùng ngày hiệu lực, thêm dịch vụ phí lưu trú theo loại phòng, kỳ tính phí và đơn giá lúc hợp đồng bắt đầu.
-- Khoản phí đã lập trước đó không đổi.

CREATE TEMPORARY TABLE demo_fee_line AS
SELECT v.id AS version_id, v.contract_id, c.start_date,
       (SELECT MIN(s.id) FROM catalog_item s
        WHERE s.catalog_type = 'M02.SERVICE' AND s.status = 'ACTIVE' AND s.attributes ->> '$.type' = 'RESIDENCY_FEE'
          AND s.attributes ->> '$.roomTypeId' = v.content ->> '$.roomTypeId'
          AND s.attributes ->> '$.billingPeriod' = v.content ->> '$.residencyFeeBillingPeriod') AS service_id
FROM contract c
         JOIN contract_version v ON v.kind = 'CONTENT' AND v.contract_id = c.id AND v.sequence_no =
    (SELECT MAX(x.sequence_no) FROM contract_version x WHERE x.kind = 'CONTENT' AND x.contract_id = c.id)
WHERE c.status = 'ACTIVE' AND c.residence_type <> 'DAY_CARE';

ALTER TABLE demo_fee_line ADD COLUMN price DECIMAL(15, 0);

-- Giá của phiên bản đơn giá đang áp lúc hợp đồng bắt đầu; dịch vụ mở sau ngày đó thì lấy phiên bản đầu tiên
UPDATE demo_fee_line d
SET d.price = COALESCE(
        (SELECT p.unit_price FROM price_version p
         WHERE p.service_id = d.service_id AND p.effective_from <= d.start_date
         ORDER BY p.effective_from DESC LIMIT 1),
        (SELECT p.unit_price FROM price_version p
         WHERE p.service_id = d.service_id
         ORDER BY p.effective_from LIMIT 1));

DELETE d FROM demo_fee_line d
         JOIN contract_version v ON v.id = d.version_id
WHERE d.price IS NULL
   OR JSON_CONTAINS(v.content -> '$.services[*].serviceId', CAST(d.service_id AS JSON));

INSERT INTO contract_version (kind, contract_id, sequence_no, effective_from, content, residence_type, care_level,
                              end_date, room_type_id, deposit_amount, created_at, locked_at)
SELECT 'CONTENT', v.contract_id, v.sequence_no + 1, v.effective_from,
       JSON_ARRAY_APPEND(v.content, '$.services',
                         JSON_OBJECT('serviceId', d.service_id, 'inPackage', TRUE, 'quantity', 1,
                                     'customUnitPrice', NULL, 'recordedUnitPrice', d.price)),
       v.residence_type, v.care_level, v.end_date, v.room_type_id, v.deposit_amount, v.created_at, v.locked_at
FROM demo_fee_line d
         JOIN contract_version v ON v.id = d.version_id;

DROP TEMPORARY TABLE demo_fee_line;
