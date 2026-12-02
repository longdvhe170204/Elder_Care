-- Dữ liệu demo (chỉ profile demo; chủ dự án yêu cầu 2026-12-01): đổi chỗ Tầng 1 và Tầng 3 của Khu A. Tầng chăm sóc
-- cơ bản (9003) thành Tầng 1, tầng chăm sóc đặc biệt (9001) thành Tầng 3 (V900_29 đặt ngược lại).
-- Chỉ đổi tên, mã: id tầng, phòng, giường, người đang ở, ca, Trưởng tầng, nhân viên giữ nguyên nên đi theo mức chăm sóc
-- (demo.truongtang và nhân viên V900_32 ở tầng đặc biệt, nay tên Tầng 3; demo.truongtang3 ở tầng cơ bản, nay Tầng 1).
--   Tầng: mã T1 ↔ T3, tên Tầng 1 ↔ Tầng 3.
--   Phòng: tầng cơ bản P301 → P311 thành P101 → P111; tầng đặc biệt P101 → P104 thành P301 → P304.
--   Tên tài sản giường theo phòng mới; thiết bị, tủ lưu giữ, khu nghỉ bán trú của hai tầng ghi số tầng mới.
-- Bản chụp vị trí đã ghi (lịch sử, kết quả lệnh) giữ nguyên. Cú pháp dùng được ở MySQL 8.0 và 8.4.

-- 003: tầng (đổi mã qua mã tạm vì uq_floor_area_code)
UPDATE floor SET code = CONCAT('TMP', id) WHERE id IN (9001, 9003);
UPDATE floor SET code = 'T3', name = 'Tầng 3' WHERE id = 9001;
UPDATE floor SET code = 'T1', name = 'Tầng 1' WHERE id = 9003;

-- 003: phòng (đổi mã qua mã tạm vì uq_room_code): số đầu mã theo tầng mới
CREATE TEMPORARY TABLE demo_room_code (id BIGINT PRIMARY KEY, code VARCHAR(20) NOT NULL);
INSERT INTO demo_room_code (id, code)
SELECT id, CONCAT('P', IF(floor_id = 9003, '1', '3'), SUBSTRING(code, 3))
FROM room
WHERE floor_id IN (9001, 9003) AND code REGEXP '^P[13][0-9]{2}$';
UPDATE room r JOIN demo_room_code d ON d.id = r.id SET r.code = CONCAT('TMP', r.id);
UPDATE room r JOIN demo_room_code d ON d.id = r.id
SET r.code = d.code, r.name = CONCAT('Phòng ', SUBSTRING(d.code, 2));

-- 019: tên tài sản giường theo phòng mới (như V900_29)
UPDATE asset a JOIN bed b ON b.id = a.bed_id JOIN demo_room_code d ON d.id = b.room_id JOIN room r ON r.id = b.room_id
SET a.name = CONCAT('Giường ', b.code, ', ', r.name)
WHERE a.status <> 'DISPOSED';

-- 019: thiết bị đặt ở tầng ghi số tầng mới
UPDATE asset
SET name = CONCAT(LEFT(name, CHAR_LENGTH(name) - 1), IF(location_id = 9001, '3', '1'))
WHERE location_type = 'FLOOR' AND location_id IN (9001, 9003) AND name REGEXP 'tầng [13]$';

-- 013: tủ lưu giữ của hai tầng (đổi tên qua tên tạm vì uq_catalog_item_active_name)
CREATE TEMPORARY TABLE demo_storage (id BIGINT PRIMARY KEY, name VARCHAR(255) NOT NULL, description VARCHAR(255));
INSERT INTO demo_storage (id, name, description)
SELECT id,
       REGEXP_REPLACE(name, 'tầng [13]$', IF(JSON_EXTRACT(attributes, '$.floorAreaId') = 9001, 'tầng 3', 'tầng 1')),
       REGEXP_REPLACE(attributes ->> '$.description', 'tầng [13]$',
                      IF(JSON_EXTRACT(attributes, '$.floorAreaId') = 9001, 'tầng 3', 'tầng 1'))
FROM catalog_item
WHERE catalog_type = 'M12.STORAGE_LOCATION' AND JSON_EXTRACT(attributes, '$.floorAreaId') IN (9001, 9003)
  AND name REGEXP 'tầng [13]$';
UPDATE catalog_item c JOIN demo_storage s ON s.id = c.id SET c.name = CONCAT('TMP', c.id);
UPDATE catalog_item c JOIN demo_storage s ON s.id = c.id
SET c.name = s.name,
    c.attributes = IF(s.description IS NULL, c.attributes, JSON_SET(c.attributes, '$.description', s.description));

-- 003: khu nghỉ bán trú đặt ở tầng 9001 (nay Tầng 3)
UPDATE catalog_item
SET name = REGEXP_REPLACE(name, 'tầng 1$', 'tầng 3'),
    attributes = JSON_SET(attributes, '$.code', REPLACE(attributes ->> '$.code', 'T1', 'T3'))
WHERE catalog_type = 'M03.DAY_CARE_REST_AREA' AND JSON_EXTRACT(attributes, '$.floorId') = 9001
  AND name REGEXP 'tầng 1$';

DROP TEMPORARY TABLE demo_storage;
DROP TEMPORARY TABLE demo_room_code;
