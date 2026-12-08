package com.eldercare.backend.medication.web.request;

import com.eldercare.backend.medication.web.request.DoseRequests.ExternalPersonRequest;
import com.eldercare.backend.medication.web.request.DoseRequests.ResultBasis;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

/** api-006 {@code NewPrnAdministration} (FR-024, FR-025, FR-027, BR-M07-04). */
public record NewPrnAdministrationRequest(
        @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
        Instant administeredAt,

        @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull @Positive
        BigDecimal dosage,

        @Schema(requiredMode = RequiredMode.REQUIRED) @NotBlank @Size(max = 2000)
        String reason,

        String adverseReaction,
        String note,
        ResultBasis basis,
        @Valid ExternalPersonRequest reportedBy,
        Boolean recordedAfterDisconnect,

        // Q-504: chỉ số đo trước khi dùng (BR-M07-26)
        java.util.List<DoseRequests.@Valid MeasurementInput> measurements,

        // Q-504: Bác sĩ đã đồng ý cho lần dùng (tại chỗ hoặc qua điện thoại)
        Long agreedDoctorId) {

    public NewPrnAdministrationRequest(
            Instant administeredAt,
            BigDecimal dosage,
            String reason,
            String adverseReaction,
            String note,
            ResultBasis basis,
            ExternalPersonRequest reportedBy,
            Boolean recordedAfterDisconnect) {
        this(
                administeredAt,
                dosage,
                reason,
                adverseReaction,
                note,
                basis,
                reportedBy,
                recordedAfterDisconnect,
                null,
                null);
    }
}
