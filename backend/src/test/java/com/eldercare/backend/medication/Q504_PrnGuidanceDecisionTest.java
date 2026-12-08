package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.api.events.PrnGuidanceNotice;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberType;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.domain.PrnGuidanceDecision;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.persistence.PrnGuidanceDecisionRepository;
import com.eldercare.backend.medication.internal.prescription.service.PrnGuidanceService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

/** Q-504: người đại diện xác nhận hoặc báo sai hướng dẫn dùng thuốc khi cần; báo sai thì báo viện, không chặn dùng. */
class Q504_PrnGuidanceDecisionTest {

    private static final Instant NOW = Instant.parse("2026-12-08T03:00:00Z");

    @Test
    void disputeNeedsNote_notifiesStaff_oneDecisionPerOrder() {
        PrescriptionRepository prescriptions = mock(PrescriptionRepository.class);
        PrnGuidanceDecisionRepository decisions = mock(PrnGuidanceDecisionRepository.class);
        ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
        PrnGuidanceService svc = new PrnGuidanceService(
                prescriptions,
                decisions,
                mock(MedicationRepository.class),
                new BusinessTime(Clock.fixed(NOW, ZoneOffset.UTC)),
                events);
        Prescription p = mock(Prescription.class);
        when(p.getId()).thenReturn(301L);
        when(p.getResidentId()).thenReturn(100L);
        when(p.getPrescriptionType()).thenReturn(PrescriptionType.PRN);
        when(p.getPrescriberType()).thenReturn(PrescriberType.FAMILY);
        when(prescriptions.findById(301L)).thenReturn(Optional.of(p));
        when(decisions.findByPrescriptionId(301L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> svc.decide(100L, 301L, 5L, false, " "))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).errorCode())
                .isEqualTo("INVALID_VALUE");
        verify(decisions, never()).save(any());

        svc.decide(100L, 301L, 5L, false, "Mẹ tôi chỉ uống nửa viên");
        ArgumentCaptor<PrnGuidanceDecision> saved = ArgumentCaptor.forClass(PrnGuidanceDecision.class);
        verify(decisions).save(saved.capture());
        assertThat(saved.getValue().getDecision()).isEqualTo("DISPUTE");
        ArgumentCaptor<Object> evt = ArgumentCaptor.forClass(Object.class);
        verify(events).publishEvent(evt.capture());
        assertThat(((PrnGuidanceNotice) evt.getValue()).kind()).isEqualTo("DISPUTED");

        when(decisions.findByPrescriptionId(301L)).thenReturn(Optional.of(saved.getValue()));
        assertThatThrownBy(() -> svc.decide(100L, 301L, 5L, true, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).errorCode())
                .isEqualTo("GUIDANCE_DECISION_ALREADY_RECORDED");

        // Đơn của người cao tuổi khác: không tìm thấy
        assertThatThrownBy(() -> svc.decide(999L, 301L, 5L, true, null))
                .isInstanceOf(com.eldercare.backend.common.error.NotFoundException.class);
    }
}
