package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.eldercare.backend.support.TestUsers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Q-461 (006 FR-035, FR-038): Bác sĩ lập, gửi phiếu đối chiếu thì tự xác nhận được. Trước V099_20, ràng buộc
 * {@code chk_recon_two_person} chặn người gửi trùng người xác nhận nên lệnh Xác nhận hợp lệ trả 500.
 */
class Q461_DoctorSelfConfirmReconciliationIT extends M07IntegrationTestBase {

    private final long residentId = TestUsers.nextId();

    @Test
    @DisplayName("Q-461: phiếu Đã xác nhận có người gửi trùng người xác nhận được lưu")
    void doctorMayConfirmTicketTheySubmitted() {
        assertThatCode(() -> jdbc.update(
                        "INSERT INTO medication_reconciliation (resident_id, reason, reason_detail, status,"
                                + " created_by_id, created_at, submitted_by_id, submitted_at, confirmed_by_id,"
                                + " confirmed_at, locked_at, `lines`, version)"
                                + " VALUES (?, 'PROFESSIONAL_REQUEST', 'Bác sĩ tự lập', 'CONFIRMED', 10,"
                                + " UTC_TIMESTAMP(6), 10, UTC_TIMESTAMP(6), 10, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6),"
                                + " CAST('[]' AS JSON), 0)",
                        residentId))
                .doesNotThrowAnyException();
        assertThat(jdbc.queryForObject(
                        "SELECT confirmed_by_id FROM medication_reconciliation WHERE resident_id = ?",
                        Long.class,
                        residentId))
                .isEqualTo(10L);
    }
}
