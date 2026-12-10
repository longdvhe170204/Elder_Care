package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.internal.dose.domain.DoseDetailView;
import com.eldercare.backend.medication.internal.dose.domain.DoseStatus;
import com.eldercare.backend.medication.internal.dose.persistence.DoseResultRepository;
import com.eldercare.backend.medication.internal.dose.persistence.MedicationDoseRepository;
import com.eldercare.backend.medication.internal.dose.service.DoseExtras;
import com.eldercare.backend.medication.internal.dose.service.DoseExtrasService;
import com.eldercare.backend.medication.internal.dose.service.DoseViewService.DoseView;
import com.eldercare.backend.medication.internal.governance.service.ActorNames;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionResponse.MeasurementCondition;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.web.response.DoseBodies.DoseBody;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Liều trả ngưỡng chỉ số của đơn để Điều dưỡng thấy khi nhập chỉ số đo trước khi dùng (Q-512, BR-M07-26). */
class Q_512_DoseMeasurementConditionsTest {

    @Test
    void doseCarriesPrescriptionMeasurementConditions() {
        Instant t = Instant.parse("2026-12-08T14:15:00Z");
        Prescription p = mock(Prescription.class);
        when(p.getPreDoseMeasurements()).thenReturn("[\"BLOOD_PRESSURE\"]");
        when(p.getMeasurementConditions())
                .thenReturn(
                        "[{\"metric\":\"BLOOD_PRESSURE\",\"minValue\":100,\"holdInstruction\":\"Tạm giữ, báo Bác sĩ\"}]");
        PrescriptionRepository prescriptions = mock(PrescriptionRepository.class);
        when(prescriptions.findById(18L)).thenReturn(Optional.of(p));
        DoseExtrasService service = new DoseExtrasService(
                mock(MedicationDoseRepository.class),
                mock(DoseResultRepository.class),
                prescriptions,
                new BusinessTime(Clock.fixed(t, ZoneOffset.UTC)),
                mock(ActorNames.class));
        DoseDetailView dose = new DoseDetailView(
                "18-202612082115",
                null,
                18L,
                9104L,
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
                null,
                false);
        DoseView view = new DoseView(dose, "DUE", false, null, false, false, List.of(), null, null, null, false);

        DoseExtras extras = service.of(view);
        DoseBody body = DoseBody.of(view, extras);

        List<MeasurementCondition> expected =
                List.of(new MeasurementCondition("BLOOD_PRESSURE", new BigDecimal("100"), null, "Tạm giữ, báo Bác sĩ"));
        assertThat(body.requiredMeasurements()).containsExactly("BLOOD_PRESSURE");
        assertThat(body.measurementConditions()).usingRecursiveComparison().isEqualTo(expected);
    }
}
