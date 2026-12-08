package com.eldercare.backend.belongings.web.response;

import com.eldercare.backend.belongings.internal.belonging.service.BelongingPeople;
import io.swagger.v3.oas.annotations.media.Schema;

/** Schema {@code BelongingCustodian} của api-013 (FR-033, Q-503). */
@Schema(name = "BelongingCustodian")
public record BelongingCustodianResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long staffId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String fullName,
        String position) {

    public static BelongingCustodianResponse of(BelongingPeople.Custodian c) {
        return new BelongingCustodianResponse(c.staffId(), c.fullName(), c.position());
    }
}
