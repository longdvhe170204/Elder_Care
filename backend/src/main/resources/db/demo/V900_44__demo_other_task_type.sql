-- Dữ liệu demo (chỉ profile demo; Q-525, 2026-12-13): loại công việc "Việc khác" cho mục kế hoạch chăm sóc mà danh mục
-- chưa có loại phù hợp. Bác sĩ ghi rõ việc ở Nội dung, chọn vai trò thực hiện và kết quả cần ghi trên mục. Không tính phí,
-- không gắn chỉ số đo, không chuyên môn (Nhân viên chăm sóc hoặc Điều dưỡng làm). Ở môi trường thật Quản lý viện tự thêm
-- loại này ở Danh mục công việc chăm sóc.
-- Cú pháp dùng được ở MySQL 8.0 và 8.4.

INSERT INTO catalog_item (catalog_type, module, name, sort_order, status, attributes)
SELECT 'M04.TASK_TYPE', 'M04', 'Việc khác', 99, 'ACTIVE',
       JSON_OBJECT('group', 'OTHER', 'professional', CAST('false' AS JSON), 'resultType', 'PERFORMED',
                   'defaultRole', 'CAREGIVER', 'defaultImportance', 'NORMAL',
                   'windowBeforeMinutes', NULL, 'windowAfterMinutes', NULL,
                   'billable', CAST('false' AS JSON), 'serviceId', NULL, 'upperLimit', NULL, 'vitalSignType', NULL,
                   'certificates', JSON_ARRAY(), 'legacy', NULL, 'estimatedMinutes', 15)
WHERE NOT EXISTS (SELECT 1 FROM catalog_item WHERE catalog_type = 'M04.TASK_TYPE' AND name = 'Việc khác');
