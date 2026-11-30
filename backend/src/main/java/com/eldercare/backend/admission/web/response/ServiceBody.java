package com.eldercare.backend.admission.web.response;

import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.api.dto.ServiceType;
import com.eldercare.backend.admission.internal.servicecatalog.domain.PriceVersion;
import com.eldercare.backend.admission.internal.servicecatalog.domain.ServiceRecord;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/**
 * Dịch vụ trong danh mục (contracts/api-004.yaml, schema {@code Service}; FR-034). {@code version} cũng là ETag của lệnh
 * sửa, ngừng hiệu lực.
 */
@Schema(
        name = "Service",
        requiredProperties = {"type", "name", "unit", "billingPeriod"})
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ServiceBody(
        long id,
        ServiceType type,
        String name,
        String unit,
        BillingPeriod billingPeriod,
        CareLevel careLevelCode,
        Long roomTypeId,
        Long medicationId,
        String includedTasks,
        String status,
        long version,
        Long currentUnitPrice,
        LocalDate currentPriceFrom) {
    public static ServiceBody of(ServiceRecord service) {
        return of(service, null);
    }

    /** {@code price}: phiên bản đơn giá hiệu lực hôm nay, rỗng khi chưa có (FR-034, bổ sung 2026-11-29). */
    public static ServiceBody of(ServiceRecord service, PriceVersion price) {
        return new ServiceBody(
                service.id(),
                service.type(),
                service.name(),
                service.unit(),
                service.billingPeriod(),
                service.careLevel(),
                service.roomTypeId(),
                service.medicationId(),
                service.includedTasks(),
                service.active() ? "ACTIVE" : "INACTIVE",
                service.version(),
                price == null ? null : price.unitPrice().longValueExact(),
                price == null ? null : price.effectiveFrom());
    }
}
