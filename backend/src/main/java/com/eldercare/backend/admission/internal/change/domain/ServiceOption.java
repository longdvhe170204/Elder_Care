package com.eldercare.backend.admission.internal.change.domain;

import com.eldercare.backend.admission.api.dto.BillingPeriod;
import java.math.BigDecimal;

/** Dịch vụ người đại diện đề nghị thêm được qua cổng (Q-550): đăng ký được, chưa có trong hợp đồng, kèm đơn giá hiện hành. */
public record ServiceOption(
        long serviceId, String name, String unit, BigDecimal unitPrice, BillingPeriod billingPeriod) {}
