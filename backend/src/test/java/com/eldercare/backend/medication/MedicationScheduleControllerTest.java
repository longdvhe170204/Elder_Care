package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionBasis;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.PermissionResult;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.internal.dose.domain.DoseDetailView;
import com.eldercare.backend.medication.internal.dose.domain.DoseStatus;
import com.eldercare.backend.medication.internal.dose.service.DoseAdministrationService;
import com.eldercare.backend.medication.internal.dose.service.DoseViewService;
import com.eldercare.backend.medication.internal.schedule.service.MedicationScheduleCalculator;
import com.eldercare.backend.medication.internal.schedule.service.MedicationScheduleService;
import com.eldercare.backend.medication.web.MedicationScheduleController;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

class MedicationScheduleControllerTest {

    @Test
    void CFG_M07_01_roundWithoutRangeUsesConfiguredWindowAroundNow() {
        Instant now = Instant.parse("2026-10-30T08:00:00Z");
        MedicationScheduleService schedules = mock(MedicationScheduleService.class);
        DoseAdministrationService administration = mock(DoseAdministrationService.class);
        DoseViewService doseViews = mock(DoseViewService.class);
        MedicationScheduleCalculator calculator = mock(MedicationScheduleCalculator.class);
        when(calculator.defaultWindowMinutes()).thenReturn(45);
        when(schedules.getMedicationRound(isNull(), any(), any(), any())).thenReturn(List.of());
        when(doseViews.views(List.of())).thenReturn(List.of());

        MedicationScheduleController controller = new MedicationScheduleController(
                schedules,
                administration,
                doseViews,
                mock(com.eldercare.backend.medication.internal.dose.service.DoseExtrasService.class),
                new BusinessTime(Clock.fixed(now, ZoneOffset.UTC)),
                calculator,
                mock(com.eldercare.backend.medication.internal.governance.service.MedicationAccess.class));

        assertThat(controller.getMedicationRound(null, null, null)).isEmpty();

        ArgumentCaptor<Instant> from = ArgumentCaptor.forClass(Instant.class);
        ArgumentCaptor<Instant> to = ArgumentCaptor.forClass(Instant.class);
        verify(schedules).getMedicationRound(isNull(), from.capture(), to.capture(), any());
        assertThat(Duration.between(from.getValue(), now)).isEqualTo(Duration.ofMinutes(45));
        assertThat(Duration.between(now, to.getValue())).isEqualTo(Duration.ofMinutes(45));
    }

    @Test
    void FR_026_nurseWithFamilyGuidancePrescribingStillSeesOnlyOwnAndUnassignedDoses() {
        Instant now = Instant.parse("2026-12-08T14:00:00Z");
        MedicationScheduleService schedules = mock(MedicationScheduleService.class);
        DoseViewService doseViews = mock(DoseViewService.class);
        MedicationScheduleCalculator calculator = mock(MedicationScheduleCalculator.class);
        DoseDetailView own = dose("1-a", 9104L, 9011L);
        DoseDetailView other = dose("2-b", 9105L, 9005L);
        DoseDetailView unassigned = dose("3-c", 9106L, null);
        when(schedules.getMedicationRound(any(), any(), any(), any())).thenReturn(List.of(own, other, unassigned));
        when(doseViews.views(anyList())).thenReturn(List.of());

        CurrentUser nurse = mock(CurrentUser.class);
        when(nurse.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        when(nurse.staffId()).thenReturn(Optional.of(9011L));
        when(nurse.accountId()).thenReturn(17L);
        PermissionApi perms = mock(PermissionApi.class);
        // Điều dưỡng có PRESCRIPTION:PROFESSIONAL (chú thích 4, đơn theo hướng dẫn người nhà) nhưng không phải Bác sĩ.
        when(perms.permissions(nurse))
                .thenReturn(Set.of(
                        new PermissionKey(Function.PRESCRIPTION, Operation.PROFESSIONAL),
                        new PermissionKey(Function.MEDICATION_ADMINISTRATION, Operation.VIEW),
                        new PermissionKey(Function.MEDICATION_ADMINISTRATION, Operation.PROFESSIONAL)));
        when(perms.hasPermission(any(), any(), any())).thenReturn(PermissionResult.allowed(PermissionBasis.ROLE));

        MedicationScheduleController controller = new MedicationScheduleController(
                schedules,
                mock(DoseAdministrationService.class),
                doseViews,
                mock(com.eldercare.backend.medication.internal.dose.service.DoseExtrasService.class),
                new BusinessTime(Clock.fixed(now, ZoneOffset.UTC)),
                calculator,
                new com.eldercare.backend.medication.internal.governance.service.MedicationAccess(
                        provider(perms),
                        provider(nurse),
                        provider(mock(
                                com.eldercare.backend.medication.internal.family.service.LeftoverMedications.class))));

        controller.getMedicationRound(null, now, now.plusSeconds(3600));

        verify(doseViews).views(List.of(own, unassigned));
    }

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> provider(T value) {
        ObjectProvider<T> p = mock(ObjectProvider.class);
        when(p.getObject()).thenReturn(value);
        return p;
    }

    private static DoseDetailView dose(String key, Long residentId, Long nurseId) {
        Instant t = Instant.parse("2026-12-08T14:15:00Z");
        return new DoseDetailView(
                key,
                null,
                1L,
                residentId,
                1L,
                "Amlodipin",
                BigDecimal.ONE,
                "viên",
                "Uống",
                null,
                false,
                t,
                t.minusSeconds(1800),
                t.plusSeconds(1800),
                DoseStatus.DUE,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                false,
                false,
                nurseId,
                false);
    }
}
