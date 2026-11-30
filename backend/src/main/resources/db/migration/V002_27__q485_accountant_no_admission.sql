-- Q-485 (chủ dự án chốt 2026-12-01): Phụ lục 27 dòng "Tiếp nhận, hợp đồng, đặt cọc" bỏ ô T²⁶ của Kế toán (AC-14):
-- Kế toán không xem lượt đăng ký, hồ sơ tiếp nhận, hợp đồng; thu tiền ban đầu theo dòng "Số dư, thu chi", số cần thu
-- lấy ở sổ số dư. PermissionMatrixMatchesSourceIT đối chiếu từng ô. Cú pháp dùng được ở MySQL 8.0 và 8.4 (research R-01
-- của 000).

DELETE FROM permission_matrix
WHERE role = 'AC-14'
  AND function_code = 'ADMISSION_CONTRACT_DEPOSIT'
  AND source = 'APPENDIX_27';
