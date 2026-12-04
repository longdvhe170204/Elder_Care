-- Q-461 (2026-11-27): phiếu đối chiếu thuốc do Bác sĩ lập thì chính Bác sĩ đó tự xác nhận, không áp quy tắc hai người
-- (006 FR-035, FR-038; MedicationReconciliationService.confirm). Ràng buộc chk_recon_two_person của V006_04 còn chặn
-- người gửi trùng người xác nhận nên lệnh Xác nhận hợp lệ trả 500. Phiếu Điều dưỡng gửi vẫn chỉ Bác sĩ xác nhận (chặn ở
-- tầng dịch vụ). Cú pháp dùng được ở MySQL 8.0 và 8.4.
ALTER TABLE medication_reconciliation
    DROP CHECK chk_recon_two_person;
