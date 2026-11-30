-- Q-467 cho ý kiến ở yêu cầu điều chỉnh hợp đồng (chủ dự án chốt 2026-11-30; 004 FR-043h): nguồn là người cao tuổi với ý kiến
-- Đồng ý, Không đồng ý thì bắt buộc tệp bản ký hoặc điểm chỉ; nguồn nhân viên ghi nhận hoặc Chưa nói được thì bắt buộc ghi
-- chú (dịch vụ kiểm). Cột thêm mới, dòng cũ để trống; trigger chặn sửa dòng của V004_96 giữ nguyên nên tệp cũng bất biến.
-- Cú pháp dùng được ở MySQL 8.0 và 8.4 (research R-01 của 000).
ALTER TABLE residency_change_resident_opinion
    ADD COLUMN evidence_file_id BIGINT NULL COMMENT 'Bản ký, điểm chỉ hoặc biên bản (Q-467)',
    ADD CONSTRAINT fk_rcro_evidence FOREIGN KEY (evidence_file_id) REFERENCES file (id) ON DELETE RESTRICT;
