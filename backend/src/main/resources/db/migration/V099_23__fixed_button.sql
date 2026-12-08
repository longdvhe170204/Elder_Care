-- Nút bấm khẩn cấp cố định tại chỗ (không gắn người cao tuổi): mỗi nút một khóa bí mật (chỉ lưu SHA-256) và vị trí.
CREATE TABLE fixed_button
(
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    key_hash       CHAR(64)     NOT NULL,
    floor_area_id  BIGINT       NOT NULL,
    location_label VARCHAR(200) NOT NULL,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    last_press_key VARCHAR(100) NULL,
    last_alert_id  BIGINT       NULL,
    CONSTRAINT uq_fixed_button_key UNIQUE (key_hash)
) COMMENT = 'DataGroup=CATALOG';
-- Tài khoản ứng dụng chỉ được sửa hai cột ghi lần bấm gần nhất; khai báo, khóa nút làm ở cơ sở dữ liệu.
GRANT UPDATE (last_press_key, last_alert_id) ON fixed_button TO 'eldercare_app'@'%';
