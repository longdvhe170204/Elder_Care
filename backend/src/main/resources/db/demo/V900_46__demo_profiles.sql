-- Chỉ profile demo. Danh sách đóng theo V900_01, 17, 19, 20, 21, 36_1, 37.
-- Ảnh minh họa nằm trong demo-portraits, không ghi vào S3. Không thay dữ liệu người dùng đã nhập.
CREATE TEMPORARY TABLE demo_profile (
    id BIGINT PRIMARY KEY, gender VARCHAR(10), photo_size INT, photo_hash CHAR(64),
    preference VARCHAR(255), history VARCHAR(255)
);
INSERT INTO demo_profile VALUES
    (9001, 'FEMALE', 14053, '6311739b87810909b6b5f0228f43af99b5de54e9181cad7567fd7669daf2d9dd',
     'Thích đọc báo buổi sáng.', 'Đã phẫu thuật thay thủy tinh thể mắt trái.'),
    (9002, 'MALE', 12999, 'c377fd39c12e4db836610071847f9c9bc2a047612e1e73a058f4b7ea4cb22238',
     'Thích chơi cờ tướng sau bữa sáng.', 'Từng bó bột cổ tay phải, đã tháo bột.'),
    (9003, 'FEMALE', 14282, '685d170ca35a3adb738ccd69b0f8b1ff25e4bd6785aa60fd1e09a69e2311641a',
     'Thích chăm cây và sinh hoạt nhóm nhỏ.', 'Đã phẫu thuật đục thủy tinh thể.'),
    (9004, 'MALE', 12697, 'e42340ab215de60dd8aeb59c9b2dc8ac683ca291793420dffefe95fa52bfcad7',
     'Thường nghe thời sự buổi tối.', 'Từng điều trị viêm khớp gối.'),
    (9005, 'FEMALE', 13952, 'd3110ca8eb9c5b05c1862de97be413f896ad56211c2274408854a0c337963554',
     'Thích nghe nhạc dân ca.', 'Đã tập phục hồi sau chấn thương cổ chân.'),
    (9006, 'MALE', 14140, '06e9a386d8f670718458efdf901bd9958a1a3142d7d05d3d85a7d573ae323576',
     'Muốn gọi điện cho con vào buổi tối.', 'Từng dùng paracetamol sau nhổ răng, đã ngừng.'),
    (9007, 'MALE', 12762, '8092de54aee40e9baeda5dcddb6450f032612ffa4dfdde16aaa951931790b845',
     'Thích đọc sách lịch sử.', 'Đã phẫu thuật thoát vị bẹn.'),
    (9008, 'FEMALE', 13401, 'ab1414c1ff8cba9cdf39bf6f63d91369f4722bc9d90fa45f05d2d74be8a0ea55',
     'Thích đi dạo trong sân sau bữa sáng.', 'Từng điều trị viêm xoang.'),
    (9009, 'MALE', 13554, 'fef4898cfa27e841b41e1854a901841c31d297c82b9bf62d47f10049e5d4a43b',
     'Có thói quen ghi nhật ký.', 'Đã hoàn tất đợt vật lý trị liệu vai trái.'),
    (9010, 'FEMALE', 12734, '8e34f64814488574d3b201cce0b48b83ea2cc13dbbe09e673dd62a64b6a66907',
     'Thích tham gia lớp thủ công.', 'Từng điều trị đau thắt lưng.'),
    (9021, 'FEMALE', 13406, '41d7315f71a86f9c22320e932cd72909c047ca113b8b6b2af98e535c527a13b7',
     'Thích nghe đài trước giờ nghỉ trưa.', 'Đã phẫu thuật mắt phải.'),
    (9022, 'FEMALE', 14939, '8003e69f27daaf3a3e4b9f28f71821935124219b0ee4b42a2335e8a3e2e80f8a',
     'Ưu tiên trò chuyện ở nơi yên tĩnh.', 'Từng điều trị viêm tai giữa.'),
    (9031, 'FEMALE', 13528, 'e1ac8a9a7c9b9525e1692ab0d00bc844ba7b93e20fb5fab9dc832b268fbe3284',
     'Thích ghép tranh trong giờ sinh hoạt.', 'Đã điều trị gãy cổ tay trái.'),
    (9032, 'MALE', 13023, '67807e6aa9e6beadd7d0d96dd74a3b6d416a38a11a7957890e4b39d2e06000fb',
     'Thường mang theo kính đọc sách.', 'Từng phẫu thuật đục thủy tinh thể hai mắt.'),
    (9033, 'FEMALE', 16332, 'b06648262cbfadfdec77a52a54e6a9d74a62411bed9bb466de1ca10088b14b39',
     'Thích gọi video cho cháu sau bữa trưa.', 'Đã hoàn tất đợt phục hồi vận động cổ tay.'),
    (9034, 'MALE', 14025, 'f0e7ebefffe7dc1ce82aed1d906accee82956b5c4ae05fca688f8eabaab696ca',
     'Thích nghe nhạc không lời.', 'Đã phẫu thuật cắt túi mật.'),
    (9041, 'MALE', 12965, '61746751d0b238714372d54c55aa8e09f517d708376940f7e6e9cf2a4dedcbb7',
     'Thích chơi cờ cùng bạn.', 'Từng điều trị chấn thương vai phải.'),
    (9042, 'FEMALE', 13686, 'bbdde362c139ca8dfdacee73b65ce580daf604fd15589685c62518df277a7069',
     'Gia đình thường liên hệ vào buổi chiều.', 'Từng điều trị viêm phế quản.'),
    (9101, 'FEMALE', 14684, 'a1c3064980f4522d4da59fbb91ab6a70a3996bc9ce8d60caf5116d1f1c072125',
     'Thích đọc thơ và trò chuyện cùng người thân.', 'Từng điều trị đau khớp gối.'),
    (9102, 'MALE', 13018, '87f4afac6740441085605af837040bed2c5cf155bd4dd6c66652362f46842e65',
     'Ưu tiên chữ lớn khi đọc lịch sinh hoạt.', 'Đã phẫu thuật mắt trái.'),
    (9103, 'MALE', 13699, '068e655ee8e60f298d1d2227bbc8321bc0fb63e3297c22545e3c783d7886a8d1',
     'Thích xem các chương trình thể thao.', 'Từng dùng thuốc giảm đau sau chấn thương, đã ngừng.'),
    (9104, 'FEMALE', 15358, '35928c82d578a6cab311d13bc041726f2a05aaec51c4c9148d7d72290dbf3e67',
     'Thích nghe kể chuyện và xem ảnh gia đình.', 'Từng tập phục hồi vận động sau ngã.'),
    (9105, 'MALE', 15587, 'b208e5529aeab217ad161ec5bc49637c0328b4b127aadfeed10ac936e4cc2509',
     'Gia đình mang sách nói vào cuối tuần.', 'Đã điều trị gãy cổ xương đùi.'),
    (9106, 'FEMALE', 13672, '3701b242b35cf09e71a700d96619d5965b660ae9c3415169b8e5d3c86993b8a7',
     'Thích tham gia hoạt động làm vườn.', 'Từng điều trị viêm dạ dày.'),
    (9107, 'MALE', 12750, '2b4371321bdaf64f379251430c7d155194b36488773b73ebc651f398df2e8f57',
     'Thích sinh hoạt theo nhóm nhỏ.', 'Đã tập vật lý trị liệu khớp gối.'),
    (9108, 'FEMALE', 14799, '32ff6794069f7d82ae5b07af594d1ca6b73d97aaab95126875f6cc9eda9a904a',
     'Thích nghe nhạc trữ tình vào buổi chiều.', 'Từng phục hồi chức năng sau tai biến.');

-- Chỉ giữ đúng hồ sơ mẫu, kể cả khi cơ sở dữ liệu đã có người mới.
DELETE p FROM demo_profile p LEFT JOIN resident r ON r.id=p.id
    AND r.profile_code REGEXP CONCAT('^NCT-[0-9]{4}-00', p.id, '$')
WHERE r.id IS NULL;

INSERT INTO file (uuid, original_name, mime_type, size_bytes, sha256, uploaded_by, uploaded_at,
                  owner_type, owner_id, attached_at)
SELECT CONCAT('decade00-0000-4000-8000-', LPAD(r.id,12,'0')), CONCAT('nct-', r.id, '.jpg'),
       'image/jpeg', p.photo_size, p.photo_hash, r.created_by, r.created_at,
       'M01.RESIDENT_PHOTO', r.id, r.created_at
FROM resident r JOIN demo_profile p ON p.id=r.id AND p.gender=r.gender
WHERE r.photo_file_id IS NULL AND NOT EXISTS (
    SELECT 1 FROM file f WHERE f.owner_type='M01.RESIDENT_PHOTO' AND f.owner_id=r.id);

-- Tiền tố 000 dành cho dữ liệu giả lập ở đây. Giữ riêng từng khóa liên hệ đã có.
UPDATE resident r JOIN demo_profile p ON p.id=r.id
LEFT JOIN file f ON f.uuid=CONCAT('decade00-0000-4000-8000-', LPAD(r.id,12,'0'))
    AND f.owner_type='M01.RESIDENT_PHOTO' AND f.owner_id=r.id AND p.gender=r.gender
LEFT JOIN resident other_r ON other_r.id_document_number=CONCAT('000', IF(r.gender='MALE',0,1),
    DATE_FORMAT(r.date_of_birth,'%y'), LPAD(r.id,6,'0'))
SET r.photo_file_id=COALESCE(r.photo_file_id, f.id),
    r.id_document_type=IF(r.id_document_number IS NULL AND other_r.id IS NULL,
                          COALESCE(r.id_document_type,'CITIZEN_ID'), r.id_document_type),
    r.id_document_number=IF(COALESCE(r.id_document_type,'CITIZEN_ID')='CITIZEN_ID' AND other_r.id IS NULL,
        COALESCE(r.id_document_number, CONCAT('000', IF(r.gender='MALE',0,1),
            DATE_FORMAT(r.date_of_birth,'%y'), LPAD(r.id,6,'0'))), r.id_document_number),
    r.contact_address=COALESCE(r.contact_address, r.permanent_address),
    r.contact=JSON_INSERT(COALESCE(r.contact,JSON_OBJECT()), '$.phoneNumber', CONCAT('000000',r.id),
                          '$.email', CONCAT('nct.',r.id,'@example.com')),
    r.special_notes=COALESCE(r.special_notes, p.preference);

-- Không ghi đè lần đánh giá, mục sức khỏe hoặc hồ sơ đã kết thúc. Chỉ bổ sung lịch sử,
-- không phát sinh đơn thuốc, lịch dùng thuốc, dị ứng thực phẩm hay hoạt chất cần đối chiếu.
SET @doctor_demo = (SELECT id FROM account WHERE username='demo.bacsi' AND staff_id=9004);
SET @source_demo = (SELECT MIN(id) FROM catalog_item WHERE catalog_type='M01.INFORMATION_SOURCE'
                    AND name='Người thân' AND status='ACTIVE');
SET @mild_demo = (SELECT MIN(id) FROM catalog_item WHERE catalog_type='M01.ALLERGY_SEVERITY'
                  AND name='Nhẹ' AND status='ACTIVE');

DELETE p FROM demo_profile p JOIN resident r ON r.id=p.id
WHERE r.status NOT IN ('IN_RESIDENCE','HOSPITALIZED') OR @doctor_demo IS NULL;

INSERT INTO assessment (resident_id, type, performed_by, performed_at, comment, care_note, care_level,
                        proposed_residence_type, status, confirmed_by, confirmed_at)
SELECT r.id, 'INITIAL', @doctor_demo, r.created_at,
       CASE r.current_care_level
           WHEN 'BASIC' THEN 'Tự thực hiện phần lớn sinh hoạt cá nhân, cần nhắc lịch sinh hoạt.'
           WHEN 'REGULAR' THEN 'Cần hỗ trợ thường xuyên khi di chuyển và vệ sinh cá nhân.'
           WHEN 'SPECIAL' THEN 'Cần người hỗ trợ trực tiếp khi chuyển tư thế và sinh hoạt cá nhân.'
       END, p.preference, r.current_care_level, c.residence_type, 'CONFIRMED', @doctor_demo, r.created_at
FROM demo_profile p JOIN resident r ON r.id=p.id
JOIN contract c ON c.id=r.id AND c.resident_id=r.id AND c.status='ACTIVE'
WHERE r.current_care_level IN ('BASIC','REGULAR','SPECIAL')
  AND NOT EXISTS (SELECT 1 FROM assessment a WHERE a.resident_id=r.id);

DELETE p FROM demo_profile p WHERE @source_demo IS NULL
    OR EXISTS (SELECT 1 FROM health_item h WHERE h.resident_id=p.id);

INSERT INTO health_item (resident_id, type, free_text, source_id, recorded_by, recorded_at)
SELECT r.id, 'MEDICAL_HISTORY', p.history, @source_demo, @doctor_demo, r.created_at
FROM demo_profile p JOIN resident r ON r.id=p.id;

INSERT INTO health_item (resident_id, type, free_text, source_id, recorded_by, recorded_at)
SELECT r.id, 'CHRONIC_CONDITION',
       CASE WHEN r.id IN (9004,9102,9107) THEN 'Thoái hóa khớp gối'
            ELSE 'Tăng huyết áp' END, @source_demo, @doctor_demo, r.created_at
FROM demo_profile p JOIN resident r ON r.id=p.id
WHERE r.id IN (9004,9009,9021,9031,9101,9102,9104,9105,9107,9108);

INSERT INTO health_item (resident_id, type, free_text, severity_id, source_id, recorded_by, recorded_at)
SELECT r.id, 'ALLERGY', IF(r.id=9104,'Lông mèo','Bụi nhà'), @mild_demo, @source_demo, @doctor_demo, r.created_at
FROM demo_profile p JOIN resident r ON r.id=p.id
WHERE r.id IN (9008,9032,9104) AND @mild_demo IS NOT NULL;
DROP TEMPORARY TABLE demo_profile;

-- Không đổi thông tin đăng nhập, số điện thoại khôi phục, phòng ban, tầng, giấy phép hay phân công.
UPDATE staff_profile s JOIN account a ON a.id=s.account_id AND a.staff_id=s.id
SET s.email=COALESCE(s.email, CONCAT(a.username,'@example.com')),
    s.address=COALESCE(s.address, CONCAT('Số ', MOD(s.id,100)+10, ', ',
        ELT(1+MOD(s.id,5),'Cầu Giấy','Đống Đa','Tây Hồ','Thanh Xuân','Long Biên'), ', Hà Nội')),
    s.specialty=COALESCE(s.specialty, CASE s.position
        WHEN 'Bác sĩ' THEN IF(s.id=9004,'Lão khoa','Nội tổng quát')
        WHEN 'Điều dưỡng' THEN IF(MOD(s.id,2)=0,'Điều dưỡng lão khoa','Điều dưỡng đa khoa')
        WHEN 'Nhân viên chăm sóc' THEN IF(MOD(s.id,2)=0,'Hỗ trợ sinh hoạt cá nhân','Hỗ trợ vận động')
        WHEN 'Quản lý viện' THEN 'Quản lý cơ sở chăm sóc người cao tuổi'
        WHEN 'Trưởng tầng' THEN 'Điều phối chăm sóc tại tầng'
        WHEN 'Nhân viên bếp' THEN 'Chế biến suất ăn cho người cao tuổi'
        WHEN 'Kế toán' THEN 'Kế toán dịch vụ và công nợ'
        WHEN 'Hành chính' THEN 'Tiếp nhận và quản lý hồ sơ'
    END)
WHERE (s.id BETWEEN 9001 AND 9019 OR s.id BETWEEN 9023 AND 9038)
  AND a.username LIKE 'demo.%';
