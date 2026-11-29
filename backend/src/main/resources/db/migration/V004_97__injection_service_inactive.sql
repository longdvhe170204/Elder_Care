-- Q-464 (chủ dự án chốt 2026-11-29; tiếp Q-461): viện không khám chữa bệnh nên bỏ loại dịch vụ "tiêm".
-- Dịch vụ loại INJECTION đang có chuyển Ngừng hiệu lực: không đăng ký mới, không thêm qua phụ lục; khoản chi phí, dòng
-- hợp đồng đã ghi giữ nguyên để truy vết (dịch vụ đã tham chiếu chỉ Ngừng hiệu lực, không xóa; FR-034).
-- Cú pháp dùng được ở MySQL 8.0 và 8.4 (research R-01 của 000).

UPDATE catalog_item
SET status = 'INACTIVE'
WHERE catalog_type = 'M02.SERVICE'
  AND status = 'ACTIVE'
  AND attributes ->> '$.type' = 'INJECTION';
