package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.internal.dose.domain.PrnAdministration;
import com.eldercare.backend.medication.internal.dose.domain.PrnDoctorConfirmation;
import com.eldercare.backend.medication.internal.dose.persistence.PrnAdministrationRepository;
import com.eldercare.backend.medication.internal.dose.persistence.PrnDoctorConfirmationRepository;
import com.eldercare.backend.medication.internal.dose.service.PrnDoctorConfirmationService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Q-512: Bác sĩ đã đồng ý xác nhận lại lần dùng thuốc khi cần, mỗi lần dùng một lần. */
class Q512_PrnDoctorConfirmationTest {

    private static final Instant NOW = Instant.parse("2026-12-08T03:00:00Z");

    @Test
    void onlyAgreedDoctorConfirmsOnce() {
        PrnAdministrationRepository administrations = mock(PrnAdministrationRepository.class);
        PrnDoctorConfirmationRepository confirmations = mock(PrnDoctorConfirmationRepository.class);
        PrnDoctorConfirmationService svc = new PrnDoctorConfirmationService(
                administrations, confirmations, new BusinessTime(Clock.fixed(NOW, ZoneOffset.UTC)));
        PrnAdministration a = new PrnAdministration(
                301L, 100L, NOW, BigDecimal.ONE, "viên", "Sốt", 1L, null, false, null, null, null, false, NOW);
        a.recordDoctorAgreement(77L, "ORDER_REQUIRES");
        when(administrations.findById(9L)).thenReturn(Optional.of(a));
        when(confirmations.findByDoseResultId(9L)).thenReturn(Optional.empty());
        when(confirmations.save(any(PrnDoctorConfirmation.class))).thenAnswer(inv -> inv.getArgument(0));

        // Bác sĩ khác không xác nhận thay
        assertThatThrownBy(() -> svc.confirm(301L, 9L, null, 78L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).errorCode())
                .isEqualTo("NOT_AGREED_DOCTOR");

        PrnDoctorConfirmation c = svc.confirm(301L, 9L, "  Đã xem nhiệt độ  ", 77L);
        assertThat(c.getDoctorId()).isEqualTo(77L);
        assertThat(c.getNote()).isEqualTo("Đã xem nhiệt độ");
        assertThat(c.getConfirmedAt()).isEqualTo(NOW);

        when(confirmations.findByDoseResultId(9L)).thenReturn(Optional.of(c));
        assertThatThrownBy(() -> svc.confirm(301L, 9L, null, 77L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).errorCode())
                .isEqualTo("DOCTOR_CONFIRMATION_ALREADY_RECORDED");
    }
}
