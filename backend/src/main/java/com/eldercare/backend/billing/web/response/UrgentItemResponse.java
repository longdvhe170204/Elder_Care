package com.eldercare.backend.billing.web.response;

import com.eldercare.backend.billing.internal.procurement.domain.UrgentItem;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 019 FR-008e: phản hồi {@code UrgentPurchaseItem} của api-019 (Q-469). */
@Schema(name = "UrgentPurchaseItem")
public record UrgentItemResponse(
        Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long departmentId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,

        @Schema(
                requiredMode = Schema.RequiredMode.REQUIRED,
                allowableValues = {"INGREDIENT", "SERVICE", "OTHER"})
        String type,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long maxAmount,
        String note,
        @Schema(allowableValues = {"ACTIVE", "INACTIVE"}) String status,

        @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Phiên bản cho If-Match của PUT")
        Integer version,

        @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "update, deactivate, activate; chỉ để hiện nút")
        List<String> allowedCommands) {
    public static UrgentItemResponse of(UrgentItem item, List<String> allowedCommands) {
        return new UrgentItemResponse(
                item.id(),
                item.departmentId(),
                item.name(),
                item.type().name(),
                item.maxAmount(),
                item.note(),
                item.status().name(),
                item.version(),
                allowedCommands);
    }
}
