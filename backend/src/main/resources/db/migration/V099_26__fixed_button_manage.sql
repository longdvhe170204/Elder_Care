-- Quản lý viện khai báo, bật, tắt nút trên web (2026-12-08): cho tài khoản ứng dụng thêm dòng và đổi cột active.
GRANT INSERT, UPDATE (active) ON fixed_button TO 'eldercare_app'@'%';
