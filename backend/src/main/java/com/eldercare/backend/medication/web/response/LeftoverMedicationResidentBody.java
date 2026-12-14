package com.eldercare.backend.medication.web.response;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.util.List;

/** api-006 {@code LeftoverMedicationResident} (Q-536): người đã rời viện còn thuốc chưa hoàn trả và người có thể nhận. */
public record LeftoverMedicationResidentBody(
        @Schema(requiredMode = RequiredMode.REQUIRED) Long residentId,
        @Schema(requiredMode = RequiredMode.REQUIRED) String profileCode,
        @Schema(requiredMode = RequiredMode.REQUIRED) String fullName,
        @Schema(requiredMode = RequiredMode.REQUIRED) List<LeftoverRecipient> recipients) {

    public record LeftoverRecipient(
            @Schema(requiredMode = RequiredMode.REQUIRED) Long familyMemberId,
            @Schema(requiredMode = RequiredMode.REQUIRED) String fullName) {}
}
