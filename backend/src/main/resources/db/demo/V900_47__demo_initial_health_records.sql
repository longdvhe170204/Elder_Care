-- Hồ sơ sức khỏe ban đầu (FR-017, Q-476) cho nhóm đã nhận ảnh mẫu V900_46.
-- Giữ 9001 và 9002 để thực hành lập mới. Bản nháp cho phép sửa trên màn Sức khỏe.
-- Thuốc chỉ là lời khai khi tiếp nhận, không tạo đơn hay lịch dùng thuốc.
INSERT INTO simple_record (kind, module, resident_id, unique_key, status, content, created_at, created_by)
SELECT 'M01.INITIAL_HEALTH_RECORD', 'M01', r.id, CONCAT('M01.IHR:',r.id), 'DRAFT',
       JSON_OBJECT(
           'bloodType', ELT(1+MOD(r.id,5),'O+','A+','B+','AB+','O+'),
           'mobility', CASE a.care_level
               WHEN 'BASIC' THEN IF(MOD(r.id,2)=0,'Tự đi lại trong phòng và hành lang.','Tự đi lại, dùng gậy khi ra sân.')
               WHEN 'REGULAR' THEN 'Đi quãng ngắn với khung tập đi và người đi kèm.'
               WHEN 'SPECIAL' THEN 'Di chuyển bằng xe lăn, cần hỗ trợ khi rời giường.' END,
           'selfCareAbility', CASE a.care_level
               WHEN 'BASIC' THEN 'Tự ăn uống, thay quần áo và vệ sinh cá nhân.'
               WHEN 'REGULAR' THEN 'Tự ăn, cần hỗ trợ khi tắm và thay quần áo.'
               WHEN 'SPECIAL' THEN 'Cần hỗ trợ khi ăn, thay quần áo và vệ sinh cá nhân.' END,
           'cognition', IF(MOD(r.id,3)=0,'Nhận biết người thân, đôi lúc cần nhắc lịch trong ngày.',
                            'Tỉnh táo, giao tiếp và diễn đạt được nhu cầu.'),
           'initialNeedsNote', a.comment,
           'nutritionNeeds', ELT(1+MOD(r.id,3),'Thích món mềm và canh rau.',
                                 'Thích cơm mềm, thức ăn cắt nhỏ.','Ăn cơm thường, thích món hấp.'),
           'currentMedications', IF(r.id IN (9009,9021,9031,9101,9104,9105,9108),
               'Gia đình khai đang dùng amlodipin trước khi vào viện.',
               'Gia đình chưa ghi nhận thuốc dùng thường xuyên khi tiếp nhận.'),
           'performedBy', a.performed_by,
           'performedAt', DATE_FORMAT(a.performed_at,'%Y-%m-%dT%H:%i:%s.%fZ'),
           'confirmedBy', NULL),
       a.performed_at, a.performed_by
FROM resident r
JOIN file f ON f.id=r.photo_file_id AND f.owner_type='M01.RESIDENT_PHOTO' AND f.owner_id=r.id
    AND f.uuid=CONCAT('decade00-0000-4000-8000-', LPAD(r.id,12,'0'))
JOIN assessment a ON a.resident_id=r.id AND a.type='INITIAL' AND a.status='CONFIRMED'
    AND a.performed_at=r.created_at AND a.care_level=r.current_care_level
WHERE r.id NOT IN (9001,9002) AND r.status IN ('IN_RESIDENCE','HOSPITALIZED')
  AND NOT EXISTS (SELECT 1 FROM simple_record i WHERE i.unique_key=CONCAT('M01.IHR:',r.id)
                  OR (i.kind='M01.INITIAL_HEALTH_RECORD' AND i.resident_id=r.id));
