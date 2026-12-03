-- Q-498 (2026-12-03, 012 FR-010a): người đại diện tự có quyền "xem chi phí". Bật cho người đại diện đang có mà quyền còn
-- tắt: ghi lịch sử từ lúc người đó thành người đại diện (lần đặt gần nhất; không có thì ngày bắt đầu quan hệ), để quyền
-- tra theo thời điểm (đồng hồ giả lập của demo, test) đã bật, rồi bật cột. Cú pháp MySQL 8.0 và 8.4.
INSERT INTO status_history (entity_type, entity_id, attribute, module, kind, value, starts_at, command, by_system)
SELECT 'M10.FAMILY_RELATIONSHIP',
       fr.id,
       'VIEW_COSTS',
       'M10',
       'POINT',
       'true',
       COALESCE((SELECT MAX(h.starts_at)
                 FROM status_history h
                 WHERE h.entity_type = 'M10.FAMILY_RELATIONSHIP'
                   AND h.entity_id = fr.id
                   AND h.attribute = 'REPRESENTATIVE'
                   AND h.value = 'true'), fr.started_at),
       'Q498_REPRESENTATIVE_VIEW_COSTS',
       TRUE
FROM family_relationship fr
WHERE fr.status = 'ACTIVE'
  AND fr.representative
  AND NOT fr.view_costs;

UPDATE family_relationship
SET view_costs = TRUE
WHERE status = 'ACTIVE'
  AND representative
  AND NOT view_costs;
