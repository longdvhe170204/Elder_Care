-- Q-467 (chủ dự án chốt 2026-11-29; tiếp Q-356): ý kiến về việc vào ở có bằng chứng theo nguồn. Nguồn là chính người cao
-- tuổi và ý kiến Đồng ý, Không đồng ý thì bắt buộc tệp bản ký hoặc điểm chỉ; nguồn khác hoặc Không bày tỏ được thì bắt buộc
-- ghi chú (dịch vụ kiểm, 004 FR-004a). Cột thêm mới, dòng cũ để trống. Tệp như nội dung ý kiến: bất biến (FR-001).
-- Cú pháp dùng được ở MySQL 8.0 và 8.4 (research R-01 của 000).
ALTER TABLE admission_record
    ADD COLUMN evidence_file_id BIGINT NULL COMMENT 'Ý kiến vào ở: bản ký, điểm chỉ hoặc biên bản (Q-467)',
    ADD CONSTRAINT fk_admission_record_evidence FOREIGN KEY (evidence_file_id) REFERENCES file (id) ON DELETE RESTRICT;

DROP TRIGGER trg_admission_record_row_lock;

DELIMITER $$
-- Dòng đã khóa không đổi (constitution XII); người, cha, dấu thời gian tạo bất biến; nội dung ý kiến (cả tệp bằng chứng,
-- Q-467) bất biến, ý kiến chỉ đổi Hiệu lực -> Được thay thế; opinion_at_admission_id đặt một lần (FR-001, FR-004a).
CREATE TRIGGER trg_admission_record_row_lock
    BEFORE UPDATE
    ON admission_record
    FOR EACH ROW
BEGIN
    IF OLD.locked_at IS NOT NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'admission_record row is locked (constitution XII)';
    END IF;
    IF NOT (NEW.kind <=> OLD.kind AND NEW.resident_id <=> OLD.resident_id AND NEW.application_id <=> OLD.application_id
        AND NEW.created_by <=> OLD.created_by AND NEW.created_at <=> OLD.created_at) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'resident, parent and creation stamp of admission_record are immutable';
    END IF;
    IF OLD.opinion_at_admission_id IS NOT NULL AND NOT (NEW.opinion_at_admission_id <=> OLD.opinion_at_admission_id) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'opinion_at_admission_id is set once (FR-004a)';
    END IF;
    IF OLD.kind = 'OPINION' AND NOT (NEW.opinion <=> OLD.opinion AND NEW.source_type <=> OLD.source_type
        AND NEW.source_family_member_id <=> OLD.source_family_member_id AND NEW.note <=> OLD.note
        AND NEW.evidence_file_id <=> OLD.evidence_file_id) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'admission opinion content is immutable (FR-001)';
    END IF;
    IF OLD.kind = 'OPINION' AND OLD.status = 'SUPERSEDED' AND NEW.status <> 'SUPERSEDED' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'a superseded admission opinion cannot change (FR-001)';
    END IF;
END$$
DELIMITER ;
