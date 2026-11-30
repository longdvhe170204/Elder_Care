-- Chủ dự án 2026-11-30 (lệch 001 FR-023c, ghi ở plan 001): bỏ câu hỏi "người đại diện được chọn theo cách nào" trên form
-- phiếu nguyện vọng cuối đời, cách chọn theo hồ sơ người thân. Cột representative_selection không còn bắt buộc khi người
-- đại diện của người bệnh ký; vẫn chỉ được có giá trị khi người ký là người đại diện của người bệnh. Phiên bản cũ giữ
-- nguyên giá trị. Cú pháp dùng được ở MySQL 8.0 và 8.4.
ALTER TABLE wish
    DROP CHECK ck_wish_selection;

ALTER TABLE wish
    ADD CONSTRAINT ck_wish_selection CHECK (
        kind <> 'END_OF_LIFE' OR status IN ('DRAFT', 'DISCARDED')
            OR signer_type = 'PATIENT_REPRESENTATIVE' OR representative_selection IS NULL);
