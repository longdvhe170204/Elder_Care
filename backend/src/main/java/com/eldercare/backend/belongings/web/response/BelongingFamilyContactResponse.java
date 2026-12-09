package com.eldercare.backend.belongings.web.response;

import com.eldercare.backend.belongings.internal.belonging.service.BelongingPeople;
import io.swagger.v3.oas.annotations.media.Schema;

/** Schema {@code BelongingFamilyContact} của api-013 (FR-033, Q-503). */
@Schema(name = "BelongingFamilyContact")
public record BelongingFamilyContactResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long familyMemberId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String fullName,
        String relationship,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean representative,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean primaryContact,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean pickupAllowed) {

    public static BelongingFamilyContactResponse of(BelongingPeople.FamilyContact c) {
        return new BelongingFamilyContactResponse(
                c.familyMemberId(),
                c.fullName(),
                c.relationship(),
                c.representative(),
                c.primaryContact(),
                c.pickupAllowed());
    }
}
