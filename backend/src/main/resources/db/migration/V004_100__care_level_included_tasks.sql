-- Q-469 (chủ dự án chốt 2026-11-30; 004 FR-034, nghiep-vu mục 4, 6.4): dịch vụ chăm sóc theo mức có danh sách việc theo
-- cường độ, mỗi dòng một việc, Quản lý viện sửa được ở danh mục dịch vụ. Điền giá trị khởi tạo cho dịch vụ chăm sóc đang có
-- chưa có danh sách (thuộc tính JSON includedTasks của catalog_item loại M02.SERVICE); dịch vụ mới do Quản lý viện nhập.
-- Đánh số 100 sau V004_99 (Flyway so số theo từng phần, 100 > 99). Cú pháp dùng được ở MySQL 8.0 và 8.4.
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
