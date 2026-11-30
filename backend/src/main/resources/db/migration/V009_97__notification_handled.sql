-- Góp ý demo BF-10 (2026-11-27, chủ dự án duyệt): thời điểm module nguồn báo việc của thông báo đã xử lý xong.
-- Cột trạng thái dẫn xuất, trigger trg_notification_row_lock cho phép đổi. Cú pháp dùng được ở MySQL 8.0 và 8.4.
ALTER TABLE notification ADD COLUMN handled_at DATETIME(6) NULL;
GRANT UPDATE (handled_at) ON notification TO 'eldercare_app'@'%';
