package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.api.events.PrnProlongedUse;
import com.eldercare.backend.medication.internal.dose.domain.PrnAdministration;
import com.eldercare.backend.medication.internal.dose.persistence.PrnAdministrationRepository;
import com.eldercare.backend.medication.internal.dose.persistence.PrnEffectivenessRepository;
import com.eldercare.backend.medication.internal.dose.service.PrnEffectivenessService;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.schedule.persistence.M07JobRunStore;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

/** Q-512, CFG-M07-13: dùng cùng một đơn khi cần liên tiếp 3 ngày thì báo Bác sĩ trực, người thân đề nghị đi khám. */
class Q512_PrnProlongedUseTest {

    // 10:00 giờ Việt Nam ngày 2026-12-08
    private static final Instant NOW = Instant.parse("2026-12-08T03:00:00Z");

    private static PrnAdministration use(String at) {
        return new PrnAdministration(
                301L,
                100L,
                Instant.parse(at),
                BigDecimal.ONE,
                "viên",
                "Đau",
                1L,
                null,
                false,
                null,
                null,
                null,
                false,
                Instant.parse(at));
    }

    private static PrnEffectivenessService service(
            List<PrnAdministration> uses, ApplicationEventPublisher events, M07JobRunStore jobs) {
        PrnAdministrationRepository prn = mock(PrnAdministrationRepository.class);
        PrescriptionRepository prescriptions = mock(PrescriptionRepository.class);
        Prescription p = mock(Prescription.class);
        when(p.getId()).thenReturn(301L);
        when(p.getResidentId()).thenReturn(100L);
        when(p.getPrescriptionType()).thenReturn(PrescriptionType.PRN);
        when(prescriptions.findByStatus(PrescriptionStatus.ACTIVE)).thenReturn(List.of(p));
        when(prn.findInWindow(any(), any())).thenReturn(uses);
        return new PrnEffectivenessService(
                prn,
                mock(PrnEffectivenessRepository.class),
                prescriptions,
                jobs,
                M07TestParameters.defaults(),
                new BusinessTime(Clock.fixed(NOW, ZoneOffset.UTC)),
                events);
    }

    @Test
    void threeConsecutiveDaysWarnsOncePerDay_gapDoesNot() {
        ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
        M07JobRunStore jobs = mock(M07JobRunStore.class);
        // Ngày 06, 07, 08 (giờ Việt Nam) đều có lần dùng
        service(
                        List.of(use("2026-12-08T01:00:00Z"), use("2026-12-07T14:00:00Z"), use("2026-12-05T18:00:00Z")),
                        events,
                        jobs)
                .warnProlongedUse(NOW);
        ArgumentCaptor<Object> evt = ArgumentCaptor.forClass(Object.class);
        verify(events).publishEvent(evt.capture());
        assertThat(evt.getValue()).isInstanceOf(PrnProlongedUse.class);
        assertThat(((PrnProlongedUse) evt.getValue()).days()).isEqualTo(3);
        verify(jobs).recordCompletion(eq("PRN_PROLONGED_USE"), eq("301:2026-12-08"), any());

        // Thiếu ngày 07: không báo
        ApplicationEventPublisher quiet = mock(ApplicationEventPublisher.class);
        service(List.of(use("2026-12-08T01:00:00Z"), use("2026-12-05T18:00:00Z")), quiet, mock(M07JobRunStore.class))
                .warnProlongedUse(NOW);
        verify(quiet, never()).publishEvent(any());
    }
}
