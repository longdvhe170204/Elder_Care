package com.eldercare.backend.admission.api.dto;

import java.math.BigDecimal;

/** Một dịch vụ trong nội dung hiện hành của hợp đồng (012 FR-046); {@code unitPrice} trống khi chưa ghi giá. */
public record ContractServiceLineView(
        String name,
        String unit,
        BillingPeriod billingPeriod,
        BigDecimal quantity,
        BigDecimal unitPrice,
        boolean inPackage) {}
