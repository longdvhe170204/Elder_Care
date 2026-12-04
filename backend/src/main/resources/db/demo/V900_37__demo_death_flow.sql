-- Dữ liệu demo (chỉ profile demo; E làm 2026-12-03 để demo luồng Qua đời, BF-10 trường hợp qua đời): hai người cao tuổi
-- nội trú dài hạn dành riêng cho luồng này.
--   9041 Trịnh Văn Giáp   Đang lưu trú, giường P301 G2; có đồ gửi, tiền cọc và tiền nộp trước. Bác sĩ ghi nhận qua đời tại
--                         viện (không cần giấy tờ bằng chứng)
--   9042 Lương Thị Hằng   Điều trị tại bệnh viện từ 20:00 hôm qua (Bác sĩ chuyển viện Bệnh viện Bạch Mai, giường P301 G3
--                         giữ); có đồ gửi và tiền nộp trước. Hành chính ghi nhận qua đời ngoài viện, bắt buộc kèm giấy báo tử
-- Sau ghi nhận: danh sách việc sau qua đời (trả đồ gửi, chốt chi phí kỳ cuối, quyết toán số dư và tiền cọc) ở menu Qua đời.
-- Vào ở từ ngày 1 tháng trước như V900_19; hợp đồng còn hạn 180 ngày. Người đại diện có tài khoản app (mật khẩu
-- "Demo2026!"), có CCCD. Ghi như lệnh của ứng dụng ghi (dòng lịch sử trạng thái, lịch sử giường, lượt vắng) theo mẫu V900_19.
-- Cú pháp dùng được ở MySQL 8.0 và 8.4.

SET @demo_at = UTC_TIMESTAMP(6);
SET @today = DATE(@demo_at + INTERVAL 7 HOUR);
SET @start_date = DATE_FORMAT(@today - INTERVAL 5 DAY, '%Y-%m-01');
SET @since = TIMESTAMP(@start_date) + INTERVAL 2 HOUR;
-- 20:00 hôm qua giờ Việt Nam
SET @hospital_at = TIMESTAMP(@today) - INTERVAL 11 HOUR;
SET @office = (SELECT id FROM account WHERE username = 'demo.hanhchinh');
SET @manager = (SELECT id FROM account WHERE username = 'demo.quanly');
SET @accountant = (SELECT id FROM account WHERE username = 'demo.ketoan');
SET @doctor = (SELECT id FROM account WHERE username = 'demo.bacsi');
SET @nurse_staff = (SELECT staff_id FROM account WHERE username = 'demo.dieuduong');
SET @office_staff = (SELECT staff_id FROM account WHERE username = 'demo.hanhchinh');

CREATE TEMPORARY TABLE demo_stay
(
    resident_id   BIGINT PRIMARY KEY,
    profile_code  VARCHAR(32),
    full_name     VARCHAR(100),
    date_of_birth DATE,
    gender        VARCHAR(10),
    address       VARCHAR(200),
    bed_id        BIGINT,
    room_type_id  BIGINT,
    payment_code  VARCHAR(16),
    member_id     BIGINT,
    member_name   VARCHAR(100),
    member_phone  VARCHAR(20),
    username      VARCHAR(64),
    prepaid       DECIMAL(15, 0),
    deposit       DECIMAL(15, 0)
);

INSERT INTO demo_stay VALUES
    (9041, 'NCT-2026-009041', 'Trịnh Văn Giáp', '1936-04-22', 'MALE', 'Quận Tây Hồ, Hà Nội', 9107, 9002, 'NCTDEM941K',
     9041, 'Trịnh Thị Giang', '0911000041', 'demo.nguoithan.giang', 12000000, 5000000),
    (9042, 'NCT-2026-009042', 'Lương Thị Hằng', '1939-08-15', 'FEMALE', 'Quận Hà Đông, Hà Nội', 9108, 9002, 'NCTDEM942M',
     9042, 'Lương Văn Hưng', '0911000042', 'demo.nguoithan.hung', 10000000, 0);

-- 001: hồ sơ, Đang lưu trú, mức Chăm sóc cơ bản (dòng lịch sử như lệnh Tạo hồ sơ, Hoàn tất tiếp nhận)
INSERT INTO resident (id, profile_code, full_name, date_of_birth, gender, permanent_address, status, status_since,
                      current_care_level, created_at, created_by)
SELECT resident_id, profile_code, full_name, date_of_birth, gender, address, 'IN_RESIDENCE', @since, 'BASIC',
       @since - INTERVAL 1 DAY, @office
FROM demo_stay;

INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, value, starts_at, command, actor_id,
                            by_system, details)
SELECT 'M01.RESIDENT', resident_id, 'STATUS', 'M01', 'POINT', 'ADMISSION_IN_PROGRESS', @since - INTERVAL 1 DAY,
       'CREATE_PROFILE', @office, FALSE, JSON_OBJECT('conditionWaiver', NULL)
FROM demo_stay;

INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, value_before, value, starts_at, command,
                            actor_id, by_system)
SELECT 'M01.RESIDENT', resident_id, 'STATUS', 'M01', 'POINT', 'ADMISSION_IN_PROGRESS', 'IN_RESIDENCE', @since,
       'COMPLETE_ADMISSION', @office, FALSE
FROM demo_stay;

INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, value, starts_at, actor_id, by_system)
SELECT 'M01.RESIDENT', resident_id, 'CARE_LEVEL', 'M01', 'POINT', 'BASIC', @since, @manager, FALSE
FROM demo_stay;

-- 012: người thân là người đại diện, liên hệ chính, đủ quyền; có CCCD
INSERT INTO family_member (id, full_name, phone_number, id_document_type, id_document_number, address, created_by,
                           created_at)
SELECT member_id, member_name, member_phone, 'CCCD', CONCAT('001199', LPAD(member_id, 6, '0')), address, @office,
       @since - INTERVAL 1 DAY
FROM demo_stay;

INSERT INTO family_relationship (id, family_member_id, resident_id, relationship, representative, primary_contact,
                                 contact_order, view_health, view_costs, receive_urgent, register_visits,
                                 pickup_allowed, request_services, started_at, created_by, created_at)
SELECT member_id, member_id, resident_id, 'CHILD', TRUE, TRUE, 1, TRUE, TRUE, TRUE, TRUE, TRUE, TRUE,
       @since - INTERVAL 1 DAY, @office, @since - INTERVAL 1 DAY
FROM demo_stay;

INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, value, starts_at, command, actor_id,
                            by_system)
SELECT 'M10.FAMILY_RELATIONSHIP', d.member_id, a.attribute, 'M10', 'POINT', 'true', @since - INTERVAL 1 DAY, 'CREATE',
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

-- 004: hợp đồng Hiệu lực còn 180 ngày; nội dung đủ kỳ tính phí (như V900_19); 9041 có yêu cầu cọc
INSERT INTO contract (id, contract_number, resident_id, residence_type, start_date, end_date, current_end_date,
                      care_level, residency_fee_billing_period, status, signed_date, signing_representative_id,
                      scan_file_id, created_by, created_at)
SELECT resident_id, CONCAT('HD-', YEAR(@start_date), '-00', resident_id), resident_id, 'LONG_TERM_RESIDENTIAL',
       @start_date, @today + INTERVAL 180 DAY, @today + INTERVAL 180 DAY, 'BASIC', 'MONTH', 'ACTIVE', @start_date,
       member_id, 9001, @office, @since
FROM demo_stay;

INSERT INTO contract_version (kind, contract_id, services, arrival_schedule, created_at)
SELECT 'DRAFT', resident_id, '[]', '[]', @since FROM demo_stay;

INSERT INTO contract_version (kind, contract_id, sequence_no, effective_from, content, residence_type, care_level,
                              created_at, locked_at)
SELECT 'CONTENT', resident_id, 1, @start_date,
       JSON_OBJECT('residenceType', 'LONG_TERM_RESIDENTIAL', 'careLevel', 'BASIC', 'startDate', @start_date, 'endDate',
                   @today + INTERVAL 180 DAY, 'roomTypeId', room_type_id, 'services', JSON_ARRAY(), 'arrivalSchedule',
                   JSON_ARRAY(), 'residencyFeeBillingPeriod', 'MONTH', 'noDepositRequired', TRUE),
       'LONG_TERM_RESIDENTIAL', 'BASIC', @since, @since
FROM demo_stay;

-- 003: phân bổ giường Đang hiệu lực từ ngày vào ở, giường chuyển Đang sử dụng
INSERT INTO bed_allocation (id, resident_id, bed_id, status, start_at, checked_care_level, care_level_source)
SELECT resident_id, resident_id, bed_id, 'ACTIVE', @since, 'BASIC', 'CURRENT' FROM demo_stay;

UPDATE bed SET state = 'OCCUPIED' WHERE id IN (SELECT bed_id FROM demo_stay);

INSERT INTO bed_state_history (bed_id, from_state, to_state, event, occurred_at, actor_id, basis_type, basis_id,
                               floor_area_id)
SELECT d.bed_id, 'EMPTY', 'OCCUPIED', 'ALLOCATION_STARTED', @since, @office, 'BED_ALLOCATION', d.resident_id,
       r.floor_id
FROM demo_stay d
         JOIN bed b ON b.id = d.bed_id
         JOIN room r ON r.id = b.room_id;

-- 017: sổ số dư; nộp trước và tiền cọc do Kế toán ghi ngày vào ở (như V900_19), để demo hoàn số dư, hoàn cọc khi quyết toán
INSERT INTO resident_balance (resident_id, opened_at, opening_contract_id, payment_code, balance, deposit_balance,
                              deposit_status, deposit_status_contract_id)
SELECT resident_id, @since, resident_id, payment_code, prepaid, deposit, 'NOT_REQUIRED', resident_id FROM demo_stay;

INSERT INTO balance_transaction (resident_id, ledger, type, amount, occurred_at, method, payer_name, note, status,
                                 confirmed_at, locked_at, created_at, created_by)
SELECT resident_id, 'BALANCE', 'CASH_PAYMENT', prepaid, @since + INTERVAL 1 HOUR, 'CASH', member_name,
       'Nộp trước tiền lưu trú', 'CONFIRMED', @since + INTERVAL 1 HOUR, @since + INTERVAL 1 HOUR,
       @since + INTERVAL 1 HOUR, @accountant
FROM demo_stay;

INSERT INTO balance_transaction (resident_id, ledger, type, amount, occurred_at, method, payer_name, note, status,
                                 confirmed_at, locked_at, created_at, created_by)
SELECT resident_id, 'DEPOSIT', 'DEPOSIT_RECEIPT', deposit, @since + INTERVAL 1 HOUR, 'CASH', member_name, NULL,
       'CONFIRMED', @since + INTERVAL 1 HOUR, @since + INTERVAL 1 HOUR, @since + INTERVAL 1 HOUR, @accountant
FROM demo_stay
WHERE deposit > 0;

-- 013: đồ đang gửi (Hành chính nhận từ người đại diện ngày vào ở, như V900_19), để demo trả đồ sau qua đời
SET @good = (SELECT id FROM catalog_item WHERE catalog_type = 'M12.CONDITION_LEVEL' AND code = 'GOOD');
SET @used = (SELECT id FROM catalog_item WHERE catalog_type = 'M12.CONDITION_LEVEL' AND code = 'SIGNS_OF_USE');

CREATE TEMPORARY TABLE demo_belonging
(
    id           BIGINT PRIMARY KEY,
    resident_id  BIGINT,
    type_code    VARCHAR(32),
    description  VARCHAR(200),
    quantity     DECIMAL(10, 2),
    unit         VARCHAR(20),
    condition_id BIGINT,
    giver_id     BIGINT
);

INSERT INTO demo_belonging VALUES
    (99051, 9041, 'WHEELCHAIR', 'Xe lăn tay đẩy màu xám', 1, 'chiếc', @used, 9041),
    (99052, 9041, 'DOCUMENTS', 'Sổ khám bệnh, thẻ bảo hiểm y tế', 2, 'cuốn', @good, 9041),
    (99053, 9042, 'GLASSES', 'Kính lão gọng đen', 1, 'cái', @good, 9042);

INSERT INTO belonging (id, resident_id, type_id, description, quantity, unit, intake_handover_id, status, holder_type,
                       holder_id, storage_location_id, condition_level_id, current_handover_id, current_handover_at,
                       version, created_by, created_at)
SELECT d.id, d.resident_id, t.id, d.description, d.quantity, d.unit, d.id, 'HELD', 'STAFF', @office_staff, 9703,
       d.condition_id, d.id, @since, 1, @office, @since
FROM demo_belonging d
         JOIN catalog_item t ON t.catalog_type = 'M12.BELONGING_TYPE' AND t.code = d.type_code;

INSERT INTO belonging_handover (id, belonging_id, resident_id, kind, target_status, giver_type, giver_id,
                                recipient_type, recipient_id, occurred_at, quantity, condition_level_id,
                                storage_location_id, holder_absent, valuable, photo_file_ids, recorded_by, recorded_at)
SELECT id, id, resident_id, 'INTAKE', 'HELD', 'FAMILY_MEMBER', giver_id, 'STAFF', @office_staff, @since, quantity,
       condition_id, 9703, FALSE, FALSE, JSON_ARRAY(), @office, @since
FROM demo_belonging;

DROP TEMPORARY TABLE demo_belonging;

-- 001, 004, 003: 9042 Bác sĩ chuyển viện lúc 20:00 hôm qua (như lệnh Chuyển viện: dòng lịch sử trạng thái, lượt vắng
-- Bệnh viện Đang mở, giường giữ)
UPDATE resident SET status = 'HOSPITALIZED', status_since = @hospital_at WHERE id = 9042;

INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, value_before, value, starts_at, command,
                            actor_id, by_system, reason, details)
VALUES ('M01.RESIDENT', 9042, 'STATUS', 'M01', 'POINT', 'IN_RESIDENCE', 'HOSPITALIZED', @hospital_at, 'TRANSFER_OUT',
        @doctor, FALSE, 'Khó thở, chuyển cấp cứu', JSON_OBJECT('conditionWaiver', NULL));

SET @transfer_history = LAST_INSERT_ID();

INSERT INTO absence (kind, resident_id, absence_type, departed_at, transfer_unit, handover_staff_id, takes_medication,
                     status, created_by, created_at)
VALUES ('ABSENCE', 9042, 'HOSPITAL', @hospital_at, 'Bệnh viện Bạch Mai', @nurse_staff, FALSE, 'OPEN', @doctor,
        @hospital_at);

UPDATE bed SET state = 'HELD', hold_reason = 'ABSENT_RESIDENT', hold_resident_id = 9042 WHERE id = 9108;

INSERT INTO bed_state_history (bed_id, from_state, to_state, event, occurred_at, actor_id, basis_type, basis_id,
                               floor_area_id)
SELECT 9108, 'OCCUPIED', 'HELD', 'ABSENT_KEEP_BED', @hospital_at, @doctor, 'RESIDENT_STATUS', @transfer_history,
       r.floor_id
FROM bed b
         JOIN room r ON r.id = b.room_id
WHERE b.id = 9108;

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
WHERE username IN ('demo.nguoithan.giang', 'demo.nguoithan.hung');

INSERT INTO permission_assignment (kind, applies_to, account_id, role, effective_from, actor_id, reason)
SELECT 'ROLE_ASSIGNMENT', 'ACCOUNT', id, 'AC-10', created_at, @office, 'Dữ liệu mẫu demo người thân (qua đời)'
FROM account
WHERE username IN ('demo.nguoithan.giang', 'demo.nguoithan.hung');
