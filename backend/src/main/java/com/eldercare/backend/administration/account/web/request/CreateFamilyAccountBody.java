package com.eldercare.backend.administration.account.web.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record CreateFamilyAccountBody(
        @NotNull @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        Long familyMemberId,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Verification verification) {}
