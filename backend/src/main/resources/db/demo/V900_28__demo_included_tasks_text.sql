-- Dữ liệu mẫu (profile demo), cùng câu lệnh với V004_101: V900_27 ghép danh sách việc của mức bằng CHAR(10) không ghi USING nên MySQL coi là chuỗi nhị phân; cột JSON lưu
-- giá trị nhị phân, đọc ra "base64:type15:<base64>". Giải mã lại thành văn bản utf8mb4 (mỗi dòng một việc). Giá trị đã
-- là văn bản (Quản lý viện sửa qua API) thì giữ nguyên. Cú pháp dùng được ở MySQL 8.0 và 8.4.
UPDATE catalog_item
SET attributes = JSON_SET(attributes, '$.includedTasks',
        CONVERT(FROM_BASE64(SUBSTRING(attributes ->> '$.includedTasks', 15)) USING utf8mb4)),
    version    = version + 1
WHERE catalog_type = 'M02.SERVICE'
  AND attributes ->> '$.includedTasks' LIKE 'base64:type15:%';
