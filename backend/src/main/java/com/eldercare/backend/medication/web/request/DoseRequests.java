package com.eldercare.backend.medication.web.request;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Thân lệnh trên liều của api-006 ({@code DoseResult}, kết quả xem lại; FR-021 → FR-029). */
public final class DoseRequests {

    private DoseRequests() {}

    /** api-006 {@code ExternalPerson}: người báo lại, người nhận, người giao ngoài hệ thống. */
    public record ExternalPersonRequest(PersonType type, Long id, String fullName, String relationship) {}

    public enum PersonType {
        STAFF,
        FAMILY_MEMBER,
        FREE
    }

    public enum ResultBasis {
        REGULAR,
        LEAVE_MEDICATION,
        REPORTED_BY_OTHERS
    }

    /** api-006 {@code DoseResult}: Đã dùng, Từ chối, Không thực hiện. */
    public record DoseResultRequest(
            Instant administeredAt,
            ResultBasis basis,
            @Valid ExternalPersonRequest reportedBy,
            String adverseReaction,
            @Size(min = 1, max = 2000) String reason,
            String note,
            Boolean recordedAfterDisconnect,
            java.util.List<@Valid MeasurementInput> measurements,

            @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Đã dùng muộn (BR-M07-26); chỉ ở phản hồi")
            Boolean late,

            @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Mã kết quả liều; chỉ ở phản hồi")
            Long id) {}

    /** Chỉ số đo trước khi dùng (BR-M07-26): mã trong danh mục chỉ số và giá trị. */
    public record MeasurementInput(
            @Schema(requiredMode = RequiredMode.REQUIRED) @jakarta.validation.constraints.NotBlank
            String code,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            java.math.BigDecimal value) {}

    public enum ReviewResult {
        ACCEPTED,
        REQUIRES_CORRECTION
    }

    /** Kết quả xem lại bản ghi ghi sau mất kết nối (FR-029). */
    public record DoseReviewResultRequest(
            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            ReviewResult result,

            String note) {}

    public enum HandoffOutcome {
        LOST_OR_DAMAGED,
        TAKE_OVER,
        ALREADY_ADMINISTERED
    }

    /** Xử lý liều đã có người khác Nhận thuốc khi người nhận gặp sự cố không tiếp tục ca được. */
    public record HandoffDoseReceiptRequest(
            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            HandoffOutcome outcome,

            @Schema(requiredMode = RequiredMode.REQUIRED) @Size(min = 1, max = 2000)
            String reason,

            java.time.Instant administeredAt,
            java.util.List<@Valid MeasurementInput> measurements) {}
}
