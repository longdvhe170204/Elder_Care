package com.eldercare.backend.administration.account.web.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Thân {@code POST /family-accounts} (FR-050 → FR-052). {@code verification} không bắt buộc (chủ dự án 2026-12-01). */
public record CreateFamilyAccountBody(
        @NotNull @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        Long familyMemberId,

        Verification verification) {}
