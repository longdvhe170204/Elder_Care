-- Q-498 (2026-12-03, 012 FR-010a): người đại diện tự có quyền "xem chi phí". V099_19 bật cho dữ liệu đã có lúc nâng cấp;
-- schema demo dựng mới thì V099_19 chạy trước dữ liệu mẫu V900_*, nên bật lại ở đây cho người đại diện mẫu còn tắt
-- (Nguyễn Văn Rạng 9001 của V900_01). Lịch sử từ lúc người đó thành người đại diện. Cú pháp MySQL 8.0 và 8.4.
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
