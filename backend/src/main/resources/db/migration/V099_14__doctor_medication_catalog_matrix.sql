-- Mở rộng quyền cấu hình danh mục thuốc và dị nguyên/hoạt chất cho Bác sĩ (AC-03) cùng Quản lý viện (AC-01):
-- Bác sĩ cần thêm thuốc mới (biệt dược/đơn ngoài viện) và bổ sung hoạt chất đúng chuyên môn dược lý.
-- Phụ lục 27: "Danh mục thuốc" và "Danh mục dị nguyên, mức độ dị ứng, nguồn thông tin, nhu cầu chăm sóc"
-- đổi cột Bác sĩ từ X sang C (VIEW đã có từ V002_04; bổ sung CREATE, UPDATE). Đối chiếu bằng PermissionMatrixMatchesSourceIT.

INSERT INTO permission_matrix (role, function_code, operation, scope, footnote_codes, source)
VALUES ('AC-03', 'MEDICATION_CATALOG', 'CREATE', 'FACILITY', '[]', 'APPENDIX_27'),
       ('AC-03', 'MEDICATION_CATALOG', 'UPDATE', 'FACILITY', '[]', 'APPENDIX_27'),
       ('AC-03', 'HEALTH_CATALOGS', 'CREATE', 'FACILITY', '[]', 'APPENDIX_27'),
       ('AC-03', 'HEALTH_CATALOGS', 'UPDATE', 'FACILITY', '[]', 'APPENDIX_27');
