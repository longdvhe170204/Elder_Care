-- Dữ liệu demo (chỉ profile demo; chủ dự án duyệt 2026-12-10, chạy thử UAT): vài món ăn đang dùng để Nhân viên bếp lập
-- được thực đơn tuần ngay, không phải khai báo món trước. Từ Q-445 món không cần Bác sĩ xác nhận phiên bản (ghi chú cũ ở
-- V900_05 không còn đúng); thực đơn vẫn tạo bằng ứng dụng. Thuộc tính JSON theo DishAttributes; confirmed_by, confirmed_at
-- như lệnh Đưa vào dùng của Nhân viên bếp ghi.

SET @kitchen = (SELECT id FROM account WHERE username = 'demo.bep');

INSERT INTO catalog_item (catalog_type, module, name, sort_order, status, attributes, confirmed_by, confirmed_at)
SELECT 'M08.DISH', 'M08', d.name, 0, 'ACTIVE',
       JSON_OBJECT('status', 'ACTIVE', 'everActive', CAST('true' AS JSON)), @kitchen, UTC_TIMESTAMP(6)
FROM (SELECT 'Cháo thịt bằm' AS name
      UNION ALL SELECT 'Phở gà'
      UNION ALL SELECT 'Cơm trắng'
      UNION ALL SELECT 'Cá basa hấp gừng'
      UNION ALL SELECT 'Thịt heo kho trứng cút'
      UNION ALL SELECT 'Canh bí đỏ thịt bằm'
      UNION ALL SELECT 'Rau cải luộc'
      UNION ALL SELECT 'Sữa chua') d
WHERE NOT EXISTS (SELECT 1 FROM catalog_item c WHERE c.catalog_type = 'M08.DISH' AND c.name = d.name);
