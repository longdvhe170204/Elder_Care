package com.eldercare.backend.billing.web.request;

import com.eldercare.backend.billing.internal.procurement.service.UrgentItemService;
import io.swagger.v3.oas.annotations.media.Schema;

/** 019 FR-008e: thân {@code UrgentPurchaseItemWrite} của api-019 (Q-464). */
@Schema(name = "UrgentPurchaseItemWrite")
public record UrgentItemWrite(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long departmentId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,

        @Schema(
                requiredMode = Schema.RequiredMode.REQUIRED,
                allowableValues = {"INGREDIENT", "SERVICE", "OTHER"},
                description = "Không có ASSET: tài sản mua mới không mua gấp theo bảng")
        String type,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "1", description = "Hạn mức mỗi lần mua (đồng)")
        Long maxAmount,

        String note) {
    public UrgentItemService.Input input() {
        return new UrgentItemService.Input(departmentId, name, type, maxAmount, note);
    }
}
