package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.medication.api.dto.MedicationSource;
import com.eldercare.backend.medication.internal.dose.domain.DoseStatus;
import com.eldercare.backend.medication.internal.dose.domain.MedicationDose;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Nhận thuốc của liều (BR-M07-26, Q-490): lưu người nhận, giờ nhận, không đổi trạng thái liều. */
class MedicationDoseReceiptTest {

    private static final Instant SCHEDULED = Instant.parse("2026-11-29T01:00:00Z");

    private static MedicationDose dueDose() {
        return new MedicationDose(
                10L,
                201L,
                301L,
                SCHEDULED,
                SCHEDULED.minusSeconds(1800),
                SCHEDULED.plusSeconds(1800),
                BigDecimal.ONE,
                "tablet",
                MedicationSource.FACILITY,
                false,
                DoseStatus.DUE,
                11L,
                SCHEDULED.minusSeconds(3600));
    }

    @Test
    void receive_storesNurseAndTime() {
        MedicationDose dose = dueDose();
        Instant at = SCHEDULED.minusSeconds(480);

        dose.receive(7L, at);

        assertThat(dose.getReceivedById()).isEqualTo(7L);
        assertThat(dose.getReceivedAt()).isEqualTo(at);
        assertThat(dose.isReceived()).isTrue();
        assertThat(dose.isReceivedBy(7L)).isTrue();
        assertThat(dose.isReceivedBy(8L)).isFalse();
        assertThat(dose.getStatus()).isEqualTo(DoseStatus.DUE);
    }

    @Test
    void returnReceipt_clearsBoth() {
        MedicationDose dose = dueDose();
        dose.receive(7L, SCHEDULED.minusSeconds(480));

        dose.returnReceipt(SCHEDULED.minusSeconds(300));

        assertThat(dose.isReceived()).isFalse();
        assertThat(dose.getReceivedById()).isNull();
        assertThat(dose.getReceivedAt()).isNull();
        assertThat(dose.isReceivedBy(7L)).isFalse();
    }
}
