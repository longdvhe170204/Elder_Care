-- 2026-12-11 (BF-06, đề xuất của Đức Anh): nút khẩn cấp cố định gắn với một phòng cụ thể để khi gắn người cao tuổi
-- vào cảnh báo thì gợi ý các cụ đang ở phòng đó. Cột để trống với nút cũ (chỉ có tầng và nhãn vị trí).
-- Không khóa ngoại: phòng thuộc module 003, giữ ranh giới module (kiểm hợp lệ ở FixedButtonAdminService).
ALTER TABLE fixed_button ADD COLUMN room_id BIGINT NULL AFTER floor_area_id;
