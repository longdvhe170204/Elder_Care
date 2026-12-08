package com.eldercare.backend.medication.internal.dose.service;

import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.medication.api.dto.DoseMeasurement;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Chỉ số đo trước khi dùng (BR-M07-26), dùng chung cho liều định kỳ và lần dùng khi cần (Q-504): đơn yêu cầu chỉ số nào
 * thì lần ghi phải có đủ; hệ thống không quyết định dùng hay không theo giá trị.
 */
final class PreDoseMeasurements {

    private static final ObjectMapper JSON = new ObjectMapper();

    private PreDoseMeasurements() {}

    /** Kiểm đủ chỉ số đơn yêu cầu; trả JSON để lưu cùng lần ghi, null khi không có giá trị nào. */
    static String require(Prescription prescription, List<DoseMeasurement> given) {
        List<String> required = prescription == null
                ? List.of()
                : PrescriptionResponse.parseMeasurements(prescription.getPreDoseMeasurements());
        Map<String, BigDecimal> byCode = new LinkedHashMap<>();
        if (given != null) {
            for (DoseMeasurement m : given) {
                if (m != null && m.code() != null && !m.code().isBlank() && m.value() != null) {
                    byCode.put(m.code().trim(), m.value());
                }
            }
        }
        List<UnmetCondition> missing = required.stream()
                .filter(code -> !byCode.containsKey(code))
                .map(code -> new UnmetCondition(
                        "MEASUREMENT_REQUIRED", "Đơn yêu cầu đo " + code + " trước khi dùng (BR-M07-26)"))
                .toList();
        if (!missing.isEmpty()) {
            throw new ConditionNotMetException(missing);
        }
        if (byCode.isEmpty()) {
            return null;
        }
        try {
            return JSON.writeValueAsString(byCode.entrySet().stream()
                    .map(e -> new DoseMeasurement(e.getKey(), e.getValue()))
                    .toList());
        } catch (Exception e) {
            return null;
        }
    }

    static List<DoseMeasurement> parse(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return JSON.readValue(json, new TypeReference<List<DoseMeasurement>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
