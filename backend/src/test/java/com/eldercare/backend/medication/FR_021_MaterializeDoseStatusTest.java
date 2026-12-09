package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.dose.domain.DoseStatus;
import com.eldercare.backend.medication.internal.dose.domain.MedicationDose;
import com.eldercare.backend.medication.internal.dose.persistence.DoseResultRepository;
import com.eldercare.backend.medication.internal.dose.persistence.DoseReviewRepository;
import com.eldercare.backend.medication.internal.dose.persistence.MedicationDoseRepository;
import com.eldercare.backend.medication.internal.dose.service.DoseAdministrationService;
import com.eldercare.backend.medication.internal.dose.service.DoseAssigneeResolver;
import com.eldercare.backend.medication.internal.family.service.FamilyMedicationService;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ResidentMedicationLock;
import com.eldercare.backend.medication.internal.schedule.service.AbsenceScheduleContexts;
import com.eldercare.backend.medication.internal.schedule.service.MedicationScheduleCalculator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/** FR-021: vật hóa liều đã quá khung giờ không được chuyển LATE → DUE (job M07 báo lỗi mỗi phút). */
class FR_021_MaterializeDoseStatusTest {

    private static final Instant SCHEDULED = Instant.parse("2026-12-08T01:00:00Z");

    @Test
    void FR_021_materializeAfterWindow_isLateWithDueAt() {
        MedicationDose dose = materialize(SCHEDULED.plus(3, ChronoUnit.HOURS));
        assertThat(dose.getStatus()).isEqualTo(DoseStatus.LATE);
        assertThat(dose.getDueAt()).isEqualTo(dose.getWindowFrom());
    }

    @Test
    void FR_021_materializeInsideWindow_isDue() {
        Instant now = SCHEDULED.plus(5, ChronoUnit.MINUTES);
        MedicationDose dose = materialize(now);
        assertThat(dose.getStatus()).isEqualTo(DoseStatus.DUE);
        assertThat(dose.getDueAt()).isEqualTo(now);
    }

    @Test
    void FR_021_materializeBeforeWindow_isUpcoming() {
        MedicationDose dose = materialize(SCHEDULED.minus(3, ChronoUnit.HOURS));
        assertThat(dose.getStatus()).isEqualTo(DoseStatus.UPCOMING);
    }

    private MedicationDose materialize(Instant now) {
        MedicationDoseRepository doses = mock(MedicationDoseRepository.class);
        PrescriptionRepository prescriptions = mock(PrescriptionRepository.class);
        MedicationScheduleCalculator calculator = mock(MedicationScheduleCalculator.class);
        BusinessTime time = mock(BusinessTime.class);
        when(time.now()).thenReturn(now);
        when(calculator.defaultWindowMinutes()).thenReturn(30);
        when(doses.findByPrescriptionIdAndScheduledTime(10L, SCHEDULED)).thenReturn(Optional.empty());
        when(doses.save(any(MedicationDose.class))).thenAnswer(inv -> inv.getArgument(0));
        Prescription prescription = mock(Prescription.class);
        when(prescription.getId()).thenReturn(10L);
        when(prescription.getResidentId()).thenReturn(201L);
        when(prescription.getMedicationId()).thenReturn(301L);
        when(prescriptions.findById(10L)).thenReturn(Optional.of(prescription));

        DoseAdministrationService service = new DoseAdministrationService(
                doses,
                mock(DoseResultRepository.class),
                mock(DoseReviewRepository.class),
                prescriptions,
                mock(MedicationRepository.class),
                calculator,
                mock(DoseAssigneeResolver.class),
                mock(ResidentMedicationLock.class),
                mock(ApplicationEventPublisher.class),
                time,
                M07TestParameters.defaults(),
                mock(FamilyMedicationService.class),
                mock(AbsenceScheduleContexts.class));
        return service.getOrMaterializeDose(new DoseAdministrationService.ParsedDoseKey(10L, SCHEDULED), now, null);
    }
}
