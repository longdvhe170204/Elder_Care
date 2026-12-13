-- Dữ liệu demo (chỉ profile demo; chủ dự án 2026-12-13): loại công việc đo chỉ số (kết quả MEASURED_VALUE), để checklist
-- ca ghi được chỉ số (007 đã là nguồn ghi). vitalSignType là mã trong danh mục chỉ số (V007_12).
-- Cú pháp dùng được ở MySQL 8.0 và 8.4.

INSERT INTO catalog_item (catalog_type, module, name, sort_order, status, attributes)
SELECT 'M04.TASK_TYPE', 'M04', t.name, t.sort_order, 'ACTIVE',
       JSON_OBJECT('group', 'OTHER', 'professional', CAST('false' AS JSON), 'resultType', 'MEASURED_VALUE',
                   'defaultRole', 'NURSING_STAFF', 'defaultImportance', 'MANDATORY',
                   'windowBeforeMinutes', NULL, 'windowAfterMinutes', NULL,
                   'billable', CAST('false' AS JSON), 'serviceId', NULL, 'upperLimit', NULL,
                   'vitalSignType', t.vital_sign, 'certificates', JSON_ARRAY(), 'legacy', NULL,
                   'estimatedMinutes', 5, 'serviceTimes', JSON_ARRAY())
FROM (SELECT 'Đo huyết áp' AS name, 21 AS sort_order, 'BLOOD_PRESSURE' AS vital_sign
      UNION ALL SELECT 'Đo nhiệt độ', 22, 'BODY_TEMPERATURE') t
WHERE EXISTS (SELECT 1 FROM catalog_item v WHERE v.catalog_type = 'M06.VITAL_SIGN' AND v.code = t.vital_sign)
  AND NOT EXISTS (SELECT 1 FROM catalog_item c WHERE c.catalog_type = 'M04.TASK_TYPE' AND c.name = t.name);
