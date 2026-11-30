package com.eldercare.backend.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.incident.api.spi.AlertStaffPort;
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import com.eldercare.backend.incident.internal.incident.service.IncidentCloseRule;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Ai được đóng sự cố theo mức (BR-M05-09, chốt BF-06, siết 2026-11-30): Nhẹ, Trung bình do Điều dưỡng, Trưởng tầng, Bác sĩ;
 * Khẩn cấp do Bác sĩ đóng, lúc đóng không có Bác sĩ trực thì như các mức kia để sự cố không tồn đọng.
 */
class BR_M05_09_IncidentCloseRuleTest {
    private static final Instant NOW = Instant.parse("2026-11-30T03:00:00Z");
    private final AlertStaffPort staff = mock(AlertStaffPort.class);
    private final BusinessTime time = mock(BusinessTime.class);
    private final IncidentCloseRule rule = new IncidentCloseRule(staff, time);

    private void doctorsOnDuty(boolean onDuty) {
        when(time.now()).thenReturn(NOW);
        when(staff.onDutyDoctors(NOW)).thenReturn(onDuty ? List.of(5L) : List.of());
    }

    @Test
    void critical_withDoctorOnDuty_onlyDoctor() {
        doctorsOnDuty(true);

        assertThat(rule.closers(IncidentLevel.CRITICAL)).containsExactly(Role.DOCTOR);
    }

    @Test
    void critical_noDoctorOnDuty_nurseFloorManagerDoctor() {
        doctorsOnDuty(false);

        assertThat(rule.closers(IncidentLevel.CRITICAL))
                .containsExactlyInAnyOrder(Role.NURSING_STAFF, Role.FLOOR_MANAGER, Role.DOCTOR);
    }

    @Test
    void lowAndMedium_unchanged_evenWithDoctorOnDuty() {
        doctorsOnDuty(true);

        assertThat(rule.closers(IncidentLevel.LOW))
                .containsExactlyInAnyOrder(Role.NURSING_STAFF, Role.FLOOR_MANAGER, Role.DOCTOR);
        assertThat(rule.closers(IncidentLevel.MEDIUM))
                .containsExactlyInAnyOrder(Role.NURSING_STAFF, Role.FLOOR_MANAGER, Role.DOCTOR);
    }

    @Test
    void noStaffPort_treatedAsNoDoctorOnDuty_soNothingGetsStuck() {
        var withoutPort = new IncidentCloseRule(null, time);

        assertThat(withoutPort.closers(IncidentLevel.CRITICAL))
                .containsExactlyInAnyOrder(Role.NURSING_STAFF, Role.FLOOR_MANAGER, Role.DOCTOR);
    }
}
