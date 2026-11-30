-- Q-468 (chủ dự án chốt 2026-11-30; 001 FR-023a, FR-023c, FR-023h): phiếu nguyện vọng cuối đời không còn nhận định khả năng
-- tự quyết của Bác sĩ. Phiên bản mới để trống năm cột nhận định (assessing_doctor_id, can_self_determine, assessed_at,
-- support_method, review_date); phiên bản cũ giữ nguyên giá trị. Chỉ dựng lại CHECK đòi các cột này ở phiên bản Hiệu lực;
-- ck_wish_signer, ck_wish_assessment đã bỏ qua giá trị NULL nên giữ. Cú pháp dùng được ở MySQL 8.0 và 8.4.
ALTER TABLE wish
    DROP CHECK ck_wish_kind_columns;

ALTER TABLE wish
    ADD CONSTRAINT ck_wish_kind_columns CHECK (
        (kind = 'END_OF_LIFE'
            AND status IN ('ACTIVE', 'SUPERSEDED', 'DRAFT', 'DISCARDED')
            AND respondent_type IN ('RESIDENT', 'PATIENT_REPRESENTATIVE', 'LEGAL_REPRESENTATIVE')
            AND (status IN ('DRAFT', 'DISCARDED')
                OR (choice IS NOT NULL AND first_contact IS NOT NULL AND signer_type IS NOT NULL
                    AND signed_at IS NOT NULL AND signed_copy_file_id IS NOT NULL AND source IS NOT NULL))
            AND hospital1_name IS NULL AND hospital1_address IS NULL AND hospital2_name IS NULL
            AND hospital2_address IS NULL AND insurance_registration_place IS NULL AND insurance_card_number IS NULL
            AND insurance_card_expiry IS NULL AND ask_family_first IS NULL AND escort IS NULL
            AND notify_family_member_ids IS NULL)
            OR (kind = 'TREATMENT'
            AND status IN ('ACTIVE', 'EXPIRED', 'DRAFT', 'DISCARDED')
            AND respondent_type IN ('RESIDENT', 'FAMILY_MEMBER', 'OBSERVING_STAFF')
            AND (status IN ('DRAFT', 'DISCARDED')
                OR (hospital1_name IS NOT NULL AND hospital1_address IS NOT NULL AND ask_family_first IS NOT NULL
                    AND escort IS NOT NULL))
            AND choice IS NULL AND first_contact IS NULL AND relationship IS NULL AND assessing_doctor_id IS NULL
            AND can_self_determine IS NULL AND assessed_at IS NULL AND support_method IS NULL AND review_date IS NULL
            AND signer_type IS NULL AND signer_family_member_id IS NULL AND representative_selection IS NULL
            AND court_decision_number IS NULL AND court_decision_date IS NULL AND court_decision_court IS NULL
            AND court_decision_file_id IS NULL AND signed_at IS NULL AND source IS NULL));
