-- Q-492 (2026-12-01): bỏ "thay đổi nhỏ" của điều chỉnh hợp đồng. Mọi yêu cầu chỉ Quản lý viện duyệt, nên Hành chính (AC-09)
-- không còn quyền Duyệt yêu cầu thay đổi lưu trú (ô D, chú thích 42 của Phụ lục 27); quyền Xem bỏ chú thích 42.
-- Cú pháp MySQL 8.0 và 8.4.
DELETE FROM permission_matrix
WHERE role = 'AC-09' AND function_code = 'RESIDENCY_CHANGE_REQUEST' AND operation = 'APPROVE' AND source = 'APPENDIX_27';

UPDATE permission_matrix
SET footnote_codes = '[]'
WHERE role = 'AC-09' AND function_code = 'RESIDENCY_CHANGE_REQUEST' AND operation = 'VIEW' AND source = 'APPENDIX_27';
