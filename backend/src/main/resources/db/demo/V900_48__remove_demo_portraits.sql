-- V900_46 và V900_47 đã chạy trên máy demo. Chỉ gỡ liên kết ảnh minh họa của V900_46,
-- giữ ảnh người dùng tải lên và siêu dữ liệu tệp đã gắn theo FR-051.
UPDATE resident r
JOIN file f ON f.id = r.photo_file_id AND f.owner_id = r.id
SET r.photo_file_id = NULL
WHERE f.owner_type = 'M01.RESIDENT_PHOTO'
  AND f.uuid = CONCAT('decade00-0000-4000-8000-', LPAD(r.id, 12, '0'));
