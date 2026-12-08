package com.eldercare.backend.medication.internal.dose.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Tóm tắt một đơn dùng khi cần Hiệu lực cho danh sách cả tầng (Q-504). */
public record PrnOrderSummary(
        Long prescriptionId,
        Long residentId,
        Long floorAreaId,
        Long medicationId,
        BigDecimal dosage,
        String dosageUnit,
        String indication,
        int usesIn24h,
        Integer maxDosesPer24h,
        Instant lastAdministeredAt,
        boolean canAdministerNow,
        Instant earliestNextAllowedTime,
        boolean medicationAvailable,
        boolean requiresDoctorAgreement,
        List<Long> administrationIdsIn24h) {}
