package com.eldercare.backend.administration.account.web.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Thân {@code POST /resident-accounts} (FR-067). {@code consent} không bắt buộc (chủ dự án 2026-12-01). */
public record CreateResidentAccountBody(
        @NotNull @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        Long residentId,

        UnlockResidentBody.ResidentConsent consent) {}
