-- Q-461: viện không kê đơn nội bộ và không cấp thuốc. Thuốc dùng khi cần do gia đình chuẩn bị ghi với prescriber_type = 'FAMILY'
-- (căn cứ là hướng dẫn của người đại diện, không có cơ sở kê). INTERNAL giữ lại cho dữ liệu cũ.
-- Chỉ dùng cú pháp có ở MySQL 8.0 và 8.4 (research R-01).
ALTER TABLE prescription DROP CHECK chk_prescription_prescriber;

ALTER TABLE prescription
    MODIFY COLUMN prescriber_type ENUM ('INTERNAL', 'EXTERNAL', 'FAMILY') NOT NULL
        COMMENT 'Prescriber: NOI_BO (chỉ dữ liệu cũ), BEN_NGOAI hoặc GIA_DINH (hướng dẫn của người đại diện)';

ALTER TABLE prescription
    ADD CONSTRAINT chk_prescription_prescriber CHECK (
        prescriber_type = 'INTERNAL'
        OR (prescriber_type = 'FAMILY' AND prescriber_name IS NOT NULL AND prescribed_at IS NOT NULL)
        OR (facility_name IS NOT NULL AND prescriber_name IS NOT NULL AND prescribed_at IS NOT NULL));
