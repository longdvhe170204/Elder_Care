-- 2026-12-11 (BF-06): Quản lý viện đổi phòng của nút đã có trên web; tài khoản ứng dụng chỉ được sửa hai cột này (khóa nút, tầng không đổi).
GRANT UPDATE (room_id, location_label) ON fixed_button TO 'eldercare_app'@'%';
