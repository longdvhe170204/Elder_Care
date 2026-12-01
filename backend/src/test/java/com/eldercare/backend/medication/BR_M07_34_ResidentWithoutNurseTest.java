package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.medication.api.dto.MedicationSource;
import com.eldercare.backend.medication.api.dto.NursingShiftView;
import com.eldercare.backend.medication.api.events.MedicationAlertRequestedEvent;
import com.eldercare.backend.medication.api.spi.NursingShiftPort;
import com.eldercare.backend.medication.api.spi.ShiftNursePort;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.dose.domain.DoseStatus;
import com.eldercare.backend.medication.internal.dose.service.TemporaryNurseAssignmentService;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.schedule.persistence.M07JobRunStore;
import com.eldercare.backend.medication.internal.schedule.service.AbsenceScheduleContexts;
import com.eldercare.backend.medication.internal.schedule.service.CalculatedDoseSlot;
import com.eldercare.backend.medication.internal.schedule.service.MedicationScheduleCalculator;
import com.eldercare.backend.medication.internal.schedule.service.ResidentWithoutNurseWarning;
import com.eldercare.backend.roombedallocation.api.ResidentLocationApi;
import com.eldercare.backend.roombedallocation.api.dto.LocationView;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

/** BR-M07-34 (Q-489, CFG-M07-12): cảnh báo khi người cao tuổi chưa có Điều dưỡng phụ trách mà sắp tới giờ thuốc. */
class BR_M07_34_ResidentWithoutNurseTest {

    private static final Instant NOW = Instant.parse("2026-11-30T00:00:00Z");

    private ShiftNursePort assignments;
    private TemporaryNurseAssignmentService tempNurses;
    private MedicationScheduleCalculator schedules;
    private M07JobRunStore runs;
    private ApplicationEventPublisher events;
    private ResidentWithoutNurseWarning warning;

    @BeforeEach
    void setUp() {
        Prescription prescription = mock(Prescription.class);
        when(prescription.getResidentId()).thenReturn(201L);
        when(prescription.getMedicationId()).thenReturn(301L);
        when(prescription.getPrescriptionType()).thenReturn(PrescriptionType.PERIODIC);
        PrescriptionRepository prescriptions = mock(PrescriptionRepository.class);
        when(prescriptions.findByStatus(any())).thenReturn(List.of(prescription));
        ResidentLocationApi locations = mock(ResidentLocationApi.class);
        when(locations.at(201L, NOW))
                .thenReturn(Optional.of(new LocationView(11L, "Floor 1", 11L, "Floor 1", 21L, "Room", 31L, "B1")));
        NursingShiftPort shifts = mock(NursingShiftPort.class);
        when(shifts.shiftAt(11L, NOW))
                .thenReturn(Optional.of(new NursingShiftView(91L, 11L, NOW, NOW.plusSeconds(8 * 3600))));
        assignments = mock(ShiftNursePort.class);
        when(assignments.assignedNurse(201L, NOW)).thenReturn(Optional.empty());
        tempNurses = mock(TemporaryNurseAssignmentService.class);
        schedules = mock(MedicationScheduleCalculator.class);
        // Liều lúc 00:20, trong CFG-M07-12 (30 phút)
        when(schedules.calculate(eq(prescription), any(), eq(NOW), eq(NOW.plusSeconds(1800)), eq(NOW), any()))
                .thenReturn(List.of(slot(NOW.plusSeconds(1200))));
        runs = mock(M07JobRunStore.class);
        when(runs.isCompleted("RESIDENT_WITHOUT_NURSE", "201:91")).thenReturn(false, true);
        events = mock(ApplicationEventPublisher.class);
        warning = new ResidentWithoutNurseWarning(
                prescriptions,
                mock(MedicationRepository.class),
                schedules,
                mock(AbsenceScheduleContexts.class),
                locations,
                shifts,
                assignments,
                tempNurses,
                runs,
                M07TestParameters.defaults(),
                events);
    }

    @Test
    void warnsMediumOncePerResidentPerShift() {
        warning.run(NOW);
        warning.run(NOW);

        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(events, times(1)).publishEvent(event.capture());
        assertThat(event.getValue()).isInstanceOfSatisfying(MedicationAlertRequestedEvent.class, alert -> {
            assertThat(alert.alertType()).isEqualTo("CHUA_PHAN_CONG_DIEU_DUONG");
            assertThat(alert.alertLevel()).isEqualTo("TRUNG_BINH");
            assertThat(alert.residentId()).isEqualTo(201L);
            assertThat(alert.deduplicationKey()).isEqualTo("CHUA_PHAN_CONG_DIEU_DUONG:201:91");
        });
        verify(runs).recordCompletion("RESIDENT_WITHOUT_NURSE", "201:91", "COMPLETED");
    }

    @Test
    void doesNotWarnWhenResidentHasAssignedNurse() {
        when(assignments.assignedNurse(201L, NOW)).thenReturn(Optional.of(55L));

        warning.run(NOW);

        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void doesNotWarnWhenFloorHasTemporaryNurse() {
        when(tempNurses.hasActive(11L, NOW)).thenReturn(true);

        warning.run(NOW);

        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void doesNotWarnWhenNoDoseInsideLeadTime() {
        when(schedules.calculate(any(), any(), any(), any(), any(), any())).thenReturn(List.of());

        warning.run(NOW);

        verify(events, never()).publishEvent(any(Object.class));
    }

    private static CalculatedDoseSlot slot(Instant scheduled) {
        return new CalculatedDoseSlot(
                "10-1",
                10L,
                201L,
                301L,
                "Medication",
                BigDecimal.ONE,
                "tablet",
                "Oral",
                MedicationSource.FAMILY_SENT,
                false,
                scheduled,
                scheduled.minusSeconds(1800),
                scheduled.plusSeconds(1800),
                DoseStatus.UPCOMING,
                null,
                false,
                null);
    }
}
