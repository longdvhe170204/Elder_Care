package com.eldercare.backend.billing.internal.item.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Khoản nhập tay (FR-021) đã kiểm, kèm bảng đích. {@code priceBasis}: căn cứ đơn giá của khoản phạt theo phần trăm tiền
 * cọc (FR-021b), {@code null} với khoản nhập tay thường.
 */
public record ManualCost(
        long residentId,
        long statementId,
        long periodId,
        String description,
        LocalDate incurredOn,
        BigDecimal quantity,
        String unit,
        long unitPrice,
        BigDecimal amount,
        String reason,
        List<Long> fileIds,
        Map<String, Object> priceBasis) {}
