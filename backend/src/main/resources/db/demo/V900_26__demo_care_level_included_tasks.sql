-- Dữ liệu mẫu (profile demo): danh sách việc theo mức (Q-469) cho dịch vụ chăm sóc mẫu tạo ở V900_*; cùng câu lệnh với
-- V004_100 (migration chính chạy trước dữ liệu mẫu trên schema mới nên không thấy dịch vụ mẫu). Chỉ điền khi còn trống.
UPDATE catalog_item
SET attributes = JSON_SET(attributes, '$.includedTasks', CONCAT_WS(CHAR(10),
        'Người cao tuổi tự đi lại, ăn, vệ sinh',
        'Nhân viên nhắc và hỗ trợ khi cần',
        'Đo chỉ số theo lịch chung')),
    version    = version + 1
WHERE catalog_type = 'M02.SERVICE'
  AND attributes ->> '$.type' = 'CARE'
  AND attributes ->> '$.careLevelCode' = 'BASIC'
  AND JSON_EXTRACT(attributes, '$.includedTasks') IS NULL;

UPDATE catalog_item
SET attributes = JSON_SET(attributes, '$.includedTasks', CONCAT_WS(CHAR(10),
        'Hỗ trợ một phần hằng ngày: tắm, vệ sinh, thay đồ, đi lại, đưa đi ăn',
        'Giám sát uống thuốc',
        'Đo chỉ số dày hơn')),
    version    = version + 1
WHERE catalog_type = 'M02.SERVICE'
  AND attributes ->> '$.type' = 'CARE'
  AND attributes ->> '$.careLevelCode' = 'REGULAR'
  AND JSON_EXTRACT(attributes, '$.includedTasks') IS NULL;

UPDATE catalog_item
SET attributes = JSON_SET(attributes, '$.includedTasks', CONCAT_WS(CHAR(10),
        'Phụ thuộc hoàn toàn hoặc nằm tại giường: tắm, vệ sinh, thay tã tại giường',
        'Đút ăn',
        'Xoay trở chống loét',
        'Theo dõi sát theo giờ',
        'Kỹ thuật (sonde, oxy, mở khí quản…) tính thêm phụ phí chăm sóc')),
    version    = version + 1
WHERE catalog_type = 'M02.SERVICE'
  AND attributes ->> '$.type' = 'CARE'
  AND attributes ->> '$.careLevelCode' = 'SPECIAL'
  AND JSON_EXTRACT(attributes, '$.includedTasks') IS NULL;
