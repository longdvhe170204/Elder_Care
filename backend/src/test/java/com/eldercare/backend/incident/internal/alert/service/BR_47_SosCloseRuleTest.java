package com.eldercare.backend.incident.internal.alert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.incident.internal.alert.domain.AlertRecord;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Quyền đóng cảnh báo SOS (Khẩn cấp; đề xuất 2026-11-30): Bác sĩ đóng; lúc bấm không có Bác sĩ trực thì Điều dưỡng, Trưởng tầng
 * đóng để không tồn đọng. Cảnh báo khác giữ chốt BF-06: Điều dưỡng, Trưởng tầng, Bác sĩ.
 */
class BR_47_SosCloseRuleTest {

    private AlertRecord alert(String type, boolean noOnDutyDoctor) {
        var alert = mock(AlertRecord.class);
        when(alert.type()).thenReturn(type);
        when(alert.noOnDutyDoctor()).thenReturn(noOnDutyDoctor);
        return alert;
    }

    private CurrentUser user(Role... roles) {
        var user = mock(CurrentUser.class);
        when(user.roles()).thenReturn(Set.of(roles));
        return user;
    }

    @Test
    void sos_withDoctorOnDuty_onlyDoctorCloses() {
        var sos = alert("RESIDENT_HELP_REQUEST", false);

        assertThat(AlertHandlingService.mayClose(sos, user(Role.DOCTOR))).isTrue();
        assertThat(AlertHandlingService.mayClose(sos, user(Role.NURSING_STAFF))).isFalse();
        assertThat(AlertHandlingService.mayClose(sos, user(Role.FLOOR_MANAGER))).isFalse();
        assertThat(AlertHandlingService.mayClose(sos, user(Role.CAREGIVER))).isFalse();
    }

    @Test
    void sos_noDoctorOnDuty_nurseAndFloorManagerMayClose() {
        var sos = alert("RESIDENT_HELP_REQUEST", true);

        assertThat(AlertHandlingService.mayClose(sos, user(Role.DOCTOR))).isTrue();
        assertThat(AlertHandlingService.mayClose(sos, user(Role.NURSING_STAFF))).isTrue();
        assertThat(AlertHandlingService.mayClose(sos, user(Role.FLOOR_MANAGER))).isTrue();
        assertThat(AlertHandlingService.mayClose(sos, user(Role.CAREGIVER))).isFalse();
    }

    @Test
    void otherAlerts_keepBf06Rule() {
        var other = alert("FALL", false);

        assertThat(AlertHandlingService.mayClose(other, user(Role.NURSING_STAFF)))
                .isTrue();
        assertThat(AlertHandlingService.mayClose(other, user(Role.FLOOR_MANAGER)))
                .isTrue();
        assertThat(AlertHandlingService.mayClose(other, user(Role.DOCTOR))).isTrue();
        assertThat(AlertHandlingService.mayClose(other, user(Role.NURSING_HOME_MANAGER)))
                .isFalse();
    }
}
