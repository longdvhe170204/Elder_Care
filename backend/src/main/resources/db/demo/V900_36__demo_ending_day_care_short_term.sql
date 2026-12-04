-- Dữ liệu demo (chỉ profile demo; E làm 2026-12-01 để demo trọn luồng Kết thúc lưu trú mọi hình thức lưu trú): thêm bốn
-- người cao tuổi Đang lưu trú cho các hình thức V900_19 → V900_21 chưa có, và giấy tờ cho người thân demo.
--   9031 Mai Thị Xuân    bán trú giá tháng (Bán trú theo tháng 9339), thứ hai → thứ sáu 07:30–16:30
--   9032 Đinh Văn Yên    bán trú giá buổi (Bán trú theo buổi 9321), thứ hai, tư, sáu 07:30–16:30
--   9033 Phan Thị Ánh    nội trú ngắn ngày giá ngày, phòng đôi B101 (180.000 đ/ngày), từ 10 ngày trước, hết hạn sau 10 ngày
--   9034 Kiều Văn Bảo    nội trú ngắn ngày giá tháng, phòng 303 (gói 1 tháng 2.500.000 đ) từ 15 ngày trước, còn trong gói
-- Bán trú vào từ ngày 1 tháng trước; điểm danh các ngày có lịch tới hôm qua là Đã về (có mặt), riêng buổi có lịch thứ 5 Vắng
-- có báo, buổi thứ 8 Vắng không báo, để bảng kỳ cuối có đủ ba hệ số (100%, 0%, 50%). Mỗi người có sổ số dư đã nộp trước,
-- người đại diện có tài khoản app (mật khẩu "Demo2026!"). Người thân demo chưa có giấy tờ được ghi CCCD để ghi đón khi cho
-- tạm vắng (giấy tờ xuất trình phải khớp hồ sơ). Ngày tính theo ngày nạp (giờ Việt Nam). Cách ghi như V900_19, V900_20.
-- Cú pháp dùng được ở MySQL 8.0 và 8.4.

SET @demo_at = UTC_TIMESTAMP(6);
SET @today = DATE(@demo_at + INTERVAL 7 HOUR);
SET @office = (SELECT id FROM account WHERE username = 'demo.hanhchinh');
SET @manager = (SELECT id FROM account WHERE username = 'demo.quanly');
SET @accountant = (SELECT id FROM account WHERE username = 'demo.ketoan');
SET @day_care_start = DATE_FORMAT(@today - INTERVAL 1 MONTH, '%Y-%m-01');

CREATE TEMPORARY TABLE demo_stay
(
    resident_id    BIGINT PRIMARY KEY,
    profile_code   VARCHAR(32),
    full_name      VARCHAR(100),
    date_of_birth  DATE,
    gender         VARCHAR(10),
    address        VARCHAR(200),
    residence_type VARCHAR(40),
    billing_period VARCHAR(10),
    start_date     DATE,
    end_date       DATE,
    bed_id         BIGINT,
    room_type_id   BIGINT,
    services       JSON,
    arrivals       JSON,
    recorded       JSON,
    payment_code   VARCHAR(16),
    member_id      BIGINT,
    member_name    VARCHAR(100),
    member_phone   VARCHAR(20),
    username       VARCHAR(64),
    prepaid        DECIMAL(15, 0)
);

INSERT INTO demo_stay VALUES
    (9031, 'NCT-2026-009031', 'Mai Thị Xuân', '1944-02-14', 'FEMALE', 'Quận Ba Đình, Hà Nội', 'DAY_CARE', 'MONTH',
     @day_care_start, @today + INTERVAL 60 DAY, NULL, NULL,
     JSON_ARRAY(JSON_OBJECT('serviceId', 9339, 'inPackage', FALSE, 'quantity', 1, 'customUnitPrice', NULL, 'recordedUnitPrice', 4500000)),
     JSON_ARRAY(JSON_OBJECT('dayOfWeek', 1, 'date', NULL, 'arrivalTime', '07:30', 'departureTime', '16:30'),
                JSON_OBJECT('dayOfWeek', 2, 'date', NULL, 'arrivalTime', '07:30', 'departureTime', '16:30'),
                JSON_OBJECT('dayOfWeek', 3, 'date', NULL, 'arrivalTime', '07:30', 'departureTime', '16:30'),
                JSON_OBJECT('dayOfWeek', 4, 'date', NULL, 'arrivalTime', '07:30', 'departureTime', '16:30'),
                JSON_OBJECT('dayOfWeek', 5, 'date', NULL, 'arrivalTime', '07:30', 'departureTime', '16:30')),
     JSON_OBJECT('9339', 4500000), 'NCTDEM931R', 9031, 'Mai Văn Xuyên', '0911000031', 'demo.nguoithan.xuyen', 6000000),
    (9032, 'NCT-2026-009032', 'Đinh Văn Yên', '1939-09-02', 'MALE', 'Quận Cầu Giấy, Hà Nội', 'DAY_CARE', 'SESSION',
     @day_care_start, @today + INTERVAL 60 DAY, NULL, NULL,
     JSON_ARRAY(JSON_OBJECT('serviceId', 9321, 'inPackage', FALSE, 'quantity', 1, 'customUnitPrice', NULL, 'recordedUnitPrice', 250000)),
     JSON_ARRAY(JSON_OBJECT('dayOfWeek', 1, 'date', NULL, 'arrivalTime', '07:30', 'departureTime', '16:30'),
                JSON_OBJECT('dayOfWeek', 3, 'date', NULL, 'arrivalTime', '07:30', 'departureTime', '16:30'),
                JSON_OBJECT('dayOfWeek', 5, 'date', NULL, 'arrivalTime', '07:30', 'departureTime', '16:30')),
     JSON_OBJECT('9321', 250000), 'NCTDEM932S', 9032, 'Đinh Thị Yến', '0911000032', 'demo.nguoithan.yen', 4000000),
    (9033, 'NCT-2026-009033', 'Phan Thị Ánh', '1942-11-30', 'FEMALE', 'Quận Đống Đa, Hà Nội', 'SHORT_TERM_RESIDENTIAL',
     'DAY', @today - INTERVAL 10 DAY, @today + INTERVAL 10 DAY, 9112, 9001, JSON_ARRAY(), JSON_ARRAY(), NULL,
     'NCTDEM933T', 9033, 'Phan Văn Ân', '0911000033', 'demo.nguoithan.an', 5000000),
    (9034, 'NCT-2026-009034', 'Kiều Văn Bảo', '1940-07-19', 'MALE', 'Quận Long Biên, Hà Nội', 'SHORT_TERM_RESIDENTIAL',
     'MONTH', @today - INTERVAL 15 DAY, @today - INTERVAL 15 DAY + INTERVAL 1 MONTH - INTERVAL 1 DAY, 9106, 9002,
     JSON_ARRAY(), JSON_ARRAY(), NULL, 'NCTDEM934V', 9034, 'Kiều Thị Bích', '0911000034', 'demo.nguoithan.bich', 4000000);

-- 001: hồ sơ, Đang lưu trú, mức Chăm sóc cơ bản (dòng lịch sử như lệnh Tạo hồ sơ, Hoàn tất tiếp nhận)
INSERT INTO resident (id, profile_code, full_name, date_of_birth, gender, permanent_address, status, status_since,
                      current_care_level, created_at, created_by)
SELECT resident_id, profile_code, full_name, date_of_birth, gender, address, 'IN_RESIDENCE',
       TIMESTAMP(start_date) + INTERVAL 2 HOUR, 'BASIC', TIMESTAMP(start_date) + INTERVAL 1 HOUR, @office
FROM demo_stay;

INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, value, starts_at, command, actor_id,
                            by_system, details)
SELECT 'M01.RESIDENT', resident_id, 'STATUS', 'M01', 'POINT', 'ADMISSION_IN_PROGRESS',
       TIMESTAMP(start_date) + INTERVAL 1 HOUR, 'CREATE_PROFILE', @office, FALSE, JSON_OBJECT('conditionWaiver', NULL)
FROM demo_stay;

INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, value_before, value, starts_at, command,
                            actor_id, by_system)
SELECT 'M01.RESIDENT', resident_id, 'STATUS', 'M01', 'POINT', 'ADMISSION_IN_PROGRESS', 'IN_RESIDENCE',
       TIMESTAMP(start_date) + INTERVAL 2 HOUR, 'COMPLETE_ADMISSION', @office, FALSE
FROM demo_stay;

INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, value, starts_at, actor_id, by_system)
SELECT 'M01.RESIDENT', resident_id, 'CARE_LEVEL', 'M01', 'POINT', 'BASIC', TIMESTAMP(start_date) + INTERVAL 2 HOUR,
       @manager, FALSE
FROM demo_stay;

-- 012: người thân là người đại diện, liên hệ chính, đủ quyền; có CCCD để ghi đón
INSERT INTO family_member (id, full_name, phone_number, id_document_type, id_document_number, address, created_by,
                           created_at)
SELECT member_id, member_name, member_phone, 'CCCD', CONCAT('001199', LPAD(member_id, 6, '0')), address, @office,
       TIMESTAMP(start_date)
FROM demo_stay;

INSERT INTO family_relationship (id, family_member_id, resident_id, relationship, representative, primary_contact,
                                 contact_order, view_health, view_costs, receive_urgent, register_visits,
                                 pickup_allowed, request_services, started_at, created_by, created_at)
SELECT member_id, member_id, resident_id, 'CHILD', TRUE, TRUE, 1, TRUE, TRUE, TRUE, TRUE, TRUE, TRUE,
       TIMESTAMP(start_date), @office, TIMESTAMP(start_date)
FROM demo_stay;

INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, value, starts_at, command, actor_id,
                            by_system)
SELECT 'M10.FAMILY_RELATIONSHIP', d.member_id, a.attribute, 'M10', 'POINT', 'true', TIMESTAMP(d.start_date), 'CREATE',
       @office, FALSE
FROM demo_stay d
         JOIN (SELECT 'REPRESENTATIVE' AS attribute
               UNION ALL SELECT 'PRIMARY_CONTACT'
               UNION ALL SELECT 'VIEW_HEALTH'
               UNION ALL SELECT 'VIEW_COSTS'
               UNION ALL SELECT 'RECEIVE_URGENT'
               UNION ALL SELECT 'REGISTER_VISITS'
               UNION ALL SELECT 'PICKUP_ALLOWED'
               UNION ALL SELECT 'REQUEST_SERVICES') a;

-- 004: hợp đồng Hiệu lực, nội dung đủ kỳ tính phí, không yêu cầu cọc (như V900_19); bán trú có lịch đến
INSERT INTO contract (id, contract_number, resident_id, residence_type, start_date, end_date, current_end_date,
                      care_level, residency_fee_billing_period, status, signed_date, signing_representative_id,
                      scan_file_id, created_by, created_at)
SELECT resident_id, CONCAT('HD-', YEAR(start_date), '-00', resident_id), resident_id, residence_type, start_date,
       end_date, end_date, 'BASIC', billing_period, 'ACTIVE', start_date, member_id, 9001, @office,
       TIMESTAMP(start_date) + INTERVAL 2 HOUR
FROM demo_stay;

-- Bán trú: đơn giá ghi lúc ký (như V900_17), dịch vụ bán trú không nằm trong gói nên được tính tiền từng buổi
INSERT INTO contract_version (kind, contract_id, services, arrival_schedule, recorded_prices, created_at)
SELECT 'DRAFT', resident_id, services, arrivals, recorded, TIMESTAMP(start_date) + INTERVAL 2 HOUR FROM demo_stay;

INSERT INTO contract_version (kind, contract_id, sequence_no, effective_from, content, residence_type, care_level,
                              created_at, locked_at)
SELECT 'CONTENT', resident_id, 1, start_date,
       JSON_OBJECT('residenceType', residence_type, 'careLevel', 'BASIC', 'startDate', start_date, 'endDate', end_date,
                   'roomTypeId', room_type_id, 'services', services, 'arrivalSchedule', arrivals,
                   'residencyFeeBillingPeriod', billing_period, 'noDepositRequired', TRUE),
       residence_type, 'BASIC', TIMESTAMP(start_date) + INTERVAL 2 HOUR, TIMESTAMP(start_date) + INTERVAL 2 HOUR
FROM demo_stay;

-- 003: nội trú có phân bổ giường Đang hiệu lực, giường chuyển Đang sử dụng
INSERT INTO bed_allocation (id, resident_id, bed_id, status, start_at, checked_care_level, care_level_source)
SELECT resident_id, resident_id, bed_id, 'ACTIVE', TIMESTAMP(start_date) + INTERVAL 2 HOUR, 'BASIC', 'CURRENT'
FROM demo_stay
WHERE bed_id IS NOT NULL;

UPDATE bed SET state = 'OCCUPIED' WHERE id IN (SELECT bed_id FROM demo_stay WHERE bed_id IS NOT NULL);

INSERT INTO bed_state_history (bed_id, from_state, to_state, event, occurred_at, actor_id, basis_type, basis_id,
                               floor_area_id)
SELECT d.bed_id, 'EMPTY', 'OCCUPIED', 'ALLOCATION_STARTED', TIMESTAMP(d.start_date) + INTERVAL 2 HOUR, @office,
       'BED_ALLOCATION', d.resident_id, r.floor_id
FROM demo_stay d
         JOIN bed b ON b.id = d.bed_id
         JOIN room r ON r.id = b.room_id;

-- 017: sổ số dư đã nộp trước (Kế toán ghi tiền mặt ngày vào ở), không cọc
INSERT INTO resident_balance (resident_id, opened_at, opening_contract_id, payment_code, balance, deposit_balance,
                              deposit_status, deposit_status_contract_id)
SELECT resident_id, TIMESTAMP(start_date) + INTERVAL 2 HOUR, resident_id, payment_code, prepaid, 0, 'NOT_REQUIRED',
       resident_id
FROM demo_stay;

INSERT INTO balance_transaction (resident_id, ledger, type, amount, occurred_at, method, payer_name, note, status,
                                 confirmed_at, locked_at, created_at, created_by)
SELECT resident_id, 'BALANCE', 'CASH_PAYMENT', prepaid, TIMESTAMP(start_date) + INTERVAL 3 HOUR, 'CASH', member_name,
       'Nộp trước tiền lưu trú', 'CONFIRMED', TIMESTAMP(start_date) + INTERVAL 3 HOUR,
       TIMESTAMP(start_date) + INTERVAL 3 HOUR, TIMESTAMP(start_date) + INTERVAL 3 HOUR, @accountant
FROM demo_stay;

-- 005: điểm danh bán trú các ngày có lịch từ ngày vào tới hôm qua (Tầng 1); buổi thứ 5 Vắng có báo, buổi thứ 8 Vắng
-- không báo, còn lại Đã về
-- Khóa, đối tượng như AttendanceStore.create để việc làm mới điểm danh tìm thấy dòng của ngày
INSERT INTO simple_record (kind, module, resident_id, entity_type, entity_id, unique_key, status, content,
                           effective_from, created_at, created_by, version)
SELECT 'M04.DAY_CARE_ATTENDANCE', 'M04', s.resident_id, 'M01.RESIDENT', s.resident_id,
       CONCAT('M04.DAY_CARE_ATTENDANCE:', s.resident_id, ':', s.day),
       CASE s.n WHEN 5 THEN 'REPORTED_ABSENT' WHEN 8 THEN 'UNREPORTED_ABSENT' ELSE 'LEFT' END,
       JSON_OBJECT('floorAreaId', 9001, 'expectedArrival', '07:30:00', 'expectedReturn', '16:30:00',
                   'currentExpectedReturn', '16:30:00', 'returnRegistrationId', NULL, 'arrivalRecordId', NULL,
                   'departureRecordId', NULL,
                   'arrivedAt', IF(s.n IN (5, 8), NULL,
                                   DATE_FORMAT(TIMESTAMP(s.day) + INTERVAL 30 MINUTE, '%Y-%m-%dT%H:%i:%sZ')),
                   'leftAt', IF(s.n IN (5, 8), NULL,
                                DATE_FORMAT(TIMESTAMP(s.day) + INTERVAL 9 HOUR + INTERVAL 30 MINUTE,
                                            '%Y-%m-%dT%H:%i:%sZ')),
                   'checkoutType', NULL, 'adHocSession', FALSE, 'timelyAbsenceId', NULL, 'lateAbsenceId', NULL),
       s.day, TIMESTAMP(s.day) + INTERVAL 30 MINUTE, @office, 0
FROM (SELECT d.resident_id, c.day,
             ROW_NUMBER() OVER (PARTITION BY d.resident_id ORDER BY c.day) AS n
      FROM demo_stay d
               JOIN (WITH RECURSIVE days (day) AS (SELECT @day_care_start
                                                  UNION ALL
                                                  SELECT day + INTERVAL 1 DAY FROM days
                                                  WHERE day + INTERVAL 1 DAY < @today)
                     SELECT day FROM days) c
                    ON JSON_CONTAINS(d.arrivals, JSON_OBJECT('dayOfWeek', WEEKDAY(c.day) + 1))
      WHERE d.residence_type = 'DAY_CARE') s;

-- 002: tài khoản người thân, vai trò Người thân (AC-10); trạng thái, vai trò ghi vào bảng chung (như V900_19)
INSERT INTO account (username, type, family_member_id, status, password_hash, must_change_password,
                     inactivity_reference_at, created_at, created_by)
SELECT username, 'FAMILY_MEMBER', member_id, 'ACTIVE',
       '$argon2id$v=19$m=16384,t=2,p=1$17mqxm8hOdIjyC60bGYBQw$ja8n7hsdD4zLhrpMS2eSF1MPLbM1/KY00izjSCQkh9c',
       FALSE, @demo_at - INTERVAL 1 DAY, @demo_at - INTERVAL 1 DAY, @office
FROM demo_stay;

DROP TEMPORARY TABLE demo_stay;

INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, value, starts_at, actor_id, by_system,
                            details, unique_key)
SELECT 'M15.ACCOUNT', id, 'STATUS', 'M15', 'POINT', 'ACTIVE', created_at, @office, FALSE,
       JSON_OBJECT('lockCause', NULL, 'auditLogId', NULL),
       CONCAT('M15.ASH:', id, ':', DATE_FORMAT(created_at, '%Y-%m-%dT%H:%i:%s.%f'))
FROM account
WHERE username IN ('demo.nguoithan.xuyen', 'demo.nguoithan.yen', 'demo.nguoithan.an', 'demo.nguoithan.bich');

INSERT INTO permission_assignment (kind, applies_to, account_id, role, effective_from, actor_id, reason)
SELECT 'ROLE_ASSIGNMENT', 'ACCOUNT', id, 'AC-10', created_at, @office, 'Dữ liệu mẫu demo người thân (kết thúc lưu trú)'
FROM account
WHERE username IN ('demo.nguoithan.xuyen', 'demo.nguoithan.yen', 'demo.nguoithan.an', 'demo.nguoithan.bich');

-- 012: người thân demo chưa có giấy tờ thì ghi CCCD (số theo mã hồ sơ người thân), để ghi đón khi cho tạm vắng
UPDATE family_member
SET id_document_type   = 'CCCD',
    id_document_number = CONCAT('001199', LPAD(id, 6, '0'))
WHERE id BETWEEN 9001 AND 9199
  AND id_document_number IS NULL;
