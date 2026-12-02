-- Q-477 (2026-12-01): kế hoạch chăm sóc không còn bản Nháp lưu riêng; bản Nháp còn lại chuyển Đã hủy.
UPDATE care_plan SET status = 'CANCELLED', end_reason = 'CANCELLED', version = version + 1
WHERE status = 'DRAFT';
