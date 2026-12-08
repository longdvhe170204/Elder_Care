package com.eldercare.backend.medication.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Hướng dẫn dùng thuốc khi cần viện đã ghi theo lời gia đình, kèm ý kiến của người đại diện (Q-504). decision trống khi
 * chưa có ý kiến; AGREE hoặc DISPUTE.
 */
public record PrnGuidanceView(
        long prescriptionId,
        String medicationName,
        BigDecimal dosage,
        String dosageUnit,
        String indication,
        Integer minIntervalMinutes,
        Integer maxDosesPer24h,
        String guidedBy,
        LocalDate guidedOn,
        String status,
        String decision,
        Instant decidedAt,
        String decisionNote) {}
