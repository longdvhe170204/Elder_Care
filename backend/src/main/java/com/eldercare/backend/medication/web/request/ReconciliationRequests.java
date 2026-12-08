package com.eldercare.backend.medication.web.request;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;

/** Thân lệnh đối chiếu thuốc của api-006 (FR-034 → FR-039). */
public final class ReconciliationRequests {

    private ReconciliationRequests() {}

    public enum ReconciliationReason {
        ADMISSION,
        HOSPITAL_RETURN,
        PROFESSIONAL_REQUEST
    }

    public enum ItemSource {
        CURRENT_PRESCRIPTION,
        DISCHARGE_PRESCRIPTION,
        ADMISSION_CURRENT_MEDICATION
    }

    public enum Decision {
        CONTINUE,
        DISCONTINUE,
        CHANGE_DOSE,
        ADD_NEW
    }

    public enum NurseFinding {
        NO_CHANGE,
        CONTINUE,
        DISCONTINUE,
        DOSE_CHANGED,
        NEW_MEDICATION,
        NOT_FOUND_IN_NEW,
        UNCLEAR_INDICATION
    }

    /** Lập phiếu; {@code reasonDetail} bắt buộc khi theo yêu cầu chuyên môn (FR-034b). */
    public record NewReconciliationRequest(
            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            ReconciliationReason reason,

            String reasonDetail,
            String facilityName,
            String prescriberName,
            java.time.LocalDate prescribedAt,
            String comparisonSource,
            Long attachmentFileId,
            String attachmentName,
            String nurseNote) {
        public NewReconciliationRequest(ReconciliationReason reason, String reasonDetail) {
            this(reason, reasonDetail, null, null, null, null, null, null, null);
        }
    }

    public record ReconciliationNotesRequest(
            String facilityName,
            String prescriberName,
            java.time.LocalDate prescribedAt,
            String comparisonSource,
            Long attachmentFileId,
            String attachmentName,
            String nurseNote,
            String doctorConclusion) {}

    /** api-006 {@code ReconciliationItem} khi thay danh sách dòng của phiếu Mở. */
    public record ReconciliationItemRequest(
            Long id,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            ItemSource source,

            Long prescriptionId,
            Long admissionMedicationItemId,
            String medicationDescription,
            Decision decision,
            NurseFinding nurseFinding,
            String comparisonSummary,
            java.time.Instant lastHospitalDoseAt,
            String reason,
            @Valid NewPrescriptionRequest newPrescription,
            Long batchId,
            java.math.BigDecimal receivedQuantity,
            String receivedUnit,
            java.time.LocalDate expiryDate,

            @Schema(description = "Kiểm tra tiếp nhận lô thuốc ghi trên dòng tạo đơn (BR-M07-30, Q-503)") @Valid
            FamilyMedicationRequests.IntakeChecks intakeChecks) {
        public ReconciliationItemRequest(
                Long id,
                ItemSource source,
                Long prescriptionId,
                Long admissionMedicationItemId,
                String medicationDescription,
                Decision decision,
                NurseFinding nurseFinding,
                String comparisonSummary,
                java.time.Instant lastHospitalDoseAt,
                String reason,
                NewPrescriptionRequest newPrescription) {
            this(
                    id,
                    source,
                    prescriptionId,
                    admissionMedicationItemId,
                    medicationDescription,
                    decision,
                    nurseFinding,
                    comparisonSummary,
                    lastHospitalDoseAt,
                    reason,
                    newPrescription,
                    null,
                    null,
                    null,
                    null,
                    null);
        }

        public ReconciliationItemRequest(
                Long id,
                ItemSource source,
                Long prescriptionId,
                Long admissionMedicationItemId,
                String medicationDescription,
                Decision decision,
                String reason,
                NewPrescriptionRequest newPrescription) {
            this(
                    id,
                    source,
                    prescriptionId,
                    admissionMedicationItemId,
                    medicationDescription,
                    decision,
                    null,
                    null,
                    null,
                    reason,
                    newPrescription,
                    null,
                    null,
                    null,
                    null,
                    null);
        }
    }

    /** Đề nghị đính chính phiếu Đã xác nhận (FR-039, BR-M07-17). */
    public record ProposeCorrectionRequest(
            @Schema(requiredMode = RequiredMode.REQUIRED) @NotNull
            Map<String, Object> correctedContent,

            @Schema(requiredMode = RequiredMode.REQUIRED) @NotBlank @Size(max = 2000)
            String reason) {}
}
