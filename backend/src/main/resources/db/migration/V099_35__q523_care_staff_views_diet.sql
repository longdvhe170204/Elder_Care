-- Q-523 (2026-12-14): Nhân viên chăm sóc xem chế độ ăn của người cao tuổi được phân công để đối chiếu khi phục vụ (BR-M08-14).
INSERT INTO permission_matrix (role, function_code, operation, scope, footnote_codes, source)
VALUES ('AC-05', 'DIET', 'VIEW', 'ASSIGNED', '[]', 'APPENDIX_27');
