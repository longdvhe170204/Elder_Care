-- Q-475 (2026-11-30): bỏ bước duyệt kế hoạch chăm sóc. Bản Chờ duyệt còn lại trở về Nháp để Bác sĩ Ban hành.
UPDATE care_plan SET status = 'DRAFT', submitted_at = NULL, reminded_at = NULL, escalated_at = NULL, version = version + 1
WHERE status = 'PENDING_APPROVAL';
