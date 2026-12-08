-- Test luồng BF-12 (2026-12-05, chủ dự án duyệt làm hết đề xuất audit). Dữ liệu mẫu để đi được luồng người thân:
-- (1) người thân mẫu chưa có giấy tờ tùy thân thì quy trình đón luôn bị chặn ID_DOCUMENT_MISMATCH (012 FR-021): ghi CCCD
--     giả cho người thân mẫu (mã 9000 → 9999), số theo mã người thân để đối chiếu được khi demo;
-- (2) hai phản hồi Mới của người thân Lê Văn Cường về Lê Thị Cúc (9101): một khiếu nại mức Cao giao Trưởng tầng, một hỏi
--     đáp mức Thường về chi phí giao Hành chính, hạn theo CFG-M10-01 (24 giờ, 72 giờ). Nội dung là mục CONTENT của bảng
--     sự kiện dùng chung như FeedbackService.submit. Lượt thăm, ở lại gắn ngày nên không nạp sẵn (dễ cũ); lập trên màn.
-- Cú pháp MySQL 8.0 và 8.4.
SET @demo_at = UTC_TIMESTAMP(6);

UPDATE family_member
SET id_document_type   = 'CCCD',
    id_document_number = CONCAT('00119', LPAD(id, 7, '0'))
WHERE id BETWEEN 9000 AND 9999
  AND id_document_number IS NULL;

INSERT INTO feedback (resident_id, sender_type, family_member_id, type, content_group, source, submitted_at, priority,
                      due_basis_at, due_at, assignee_role, status, recorded_by, created_at)
SELECT fr.resident_id, 'FAMILY_MEMBER', fr.family_member_id, f.type, f.content_group, 'PORTAL',
       @demo_at - INTERVAL f.age_hours HOUR, f.priority, @demo_at - INTERVAL f.age_hours HOUR,
       @demo_at - INTERVAL f.age_hours HOUR + INTERVAL f.due_hours HOUR, f.assignee_role, 'NEW', a.id,
       @demo_at - INTERVAL f.age_hours HOUR
FROM family_relationship fr
         JOIN account a ON a.family_member_id = fr.family_member_id
         JOIN (SELECT 'COMPLAINT' AS type, 'CARE' AS content_group, 'HIGH' AS priority, 24 AS due_hours,
                      'FLOOR_MANAGER' AS assignee_role, 2 AS age_hours
               UNION ALL
               SELECT 'QUESTION', 'COSTS_CONTRACT', 'NORMAL', 72, 'OFFICE_STAFF', 5) f
WHERE fr.resident_id = 9101
  AND fr.family_member_id = 9101
  AND fr.status = 'ACTIVE';

INSERT INTO record_event (entity_type, entity_id, module, kind, content, actor_id, by_system, occurred_at, confirmed_at)
SELECT 'M10.FEEDBACK', fb.id, 'M10', 'M10.FEEDBACK_ITEM',
       JSON_OBJECT('type', 'CONTENT',
                   'content', IF(fb.type = 'COMPLAINT',
                                 'Hôm qua mẹ tôi nói bị gọi dậy tắm sớm quá, lúc 5 giờ sáng. Nhờ viện xem lại giờ tắm.',
                                 'Bảng chi phí tháng này có khoản giặt là riêng, cho tôi hỏi khoản này tính theo lần hay theo tháng?'),
                   'healthInformation', FALSE,
                   'fileIds', JSON_ARRAY()),
       fb.recorded_by, FALSE, fb.submitted_at, fb.submitted_at
FROM feedback fb
WHERE fb.resident_id = 9101
  AND fb.family_member_id = 9101
  AND fb.source = 'PORTAL'
  AND fb.submitted_at >= @demo_at - INTERVAL 6 HOUR
  AND NOT EXISTS (SELECT 1
                  FROM record_event e
                  WHERE e.entity_type = 'M10.FEEDBACK'
                    AND e.entity_id = fb.id);
