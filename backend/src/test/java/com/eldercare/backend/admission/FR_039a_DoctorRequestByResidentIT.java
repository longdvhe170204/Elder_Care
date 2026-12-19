package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import tools.jackson.databind.node.ObjectNode;

/**
 * 004 FR-039 sửa theo Q-564 (D chốt 2026-12-19): Bác sĩ không lập yêu cầu đổi mức chăm sóc (đổi mức chỉ bắt đầu từ gia đình).
 */
@AutoConfigureMockMvc
@WithMockUser
class FR_039a_DoctorRequestByResidentIT extends ChangeTestBase {

    private ObjectNode byResident(long residentId) {
        return (ObjectNode) JSON.readTree("""
                {"residentId": %d, "changeTypes": ["CARE_LEVEL"], "newValue": {"careLevel": "REGULAR"},
                 "requestedEffectiveDate": "%s", "reason": "Đánh giá lại"}""".formatted(residentId, today().plusDays(3)));
    }

    /** Q-564 (D chốt 2026-12-19): đổi mức chỉ bắt đầu từ gia đình; Bác sĩ không lập yêu cầu, chỉ đánh giá lại. */
    @Test
    void Q564_doctorCannotCreateACareLevelRequest() throws Exception {
        Setup s = activeSetup();
        user.set(doctor.user());
        createRaw("/api/v1/residency-change-requests", byResident(s.residentId()))
                .andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM approval_request WHERE type = ? AND resident_id = ?",
                        Integer.class,
                        "M02.RESIDENCY_CHANGE",
                        s.residentId()))
                .isZero();
    }

    @Test
    void residentWithoutActiveContract_blocked() throws Exception {
        long residentId = residentWithRepresentative();
        user.set(doctor.user());

        createRaw("/api/v1/residency-change-requests", byResident(residentId)).andExpect(status().isConflict());
    }
}
