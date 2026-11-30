-- Dữ liệu demo (chỉ profile demo; chủ dự án yêu cầu 2026-11-30, Q-480): cơ cấu phòng theo mức chăm sóc của tầng.
-- Một khu (Khu A, Nhà A), ba tầng:
--   Tầng 1 (9001) Chăm sóc đặc biệt: phòng 4 → 6 giường;
--   Tầng 2 (9002) Chăm sóc thường xuyên: phòng 2 → 4 giường;
--   Tầng 3 (9003) Chăm sóc cơ bản: phòng 1 → 2 giường.
-- Cách làm: giữ id phòng 9001 → 9017 (đổi tầng, loại phòng, mã, giới tính), thêm phòng 9018, 9019; giữ mọi giường, dời giường
-- (kèm người đang nằm, không đổi phân bổ) sang phòng đúng mức chăm sóc và giới tính của người đó, thêm giường 9131 → 9140.
-- Tài sản giường chuyển vị trí như BedAssets.relocateBedAsset (đóng khoảng LOCATION, mở khoảng RELOCATE).
-- Khu B (9002) và hai tầng 9004, 9005 không còn phòng: Ngừng hiệu lực (lịch sử chỉ thêm nên giữ dòng), ca chưa đóng của
-- hai tầng chuyển Hủy, phân công Trưởng tầng của hai tầng kết thúc, tủ đồ gửi, thiết bị chuyển sang Khu A.
-- Phí lưu trú theo loại phòng (đoạn giá chủ dự án gửi): phòng đơn 24 triệu/tháng, phòng đôi và phòng chung 13 triệu/tháng;
-- giá ngày = giá tháng / 30 làm tròn nghìn. Giá mới áp từ hôm nay (đóng phiên bản cũ hôm qua, DBR-08); hợp đồng đã lập giữ
-- giá đã ghi. Hợp đồng 9103, 9105, 9108, 9109 ghi loại phòng khác phòng đang ở (không có phòng đơn ở tầng đặc biệt, không có
-- phòng bốn giường ở tầng cơ bản): để thử Điều chỉnh hợp đồng loại Loại phòng. Cú pháp dùng được ở MySQL 8.0 và 8.4.

SET @demo_at = UTC_TIMESTAMP(6);
SET @today = DATE(@demo_at + INTERVAL 7 HOUR);
SET @manager = (SELECT id FROM account WHERE username = 'demo.quanly');
SET @manager_staff = 9001;
SET @asset_at = @demo_at + INTERVAL 7 HOUR;

-- 003: tầng gắn mức (Q-480)
UPDATE area SET name = 'Khu A' WHERE id = 9001;
UPDATE floor SET name = 'Tầng 1', building_name = 'Nhà A', care_level = 'SPECIAL' WHERE id = 9001;
UPDATE floor SET name = 'Tầng 2', building_name = 'Nhà A', care_level = 'FREQUENT' WHERE id = 9002;
UPDATE floor SET name = 'Tầng 3', building_name = 'Nhà A', care_level = 'BASIC' WHERE id = 9003;

-- 003: loại phòng; mức mặc định theo tầng dùng loại phòng đó
UPDATE room_type SET allowed_care_levels = JSON_ARRAY('BASIC', 'FREQUENT') WHERE id = 9001;
UPDATE room_type SET allowed_care_levels = JSON_ARRAY('FREQUENT', 'SPECIAL') WHERE id = 9002;
UPDATE room_type SET allowed_care_levels = JSON_ARRAY('BASIC') WHERE id = 9003;
UPDATE room_type SET allowed_care_levels = JSON_ARRAY('FREQUENT') WHERE id = 9004;
INSERT INTO room_type (id, name, standard_beds, serves_long_term, serves_short_term, allowed_care_levels) VALUES
    (9005, 'Phòng năm giường', 5, TRUE, TRUE, JSON_ARRAY('SPECIAL')),
    (9006, 'Phòng sáu giường', 6, TRUE, TRUE, JSON_ARRAY('SPECIAL'));

-- 003: phòng (đổi mã qua mã tạm vì uq_room_code)
CREATE TEMPORARY TABLE demo_room (
    id BIGINT PRIMARY KEY, floor_id BIGINT NOT NULL, room_type_id BIGINT NOT NULL, code VARCHAR(20) NOT NULL,
    gender_policy VARCHAR(20) NOT NULL);
INSERT INTO demo_room VALUES
    (9001, 9001, 9002, 'P101', 'FEMALE'),
    (9002, 9001, 9002, 'P102', 'MALE'),
    (9003, 9001, 9005, 'P103', 'FEMALE'),
    (9004, 9001, 9006, 'P104', 'MALE'),
    (9005, 9002, 9001, 'P201', 'MALE'),
    (9006, 9002, 9004, 'P202', 'FEMALE'),
    (9007, 9002, 9002, 'P203', 'FEMALE'),
    (9008, 9002, 9002, 'P204', 'MALE'),
    (9009, 9003, 9003, 'P301', 'UNRESTRICTED'),
    (9010, 9003, 9003, 'P302', 'UNRESTRICTED'),
    (9011, 9003, 9001, 'P303', 'FEMALE'),
    (9012, 9003, 9001, 'P304', 'FEMALE'),
    (9013, 9003, 9001, 'P305', 'FEMALE'),
    (9014, 9003, 9001, 'P306', 'FEMALE'),
    (9015, 9003, 9001, 'P307', 'FEMALE'),
    (9016, 9003, 9001, 'P308', 'MALE'),
    (9017, 9003, 9001, 'P309', 'MALE'),
    (9018, 9003, 9001, 'P310', 'MALE'),
    (9019, 9003, 9001, 'P311', 'MALE');

UPDATE room SET code = CONCAT('TMP', id) WHERE id BETWEEN 9001 AND 9017;
UPDATE room r JOIN demo_room d ON d.id = r.id
SET r.floor_id = d.floor_id, r.room_type_id = d.room_type_id, r.code = d.code,
    r.name = CONCAT('Phòng ', SUBSTRING(d.code, 2)), r.gender_policy = d.gender_policy, r.status = 'ACTIVE';
INSERT INTO room (id, floor_id, room_type_id, code, name, gender_policy)
SELECT d.id, d.floor_id, d.room_type_id, d.code, CONCAT('Phòng ', SUBSTRING(d.code, 2)), d.gender_policy
FROM demo_room d WHERE d.id NOT IN (SELECT id FROM room);
-- Mức được phép của phòng theo mức của tầng (Q-480)
UPDATE room r JOIN floor f ON f.id = r.floor_id
SET r.allowed_care_levels = JSON_ARRAY(f.care_level)
WHERE r.id BETWEEN 9001 AND 9019;

-- 003: giường. Giường có người giữ người theo mức, giới tính; giường Trống điền các chỗ còn lại theo thứ tự.
CREATE TEMPORARY TABLE demo_slot (
    seq INT PRIMARY KEY, room_id BIGINT NOT NULL, code VARCHAR(10) NOT NULL, bed_id BIGINT NULL);
INSERT INTO demo_slot (seq, room_id, code, bed_id) VALUES
    -- Tầng 1, đặc biệt
    (1, 9001, 'G1', 9129), (2, 9001, 'G2', NULL), (3, 9001, 'G3', NULL), (4, 9001, 'G4', NULL),
    (5, 9002, 'G1', 9101), (6, 9002, 'G2', NULL), (7, 9002, 'G3', NULL), (8, 9002, 'G4', NULL),
    (9, 9003, 'G1', NULL), (10, 9003, 'G2', NULL), (11, 9003, 'G3', NULL), (12, 9003, 'G4', NULL),
    (13, 9003, 'G5', NULL),
    (14, 9004, 'G1', NULL), (15, 9004, 'G2', NULL), (16, 9004, 'G3', NULL), (17, 9004, 'G4', NULL),
    (18, 9004, 'G5', NULL), (19, 9004, 'G6', NULL),
    -- Tầng 2, thường xuyên
    (20, 9005, 'G1', NULL), (21, 9005, 'G2', NULL),
    (22, 9006, 'G1', NULL), (23, 9006, 'G2', NULL), (24, 9006, 'G3', NULL),
    (25, 9007, 'G1', 9009), (26, 9007, 'G2', NULL), (27, 9007, 'G3', NULL), (28, 9007, 'G4', NULL),
    (29, 9008, 'G1', 9003), (30, 9008, 'G2', 9125), (31, 9008, 'G3', NULL), (32, 9008, 'G4', NULL),
    -- Tầng 3, cơ bản
    (33, 9009, 'G1', NULL), (34, 9010, 'G1', NULL),
    (35, 9011, 'G1', 9001), (36, 9011, 'G2', 9002), (37, 9012, 'G1', 9008), (38, 9012, 'G2', 9010),
    (39, 9013, 'G1', 9011), (40, 9013, 'G2', 9012), (41, 9014, 'G1', 9102), (42, 9014, 'G2', 9103),
    (43, 9015, 'G1', 9111), (44, 9015, 'G2', NULL),
    (45, 9016, 'G1', 9004), (46, 9016, 'G2', 9005), (47, 9017, 'G1', 9006), (48, 9017, 'G2', 9007),
    (49, 9018, 'G1', 9104), (50, 9018, 'G2', 9105), (51, 9019, 'G1', 9106), (52, 9019, 'G2', NULL);

-- Giường cũ chưa có chỗ (giường Trống) rồi giường mới từ 9131, theo thứ tự id. Đánh số bằng ROW_NUMBER, không dùng
-- AUTO_INCREMENT (INSERT … SELECT có thể nhảy số giữa hai lệnh).
CREATE TEMPORARY TABLE demo_old_bed (bed_id BIGINT PRIMARY KEY);
INSERT INTO demo_old_bed (bed_id)
SELECT b.id FROM bed b
WHERE b.id BETWEEN 9001 AND 9130 AND b.id NOT IN (9129, 9101, 9009, 9003, 9125, 9001, 9002, 9008, 9010, 9011, 9012,
                                                   9102, 9103, 9111, 9004, 9005, 9006, 9007, 9104, 9105, 9106);
SET @old_free = (SELECT COUNT(*) FROM demo_old_bed);
CREATE TEMPORARY TABLE demo_free_slot (n INT PRIMARY KEY, seq INT NOT NULL);
INSERT INTO demo_free_slot (n, seq)
SELECT ROW_NUMBER() OVER (ORDER BY seq), seq FROM demo_slot WHERE bed_id IS NULL;
CREATE TEMPORARY TABLE demo_free_bed (n INT PRIMARY KEY, bed_id BIGINT NOT NULL);
INSERT INTO demo_free_bed (n, bed_id)
SELECT ROW_NUMBER() OVER (ORDER BY bed_id), bed_id FROM demo_old_bed;
INSERT INTO demo_free_bed (n, bed_id)
SELECT f.n, 9130 + f.n - @old_free FROM demo_free_slot f WHERE f.n > @old_free;
UPDATE demo_slot s JOIN demo_free_slot f ON f.seq = s.seq JOIN demo_free_bed b ON b.n = f.n SET s.bed_id = b.bed_id;

-- Giường cũ: mã tạm (uq_bed_room_code) rồi dời sang phòng mới
UPDATE bed SET code = CONCAT('T', id) WHERE id BETWEEN 9001 AND 9130;
UPDATE bed b JOIN demo_slot s ON s.bed_id = b.id SET b.room_id = s.room_id, b.code = s.code;
INSERT INTO bed (id, room_id, code, state)
SELECT s.bed_id, s.room_id, s.code, 'EMPTY' FROM demo_slot s WHERE s.bed_id > 9130;
INSERT INTO bed_state_history (bed_id, from_state, to_state, event, occurred_at, actor_id, basis_type, basis_id,
                               floor_area_id)
SELECT b.id, NULL, 'EMPTY', 'CREATE_BED', @demo_at, @manager, 'BED', b.id, r.floor_id
FROM bed b JOIN room r ON r.id = b.room_id
WHERE b.id > 9130;

-- 019: tài sản của giường cũ chuyển vị trí (như BedAssets.relocateBedAsset), giường mới ghi tăng (như V900_16)
CREATE TEMPORARY TABLE demo_moved_asset AS
SELECT a.id, b.id AS bed_id, r.id AS room_id, r.floor_id, CONCAT('Giường ', b.code, ', ', r.name) AS name
FROM asset a JOIN bed b ON b.id = a.bed_id JOIN room r ON r.id = b.room_id
WHERE a.location_type = 'ROOM' AND NOT (a.location_id <=> r.id) AND a.status <> 'DISPOSED';

UPDATE status_history h JOIN demo_moved_asset m ON h.entity_id = m.id
SET h.ends_at = GREATEST(@demo_at, h.starts_at)
WHERE h.entity_type = 'M03.ASSET' AND h.attribute = 'LOCATION' AND h.kind = 'PERIOD' AND h.ends_at IS NULL;
INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, value_before, value, value_id, starts_at,
                            command, actor_id, by_system, basis_type, basis_id, details, floor_area_id)
SELECT 'M03.ASSET', m.id, 'LOCATION', 'M03', 'PERIOD', 'ROOM', 'ROOM', m.room_id, @demo_at, 'RELOCATE',
       @manager_staff, FALSE, 'M03.BED', m.bed_id, JSON_OBJECT('type', 'ROOM', 'id', m.room_id, 'reason', NULL),
       m.floor_id
FROM demo_moved_asset m;
UPDATE asset a JOIN demo_moved_asset m ON m.id = a.id
SET a.location_id = m.room_id, a.floor_area_id = m.floor_id, a.name = m.name;
-- Giường không đổi phòng vẫn đổi mã: cập nhật tên tài sản
UPDATE asset a JOIN bed b ON b.id = a.bed_id JOIN room r ON r.id = b.room_id
SET a.name = CONCAT('Giường ', b.code, ', ', r.name)
WHERE b.id BETWEEN 9001 AND 9130 AND a.status <> 'DISPOSED';

CREATE TEMPORARY TABLE demo_department (name VARCHAR(60) PRIMARY KEY, logical_id BIGINT);
INSERT INTO demo_department (name, logical_id)
SELECT d.name, COALESCE(CAST(d.attributes ->> '$.legacy.id' AS UNSIGNED), d.id)
FROM catalog_item d
WHERE d.catalog_type = 'M09.DEPARTMENT' AND d.status = 'ACTIVE';
SET @care = (SELECT logical_id FROM demo_department WHERE name = 'Chăm sóc');
SET @bed_type = (SELECT id FROM catalog_item WHERE catalog_type = 'M03.ASSET_TYPE' AND code = 'BED');

INSERT INTO asset (code, type_id, name, department_id, source, bed_id, status, location_type, location_id,
                   floor_area_id, created_by_staff_id, created_at)
SELECT CONCAT('BED-', b.id), @bed_type, CONCAT('Giường ', b.code, ', ', r.name), @care, 'BED', b.id, 'READY', 'ROOM',
       r.id, r.floor_id, @manager_staff, @asset_at
FROM bed b JOIN room r ON r.id = b.room_id
WHERE b.id > 9130 AND NOT EXISTS (SELECT 1 FROM asset a WHERE a.bed_id = b.id);
INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, value, value_id, starts_at, command,
                            actor_id, by_system, basis_type, basis_id, details, floor_area_id)
SELECT 'M03.ASSET', a.id, 'LOCATION', 'M03', 'PERIOD', a.location_type, a.location_id, @demo_at, 'CREATE',
       @manager_staff, FALSE, 'M03.BED', a.bed_id,
       JSON_OBJECT('type', a.location_type, 'id', a.location_id, 'reason', NULL), a.floor_area_id
FROM asset a
WHERE a.bed_id > 9130 AND a.created_at = @asset_at;

-- 019: thiết bị đặt ở tầng Khu B chuyển sang Tầng 1 (tầng đặc biệt)
CREATE TEMPORARY TABLE demo_moved_device AS
SELECT a.id, a.location_id AS old_floor FROM asset a
WHERE a.location_type = 'FLOOR' AND a.location_id IN (9004, 9005) AND a.status <> 'DISPOSED';
UPDATE status_history h JOIN demo_moved_device m ON h.entity_id = m.id
SET h.ends_at = GREATEST(@demo_at, h.starts_at)
WHERE h.entity_type = 'M03.ASSET' AND h.attribute = 'LOCATION' AND h.kind = 'PERIOD' AND h.ends_at IS NULL;
INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, value_before, value, value_id, starts_at,
                            command, actor_id, by_system, details, floor_area_id)
SELECT 'M03.ASSET', m.id, 'LOCATION', 'M03', 'PERIOD', 'FLOOR', 'FLOOR', 9001, @demo_at, 'RELOCATE', @manager_staff,
       FALSE, JSON_OBJECT('type', 'FLOOR', 'id', 9001, 'reason', NULL), 9001
FROM demo_moved_device m;
UPDATE asset a JOIN demo_moved_device m ON m.id = a.id
SET a.location_id = 9001, a.floor_area_id = 9001, a.name = REPLACE(a.name, 'Nhà B', 'tầng 1');

-- 013: tủ đồ gửi của Khu B ngừng; đồ đang gửi chuyển sang tủ Tầng 3
SET @storage3 = (SELECT id FROM catalog_item
                 WHERE catalog_type = 'M12.STORAGE_LOCATION' AND status = 'ACTIVE'
                   AND JSON_EXTRACT(attributes, '$.floorAreaId') = 9003
                 ORDER BY id LIMIT 1);
CREATE TEMPORARY TABLE demo_old_storage AS
SELECT id FROM catalog_item
WHERE catalog_type = 'M12.STORAGE_LOCATION' AND JSON_EXTRACT(attributes, '$.floorAreaId') IN (9004, 9005);
UPDATE belonging SET storage_location_id = @storage3
WHERE storage_location_id IN (SELECT id FROM demo_old_storage) AND @storage3 IS NOT NULL;
UPDATE catalog_item SET status = 'INACTIVE' WHERE id IN (SELECT id FROM demo_old_storage);

-- 008: ca chưa đóng của hai tầng Khu B chuyển Hủy; Trưởng tầng của hai tầng kết thúc phân công
UPDATE work_shift SET status = 'CANCELLED', cancellation_reason = 'Dữ liệu demo Q-480: Khu B ngừng hoạt động'
WHERE scope_type = 'FLOOR' AND scope_id IN (9004, 9005) AND status NOT IN ('CLOSED', 'CANCELLED');
UPDATE staff_assignment
SET status = 'ENDED', ends_at = GREATEST(@demo_at, starts_at),
    end_reason = 'Dữ liệu demo Q-480: Khu B ngừng hoạt động'
WHERE kind = 'FLOOR_MANAGER' AND status = 'ACTIVE' AND floor_area_id IN (9004, 9005);

-- 003: Khu B, tầng 9004, 9005 không còn phòng: Ngừng hiệu lực
UPDATE floor SET status = 'INACTIVE' WHERE id IN (9004, 9005);
UPDATE area SET status = 'INACTIVE' WHERE id = 9002;

-- 004, 010: phí lưu trú theo loại phòng. Loại phòng mới có dịch vụ tháng, ngày; giá áp từ 2025-01-01 như loại cũ.
INSERT INTO catalog_item (catalog_type, module, name, sort_order, status, attributes)
SELECT 'M02.SERVICE', 'M02', CONCAT('Phí lưu trú ', LOWER(t.name), IF(p.period = 'DAY', ' theo ngày', '')), 0, 'ACTIVE',
       JSON_OBJECT('type', 'RESIDENCY_FEE', 'unit', IF(p.period = 'DAY', 'ngày', 'tháng'), 'billingPeriod', p.period,
                   'careLevelCode', NULL, 'roomTypeId', t.id, 'medicationId', NULL)
FROM room_type t JOIN (SELECT 'MONTH' AS period UNION ALL SELECT 'DAY') p
WHERE t.id IN (9005, 9006);
INSERT INTO price_version (service_id, unit_price, effective_from, effective_to)
SELECT s.id, IF(s.attributes ->> '$.billingPeriod' = 'DAY', 435000, 13000000), '2025-01-01', NULL
FROM catalog_item s
WHERE s.catalog_type = 'M02.SERVICE' AND s.attributes ->> '$.type' = 'RESIDENCY_FEE'
  AND CAST(s.attributes ->> '$.roomTypeId' AS UNSIGNED) IN (9005, 9006);

-- Loại phòng cũ: đóng phiên bản đang áp hôm qua, phiên bản mới từ hôm nay
CREATE TEMPORARY TABLE demo_price (service_id BIGINT PRIMARY KEY, unit_price DECIMAL(15, 0) NOT NULL);
INSERT INTO demo_price (service_id, unit_price)
SELECT s.id,
       CASE WHEN CAST(s.attributes ->> '$.roomTypeId' AS UNSIGNED) = 9003
                THEN IF(s.attributes ->> '$.billingPeriod' = 'DAY', 800000, 24000000)
            ELSE IF(s.attributes ->> '$.billingPeriod' = 'DAY', 435000, 13000000) END
FROM catalog_item s
WHERE s.catalog_type = 'M02.SERVICE' AND s.status = 'ACTIVE' AND s.attributes ->> '$.type' = 'RESIDENCY_FEE'
  AND CAST(s.attributes ->> '$.roomTypeId' AS UNSIGNED) IN (9001, 9002, 9003, 9004);
UPDATE price_version v JOIN demo_price p ON p.service_id = v.service_id
SET v.effective_to = @today - INTERVAL 1 DAY
WHERE v.effective_to IS NULL AND v.effective_from < @today;
INSERT INTO price_version (service_id, unit_price, effective_from, effective_to)
SELECT p.service_id, p.unit_price, @today, NULL FROM demo_price p;

DROP TEMPORARY TABLE demo_price;
DROP TEMPORARY TABLE demo_old_storage;
DROP TEMPORARY TABLE demo_moved_device;
DROP TEMPORARY TABLE demo_department;
DROP TEMPORARY TABLE demo_moved_asset;
DROP TEMPORARY TABLE demo_free_slot;
DROP TEMPORARY TABLE demo_free_bed;
DROP TEMPORARY TABLE demo_old_bed;
DROP TEMPORARY TABLE demo_slot;
DROP TEMPORARY TABLE demo_room;
