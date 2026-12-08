package com.eldercare.backend.incident.internal.alert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.ScopeApi;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.incident.api.spi.AlertStaffPort;
import com.eldercare.backend.incident.internal.alert.domain.AlertRecord;
import com.eldercare.backend.incident.internal.alert.persistence.AlertStore;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Nhân viên chăm sóc chỉ thấy cảnh báo của người được phân công; cảnh báo nút bấm thì cả ca trực của tầng. */
class FR_036_CaregiverAlertGuardTest {
    private static final Instant NOW = Instant.parse("2026-12-08T03:00:00Z");

    private final AlertStore alerts = mock(AlertStore.class);
    private final ScopeApi scopes = mock(ScopeApi.class);
    private final BusinessTime time = mock(BusinessTime.class);
    private final AlertStaffPort staff = mock(AlertStaffPort.class);
    private final CurrentUser user = mock(CurrentUser.class);
    private final CaregiverAlertGuard guard = new CaregiverAlertGuard(alerts, scopes, time, staff);

    @BeforeEach
    void caregiver() {
        when(time.now()).thenReturn(NOW);
        when(user.accountId()).thenReturn(900L);
        when(user.staffId()).thenReturn(Optional.of(9012L));
        when(user.roles()).thenReturn(Set.of(Role.CAREGIVER));
        when(alerts.extraFloor(12L)).thenReturn(Optional.empty());
    }

    private static AlertRecord alert(String type, Long floor) {
        var alert = mock(AlertRecord.class);
        when(alert.id()).thenReturn(12L);
        when(alert.type()).thenReturn(type);
        when(alert.residentId()).thenReturn(9109L);
        when(alert.floorAreaId()).thenReturn(floor);
        return alert;
    }

    @Test
    void FR_036_caregiverSeesCareReminderOnlyOfAssignedResident() {
        when(staff.floorDuringShift(9012L, NOW)).thenReturn(Optional.of(9002L));
        var water = alert("LOW_WATER_INTAKE", 9002L);
        assertThat(guard.allows(water, user)).isFalse();

        when(scopes.inScope(eq(user), any())).thenReturn(true);
        assertThat(guard.allows(water, user)).isTrue();
    }

    @Test
    void FR_036_caregiverOnShiftOfTheFloorSeesPressedAlerts_otherFloorAndOffShiftDoNot() {
        var sos = alert("RESIDENT_HELP_REQUEST", 9002L);
        when(staff.floorDuringShift(9012L, NOW)).thenReturn(Optional.of(9002L));
        assertThat(guard.allows(sos, user)).isTrue();

        when(staff.floorDuringShift(9012L, NOW)).thenReturn(Optional.of(9001L));
        assertThat(guard.allows(sos, user)).isFalse();
        when(alerts.extraFloor(12L)).thenReturn(Optional.of(9001L));
        assertThat(guard.allows(sos, user)).isTrue();

        when(staff.floorDuringShift(9012L, NOW)).thenReturn(Optional.empty());
        assertThat(guard.allows(sos, user)).isFalse();
    }

    @Test
    void FR_036_otherRolesAreNotNarrowed() {
        when(user.roles()).thenReturn(Set.of(Role.CAREGIVER, Role.NURSING_STAFF));
        assertThat(guard.allows(alert("LOW_WATER_INTAKE", 9002L), user)).isTrue();
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        assertThat(guard.allows(alert("LOW_WATER_INTAKE", 9002L), user)).isTrue();
    }
}
