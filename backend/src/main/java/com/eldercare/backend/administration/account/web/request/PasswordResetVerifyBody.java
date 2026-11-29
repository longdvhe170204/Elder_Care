package com.eldercare.backend.administration.account.web.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Thân {@code POST /auth/password-reset/verify} (002 T105; FR-052a, kiểm mã trước khi nhập mật khẩu mới). */
public record PasswordResetVerifyBody(
        @NotBlank @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        String phoneNumber,

        @NotNull @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        String code) {}
