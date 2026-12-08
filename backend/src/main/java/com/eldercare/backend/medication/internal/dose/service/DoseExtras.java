package com.eldercare.backend.medication.internal.dose.service;

import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Phần của liều thêm khi sửa BF-07 (Q-427 → Q-429): dấu Hoãn, người nhận thuốc (Q-490), mức quan trọng của đơn, chỉ số cần đo và
 * đã đo, dấu dùng muộn. Tính khi xem, không là cột của liều tính từ đơn (Q-306).
 */
public record DoseExtras(
        boolean postponed,
        String postponedReason,
        Long receivedBy,
        String receivedByName,
        Instant receivedAt,
        String timeCriticality,
        List<String> requiredMeasurements,
        List<PrescriptionResponse.MeasurementCondition> measurementConditions,
        boolean late,
        List<MeasurementValue> measurements,
        Long resultId) {

    public record MeasurementValue(String code, BigDecimal value) {}

    public static final DoseExtras NONE =
            new DoseExtras(false, null, null, null, null, "NORMAL", List.of(), List.of(), false, List.of(), null);
}
