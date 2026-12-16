package com.eldercare.backend.medication.web.request;

import com.eldercare.backend.medication.web.request.DoseRequests.ExternalPersonRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Thân lệnh thuốc gia đình gửi của api-006 (FR-040 → FR-046). */
public final class FamilyMedicationRequests {

    private FamilyMedicationRequests() {}

    /** Thông tin toa thuốc gửi kèm khi tiếp nhận thuốc định kỳ / theo toa (tạo phiếu đối chiếu tự động gửi Bác sĩ). */
    public record ReconciliationOrderRequest(
            ReconciliationRequests.ReconciliationReason reason,
            String reasonDetail,
            String facilityName,
            String prescriberName,
            LocalDate prescribedAt,
            String comparisonSource,
            Long attachmentFileId,
            String attachmentName,
            String nurseNote,
            @Valid NewPrescriptionRequest newPrescription) {}

    /** api-006 {@code ReceiveFamilyMedication}: tiếp nhận một lô. */
    public record ReceiveFamilyMedicationRequest(
            Long medicationId,
            String customName,
            String customActiveIngredient,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotBlank
            String concentration,

            String dosageForm,
            String route,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            BigDecimal quantity,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotBlank
            String unit,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            LocalDate expiryDate,

            // Q-520: kiểm bao bì làm ngoài hệ thống, web không còn nhập; giữ trường cho dữ liệu cũ
            String packagingCondition,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            Boolean hasPrescription,

            List<Long> fileIds,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull @Valid
            ExternalPersonRequest deliverer,

            Long purchaseAssistanceId,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            Instant receivedAt,

            @Valid IntakeChecks intakeChecks,

            @Schema(accessMode = Schema.AccessMode.WRITE_ONLY) @Valid
            ReconciliationOrderRequest reconciliationOrder,

            // Q-512: lập luôn đơn dùng khi cần theo hướng dẫn gia đình cùng lệnh tiếp nhận
            @Schema(accessMode = Schema.AccessMode.WRITE_ONLY) @Valid
            NewPrescriptionRequest prnOrder) {

        public ReceiveFamilyMedicationRequest(
                Long medicationId,
                String customName,
                String customActiveIngredient,
                String concentration,
                BigDecimal quantity,
                String unit,
                LocalDate expiryDate,
                String packagingCondition,
                Boolean hasPrescription,
                List<Long> fileIds,
                ExternalPersonRequest deliverer,
                Long purchaseAssistanceId,
                Instant receivedAt,
                IntakeChecks intakeChecks) {
            this(
                    medicationId,
                    customName,
                    customActiveIngredient,
                    concentration,
                    null,
                    null,
                    quantity,
                    unit,
                    expiryDate,
                    packagingCondition,
                    hasPrescription,
                    fileIds,
                    deliverer,
                    purchaseAssistanceId,
                    receivedAt,
                    intakeChecks,
                    null,
                    null);
        }
    }

    /** Kết quả kiểm tra khi tiếp nhận: mỗi mục Đạt (true) hoặc Không đạt (false); BR-M07-30. */
    public record IntakeChecks(
            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            Boolean labelOk,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            Boolean expiryOk,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            Boolean packagingOk,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            Boolean nameOk) {}

    public enum UseBasis {
        FAMILY_PRESCRIPTION,
        FACILITY_PRESCRIPTION
    }

    /** Xác nhận sử dụng, gắn đơn nguồn gia đình gửi (FR-041, FR-043, BR-M07-10). */
    public record ConfirmUseRequest(
            @Schema(requiredMode = RequiredMode.REQUIRED) @NotEmpty
            List<Long> prescriptionIds,

            Long medicationId,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            Boolean packagingRecognizable,

            UseBasis basis) {}

    /** Báo gia đình sắp hết, ghi chú tùy chọn (FR-046, Q-393). */
    public record NotifyRunningLowRequest(@Size(max = 2000) String note) {}

    /** Hoàn trả cả lô, số lượng đếm thực tế (BR-M07-19, Q-393). */
    public record ReturnFamilyMedicationRequest(
            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            BigDecimal quantity,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull @Valid
            ExternalPersonRequest recipient,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            Instant returnedAt,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotBlank
            String witness) {}

    public enum DisposeKind {
        FAMILY_REQUEST,
        EXPIRED
    }

    /**
     * Hủy cả lô, có người chứng kiến (BR-M07-19, BR-M07-30): theo yêu cầu gia đình (mặc định; cần người đại diện, hình thức) hoặc
     * do hết hạn dùng.
     */
    public record DisposeRequest(
            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            BigDecimal quantity,

            DisposeKind kind,
            Long representativeId,
            String requestMethod,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotBlank
            String witness,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotBlank @Size(max = 2000)
            String reason) {}
}
