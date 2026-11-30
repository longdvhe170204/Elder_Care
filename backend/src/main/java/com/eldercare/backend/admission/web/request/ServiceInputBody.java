package com.eldercare.backend.admission.web.request;

import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.api.dto.ServiceType;
import com.eldercare.backend.admission.internal.servicecatalog.service.ServiceCatalogService;
import com.eldercare.backend.resident.api.dto.CareLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Thân tạo, sửa dịch vụ (contracts/api-004.yaml, schema {@code ServiceInput}; FR-034). */
@Schema(name = "ServiceInput")
public record ServiceInputBody(
        @NotNull @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        ServiceType type,

        @NotBlank @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        String name,

        @NotBlank @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        String unit,

        @NotNull @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        BillingPeriod billingPeriod,

        CareLevel careLevelCode,
        Long roomTypeId,
        Long medicationId,

        @Size(max = 2000) @Schema(description = "Danh sách việc của mức, mỗi dòng một việc; chỉ với type CARE (Q-469)")
        String includedTasks) {

    public ServiceCatalogService.Input toInput() {
        return new ServiceCatalogService.Input(
                type, name, unit, billingPeriod, careLevelCode, roomTypeId, medicationId, includedTasks);
    }
}
