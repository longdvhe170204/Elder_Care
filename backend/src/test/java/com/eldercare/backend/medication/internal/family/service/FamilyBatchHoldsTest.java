package com.eldercare.backend.medication.internal.family.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.medication.api.events.FamilyMedicationBatchExpiring;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatch;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatchStatus;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationPrescription;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationBatchRepository;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationPrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

/** Bảng trạng thái thuốc gia đình gửi (lệnh của hệ thống, bộ lập lịch) và nhắc lô sắp hết hạn dùng (Q-560). */
class FamilyBatchHoldsTest {

    private static final Instant NOW = Instant.parse("2026-12-18T01:00:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 18);

    private final FamilyMedicationBatchRepository batches = mock(FamilyMedicationBatchRepository.class);
    private final FamilyMedicationPrescriptionRepository links = mock(FamilyMedicationPrescriptionRepository.class);
    private final PrescriptionRepository prescriptions = mock(PrescriptionRepository.class);
    private final MedicationRepository medications = mock(MedicationRepository.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final FamilyBatchHolds holds = new FamilyBatchHolds(batches, links, prescriptions, medications, events);

    private FamilyMedicationBatch batch(long id, FamilyMedicationBatchStatus status, LocalDate expiry) {
        FamilyMedicationBatch b = mock(FamilyMedicationBatch.class);
        when(b.getId()).thenReturn(id);
        when(b.getResidentId()).thenReturn(7L);
        when(b.getStatus()).thenReturn(status);
        when(b.getExpiryDate()).thenReturn(expiry);
        when(b.getCustomName()).thenReturn("Amlodipin 5 mg");
        when(batches.findById(id)).thenReturn(Optional.of(b));
        return b;
    }

    private FamilyMedicationPrescription link(long batchId, long prescriptionId) {
        FamilyMedicationPrescription l = mock(FamilyMedicationPrescription.class);
        when(l.getBatchId()).thenReturn(batchId);
        when(l.getPrescriptionId()).thenReturn(prescriptionId);
        return l;
    }

    private void prescription(long id, PrescriptionStatus status) {
        Prescription p = mock(Prescription.class);
        when(p.getStatus()).thenReturn(status);
        when(prescriptions.findById(id)).thenReturn(Optional.of(p));
    }

    @Test
    void prescriptionEnded_inUseBatchWithoutOtherOpenPrescription_becomesHoldOnly() {
        FamilyMedicationBatch b = batch(1, FamilyMedicationBatchStatus.IN_USE, TODAY.plusDays(30));
        FamilyMedicationPrescription l = link(1, 10);
        when(links.findByPrescriptionIdAndBoundToIsNull(10L)).thenReturn(List.of(l));
        when(links.findByBatchIdAndBoundToIsNull(1L)).thenReturn(List.of(l));

        holds.prescriptionEnded(10, NOW);

        verify(b).markHoldOnly(FamilyBatchHolds.PRESCRIPTION_ENDED, NOW);
        verify(batches).save(b);
    }

    @Test
    void prescriptionEnded_batchStillUsedByAnotherOpenPrescription_staysInUse() {
        FamilyMedicationBatch b = batch(1, FamilyMedicationBatchStatus.IN_USE, TODAY.plusDays(30));
        FamilyMedicationPrescription ended = link(1, 10);
        when(links.findByPrescriptionIdAndBoundToIsNull(10L)).thenReturn(List.of(ended));
        FamilyMedicationPrescription other = link(1, 11);
        when(links.findByBatchIdAndBoundToIsNull(1L)).thenReturn(List.of(ended, other));
        prescription(11, PrescriptionStatus.ACTIVE);

        holds.prescriptionEnded(10, NOW);

        verify(b, never()).markHoldOnly(any(), any());
    }

    @Test
    void prescriptionEnded_otherPrescriptionAlsoEnded_becomesHoldOnly() {
        FamilyMedicationBatch b = batch(1, FamilyMedicationBatchStatus.IN_USE, TODAY.plusDays(30));
        FamilyMedicationPrescription ended = link(1, 10);
        when(links.findByPrescriptionIdAndBoundToIsNull(10L)).thenReturn(List.of(ended));
        FamilyMedicationPrescription other = link(1, 11);
        when(links.findByBatchIdAndBoundToIsNull(1L)).thenReturn(List.of(ended, other));
        prescription(11, PrescriptionStatus.EXPIRED);

        holds.prescriptionEnded(10, NOW);

        verify(b).markHoldOnly(FamilyBatchHolds.PRESCRIPTION_ENDED, NOW);
    }

    @Test
    void prescriptionEnded_batchNotInUse_untouched() {
        FamilyMedicationBatch b = batch(1, FamilyMedicationBatchStatus.HOLD_ONLY, TODAY.plusDays(30));
        FamilyMedicationPrescription l = link(1, 10);
        when(links.findByPrescriptionIdAndBoundToIsNull(10L)).thenReturn(List.of(l));

        holds.prescriptionEnded(10, NOW);

        verify(b, never()).markHoldOnly(any(), any());
    }

    @Test
    void daily_inUseBatchPastExpiry_becomesHoldOnly_noReminder() {
        FamilyMedicationBatch b = batch(1, FamilyMedicationBatchStatus.IN_USE, TODAY.minusDays(1));
        when(batches.findByStatusInAndExpiryDateLessThanEqual(anyList(), any())).thenReturn(List.of(b));

        holds.daily(TODAY, 3, NOW);

        verify(b).markHoldOnly(FamilyBatchHolds.EXPIRED, NOW);
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void daily_Q560_batchExpiringWithinWarnDays_remindsAssignedNurse() {
        FamilyMedicationBatch b = batch(2, FamilyMedicationBatchStatus.HOLD_ONLY, TODAY.plusDays(3));
        when(batches.findByStatusInAndExpiryDateLessThanEqual(anyList(), any())).thenReturn(List.of(b));

        holds.daily(TODAY, 3, NOW);

        verify(batches).findByStatusInAndExpiryDateLessThanEqual(anyList(), eq(TODAY.plusDays(3)));
        ArgumentCaptor<Object> sent = ArgumentCaptor.forClass(Object.class);
        verify(events).publishEvent(sent.capture());
        var event = (FamilyMedicationBatchExpiring) sent.getValue();
        assertThat(event.batchId()).isEqualTo(2);
        assertThat(event.expiryDate()).isEqualTo(TODAY.plusDays(3));
        var request = event.notificationRequests().getFirst();
        assertThat(request.eventKey()).isEqualTo("FAMILY_MEDICATION_BATCH_EXPIRING:2");
        assertThat(request.content().getFirst().content())
                .contains("Amlodipin 5 mg")
                .contains("21/12/2026");
        verify(b, never()).markHoldOnly(any(), any());
    }
}
