package com.eldercare.backend.medication.internal.dose.service;

import com.eldercare.backend.medication.api.dto.DoseMeasurement;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Chỉ số đo trước khi dùng (BR-M07-26), dùng chung cho liều định kỳ và lần dùng khi cần: đơn ghi chỉ số cần đo để nhắc;
 * lần ghi lưu chỉ số đã đo, không bắt buộc đủ (Q-514). Hệ thống không quyết định dùng hay không theo giá trị.
 */
final class PreDoseMeasurements {

    private static final ObjectMapper JSON = new ObjectMapper();

    private PreDoseMeasurements() {}

    /** Chỉ số đã đo (Q-514: không bắt buộc đủ theo đơn); trả JSON để lưu cùng lần ghi, null khi không có giá trị nào. */
    static String collect(List<DoseMeasurement> given) {
        Map<String, BigDecimal> byCode = new LinkedHashMap<>();
        if (given != null) {
            for (DoseMeasurement m : given) {
                if (m != null && m.code() != null && !m.code().isBlank() && m.value() != null) {
                    byCode.put(m.code().trim(), m.value());
                }
            }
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
