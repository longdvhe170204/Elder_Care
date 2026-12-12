-- Q-521 (2026-12-12): Bác sĩ duyệt thực đơn tuần thay Quản lý viện (sửa Q-454). Quản lý viện vẫn xem (V002_04).
DELETE FROM permission_matrix
WHERE role = 'AC-01'
  AND function_code = 'DISH_MENU'
  AND operation = 'APPROVE'
  AND source = 'APPENDIX_27';

INSERT INTO permission_matrix (role, function_code, operation, scope, footnote_codes, source)
VALUES ('AC-03', 'DISH_MENU', 'APPROVE', 'FACILITY', '[]', 'APPENDIX_27');
