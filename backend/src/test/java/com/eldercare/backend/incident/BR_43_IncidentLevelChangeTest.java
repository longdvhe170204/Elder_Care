package com.eldercare.backend.incident;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.PermissionBasis;
import com.eldercare.backend.administration.account.api.dto.PermissionResult;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.incident.api.events.CallReminderStopRequested;
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import com.eldercare.backend.incident.internal.incident.domain.IncidentState;
import com.eldercare.backend.incident.internal.incident.persistence.IncidentProgressionStore;
import com.eldercare.backend.incident.internal.incident.persistence.IncidentStore;
import com.eldercare.backend.incident.internal.incident.service.IncidentService;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class BR_43_IncidentLevelChangeTest {
    private final IncidentStore incidents = mock(IncidentStore.class);
    private final PermissionApi permissions = mock(PermissionApi.class);
    private final AuditLogApi audit = mock(AuditLogApi.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final CurrentUser user = mock(CurrentUser.class);
    private final IncidentService service = new IncidentService(
            incidents, permissions, audit, events, mock(BusinessTime.class), mock(IncidentProgressionStore.class));

    @BeforeEach
    void allowedDoctor() {
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        when(permissions.hasPermission(
                        org.mockito.ArgumentMatchers.eq(user),
                        org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any()))
                .thenReturn(PermissionResult.allowed(PermissionBasis.ROLE));
    }

    @Test
    void BR_43_loweringFromCriticalStopsPendingCallReminders() {
        var state = new IncidentState(41, 101L, 7L, "IN_PROGRESS", IncidentLevel.CRITICAL, true, 3);
        when(incidents.lock(41)).thenReturn(Optional.of(state));

        service.changeLevel(null, 41, IncidentLevel.MEDIUM, new Reason("Đã ổn định"), user);

        verify(incidents).changeLevel(41, IncidentLevel.MEDIUM, true, 3);
        verify(events).publishEvent(new CallReminderStopRequested("M05.INCIDENT", 41));
        verify(audit)
                .write(org.mockito.ArgumentMatchers.argThat(
                        entry -> entry.entityType().equals("M05.INCIDENT")
                                && entry.reason().equals("Đã ổn định")
                                && entry.before().get("level").equals("CRITICAL")
                                && entry.after().get("level").equals("MEDIUM")));
    }

    @Test
    void FR_044_onlyDoctorMayLowerCriticalIncident() {
        when(user.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        when(incidents.lock(41))
                .thenReturn(
                        Optional.of(new IncidentState(41, 101L, 7L, "IN_PROGRESS", IncidentLevel.CRITICAL, true, 3)));

        assertThatThrownBy(() -> service.changeLevel(null, 41, IncidentLevel.MEDIUM, new Reason("Đã ổn định"), user))
                .isInstanceOf(PermissionDeniedException.class);

        verify(incidents, never())
                .changeLevel(
                        org.mockito.ArgumentMatchers.anyLong(),
                        org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.anyBoolean(),
                        org.mockito.ArgumentMatchers.anyInt());
        verify(events, never()).publishEvent(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void FR_043_raisingFromLowReEmitsIncidentRecordedForReassessmentOnce() {
        when(incidents.lock(41))
                .thenReturn(Optional.of(new IncidentState(41, 101L, 7L, "NEW", IncidentLevel.LOW, false, 3)));
        when(incidents.currentTypeCode(41)).thenReturn("OTHER_INJURY");

        service.changeLevel(null, 41, IncidentLevel.MEDIUM, new Reason("Nặng hơn"), user);

        verify(events)
                .publishEvent(new com.eldercare.backend.incident.api.events.IncidentRecorded(
                        41, 101L, "OTHER_INJURY", "MEDIUM", true));
    }

    @Test
    void FR_045_onlyNurseFloorManagerDoctorMayChangeLevel() {
        when(incidents.lock(41))
                .thenReturn(Optional.of(new IncidentState(41, 101L, 7L, "NEW", IncidentLevel.LOW, false, 3)));

        for (var role : Set.of(Role.KITCHEN_STAFF, Role.OFFICE_STAFF, Role.CAREGIVER, Role.NURSING_HOME_MANAGER)) {
            when(user.roles()).thenReturn(Set.of(role));
            assertThatThrownBy(() -> service.changeLevel(null, 41, IncidentLevel.CRITICAL, new Reason("Thử"), user))
                    .as(role.name())
                    .isInstanceOf(PermissionDeniedException.class);
        }

        verify(events, never()).publishEvent(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void FR_045_shiftLeadByDutyMayStillChangeLevel() {
        when(user.roles()).thenReturn(Set.of(Role.CAREGIVER));
        when(permissions.hasPermission(
                        org.mockito.ArgumentMatchers.eq(user),
                        org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any()))
                .thenReturn(PermissionResult.allowed(
                        PermissionBasis.duty(com.eldercare.backend.administration.account.api.spi.Duty.values()[0])));
        when(incidents.lock(41))
                .thenReturn(Optional.of(new IncidentState(41, 101L, 7L, "NEW", IncidentLevel.MEDIUM, false, 3)));

        service.changeLevel(null, 41, IncidentLevel.LOW, new Reason("Đã ổn"), user);

        verify(incidents).changeLevel(41, IncidentLevel.LOW, false, 3);
    }
}
