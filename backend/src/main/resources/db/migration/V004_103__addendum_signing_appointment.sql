-- Q-559 (D chốt 2026-12-18; 004 FR-043m): ngày hẹn người đại diện đến viện ký phụ lục, Hành chính đặt khi phụ lục Chờ ký.
-- Chỉ để báo, không đổi ngày hiệu lực. Cột mới không nằm trong các nhóm cột trigger trg_contract_version_row_lock giữ
-- (V004_95) nên sửa được khi dòng chưa khóa (phụ lục Chờ ký). Cú pháp dùng được ở MySQL 8.0 và 8.4 (research R-01 của 000).
ALTER TABLE contract_version
    ADD COLUMN signing_appointment_date DATE NULL COMMENT 'Ngày hẹn ký phụ lục (Q-559)' AFTER signature_note;
