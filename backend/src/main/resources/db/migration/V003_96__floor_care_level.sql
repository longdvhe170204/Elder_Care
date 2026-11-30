-- Q-480 (chủ dự án chốt 2026-11-30): mỗi tầng gắn đúng một mức chăm sóc; phòng, giường thuộc tầng có mức đó.
-- NULL chỉ cho tầng có sẵn chưa được gắn mức: phòng của tầng đó giữ allowed_care_levels cũ tới khi Quản lý viện gắn mức.
ALTER TABLE floor
    ADD COLUMN care_level ENUM('BASIC','FREQUENT','SPECIAL') NULL COMMENT 'Q-480: mức chăm sóc của tầng';

-- Tầng mà mọi phòng cùng cho phép đúng một mức thì nhận mức đó; còn lại để NULL, không đoán.
UPDATE floor f
JOIN (SELECT r.floor_id, MIN(JSON_UNQUOTE(JSON_EXTRACT(r.allowed_care_levels, '$[0]'))) AS level_code
      FROM room r
      GROUP BY r.floor_id
      HAVING MIN(JSON_LENGTH(r.allowed_care_levels)) = 1
         AND MAX(JSON_LENGTH(r.allowed_care_levels)) = 1
         AND COUNT(DISTINCT JSON_UNQUOTE(JSON_EXTRACT(r.allowed_care_levels, '$[0]'))) = 1) x ON x.floor_id = f.id
SET f.care_level = x.level_code;
