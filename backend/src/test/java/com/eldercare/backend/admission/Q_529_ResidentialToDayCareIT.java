package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;

/**
 * Q-529 (004 FR-042, kiểm thử BF-08 2026-12-14): phụ lục đổi nội trú sang bán trú được áp dụng thì 004 gọi {@code
 * BedAllocationCommandApi.releaseForDayCare} trong cùng transaction; phân bổ Hiệu lực kết thúc tại lúc áp dụng, giường sang
 * Chờ sẵn sàng như khi kết thúc lưu trú (BF-05). Giường, phân bổ là dữ liệu thật của 003.
 */
@AutoConfigureMockMvc
@WithMockUser
class Q_529_ResidentialToDayCareIT extends ChangeTestBase {

    @Test
    void Q_529_toDayCareApplied_allocationClosed_bedAwaitingReady() throws Exception {
        Setup s = activeSetup();
        long bed = realBed(realRoom(false), "OCCUPIED");
        long allocationId = activeAllocation(s.residentId(), bed);
        LocalDate effective = today().plusDays(1);
        long requestId =
                createAndApprove(request(s.contractId(), "[\"RESIDENCE_TYPE\", \"ARRIVAL_SCHEDULE\"]", """
                {"residenceType": "DAY_CARE", "residencyFeeBillingPeriod": "SESSION",
                 "arrivalSchedule": [{"dayOfWeek": 1, "arrivalTime": "08:00", "departureTime": "16:00"}]}""", effective));
        // Duyệt chưa đụng giường: phân bổ chỉ kết thúc khi phụ lục được áp dụng
        assertThat(jdbc.queryForObject("SELECT status FROM bed_allocation WHERE id=?", String.class, allocationId))
                .isEqualTo("ACTIVE");

        applyDueOn(effective);

        assertThat(requestStatus(requestId)).isEqualTo("APPLIED");
        assertThat(jdbc.queryForMap("SELECT status, end_reason FROM bed_allocation WHERE id=?", allocationId))
                .containsEntry("status", "CLOSED")
                .containsEntry("end_reason", "DAY_CARE_SWITCH");
        assertThat(jdbc.queryForMap("SELECT state, last_closed_allocation_id FROM bed WHERE id=?", bed))
                .containsEntry("state", "AWAITING_READY")
                .containsEntry("last_closed_allocation_id", allocationId);
        assertThat(latestContent(s.contractId()).get("residenceType").asString())
                .isEqualTo("DAY_CARE");
    }
}
