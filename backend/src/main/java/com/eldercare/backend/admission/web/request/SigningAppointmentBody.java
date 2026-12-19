package com.eldercare.backend.admission.web.request;

import com.eldercare.backend.common.Reason;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/** Hẹn ngày ký phụ lục (api-004 {@code SigningAppointmentInput}; FR-043m, Q-559). */
@Schema(name = "SigningAppointmentInput")
public record SigningAppointmentBody(
        @NotNull @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        LocalDate date,

        @NotNull @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        Reason reason) {}
