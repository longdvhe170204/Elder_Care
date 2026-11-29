-- Q-465 (chủ dự án chốt 2026-11-29, BF-13): Phụ lục 27 thêm dòng "Giao Trưởng tầng" (UC-104): Quản lý viện T, Trưởng tầng X.
-- Quy đổi ô như V002_04: T của Quản lý viện thành xem, tạo, sửa toàn viện; X thành xem. Dòng không có chú thích.
-- PermissionMatrixMatchesSourceIT đối chiếu từng ô. Cú pháp dùng được ở MySQL 8.0 và 8.4 (research R-01 của 000).

INSERT INTO permission_matrix (role, function_code, operation, scope, footnote_codes, source)
VALUES ('AC-01', 'FLOOR_MANAGER_ASSIGNMENT', 'VIEW', 'FACILITY', '[]', 'APPENDIX_27'),
       ('AC-01', 'FLOOR_MANAGER_ASSIGNMENT', 'CREATE', 'FACILITY', '[]', 'APPENDIX_27'),
       ('AC-01', 'FLOOR_MANAGER_ASSIGNMENT', 'UPDATE', 'FACILITY', '[]', 'APPENDIX_27'),
       ('AC-02', 'FLOOR_MANAGER_ASSIGNMENT', 'VIEW', 'FACILITY', '[]', 'APPENDIX_27');
