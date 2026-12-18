package com.eldercare.backend.admission.web.response;

import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.internal.change.domain.ServiceOption;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

/** Dịch vụ người đại diện đề nghị thêm được (api-004 {@code ServiceOption}; Q-550); {@code unitPrice} rỗng khi chưa có đơn giá. */
@Schema(name = "ServiceOption")
public record ServiceOptionBody(
        long serviceId, String name, String unit, BigDecimal unitPrice, BillingPeriod billingPeriod) {

    public static ServiceOptionBody of(ServiceOption option) {
        return new ServiceOptionBody(
                option.serviceId(), option.name(), option.unit(), option.unitPrice(), option.billingPeriod());
    }
}
