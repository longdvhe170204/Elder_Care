package com.eldercare.backend.medication.web.response;

import com.eldercare.backend.medication.internal.dose.domain.PrnAdministrationResponse;
import com.eldercare.backend.medication.internal.dose.domain.PrnHistoryResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Phản hồi PRN theo api-006 ({@code PrnHistory}, {@code PrnAdministration}; FR-024, FR-025). */
public final class PrnBodies {

    private PrnBodies() {}

    public record PrnAdministrationBody(
            Long id,
            Long prescriptionId,
            Long residentId,
            Instant administeredAt,
            BigDecimal dosage,
            String dosageUnit,
            String reason,
            String adverseReaction,
            String note,

            @Schema(description = "Họ tên người ghi") String administeredBy,

            @Schema(description = "Họ tên người báo lại (FR-027)")
            String reportedBy,

            boolean exceededLimit,
            boolean recordedAfterDisconnect,

            @Schema(description = "Hiệu quả sau khi dùng (BR-M07-04); trống khi chưa ghi")
            String effectiveness,

            Instant effectivenessRecordedAt,

            @Schema(description = "Chỉ số đo trước khi dùng (Q-504)")
            List<com.eldercare.backend.medication.api.dto.DoseMeasurement> measurements,

            @Schema(description = "Tài khoản Bác sĩ đã đồng ý cho lần dùng (Q-504)")
            Long agreedDoctorId,

            @Schema(description = "Họ tên Bác sĩ đã đồng ý") String agreedDoctor,

            @Schema(description = "Vì sao cần Bác sĩ đồng ý: ORDER_REQUIRES, CONDITION_NOT_MET, BOTH")
            String doctorAgreementReason,

            @Schema(description = "Lúc Bác sĩ xác nhận lại trên hệ thống; trống khi chưa xác nhận")
            Instant doctorConfirmedAt,

            String doctorConfirmationNote) {

        public static PrnAdministrationBody of(
                PrnAdministrationResponse a,
                Function<Long, String> names,
                com.eldercare.backend.medication.internal.dose.domain.PrnEffectiveness e,
                com.eldercare.backend.medication.internal.dose.domain.PrnDoctorConfirmation c) {
            return new PrnAdministrationBody(
                    a.getId(),
                    a.getPrescriptionId(),
                    a.getResidentId(),
                    a.getAdministeredAt(),
                    a.getDosage(),
                    a.getDosageUnit(),
                    a.getReason(),
                    a.getAdverseReaction(),
                    a.getNote(),
                    names.apply(a.getAdministeredById()),
                    a.getReportedBy(),
                    a.isExceededLimit(),
                    a.isRecordedAfterDisconnect(),
                    e == null ? null : e.getEffectiveness(),
                    e == null ? null : e.getRecordedAt(),
                    a.getMeasurements(),
                    a.getAgreedDoctorId(),
                    a.getAgreedDoctorId() == null ? null : names.apply(a.getAgreedDoctorId()),
                    a.getDoctorAgreementReason(),
                    c == null ? null : c.getConfirmedAt(),
                    c == null ? null : c.getNote());
        }
    }

    /** Một đơn dùng khi cần trong danh sách cả tầng (Q-504). */
    public record PrnOrderSummaryBody(
            Long prescriptionId,
            Long residentId,
            Long floorAreaId,
            Long medicationId,
            BigDecimal dosage,
            String dosageUnit,
            String indication,
            int usesIn24h,
            Integer maxDosesPer24h,
            Instant lastAdministeredAt,
            boolean canAdministerNow,
            Instant earliestNextAllowedTime,
            boolean medicationAvailable,
            boolean requiresDoctorAgreement,

            @Schema(description = "Số lần dùng trong 24 giờ chưa ghi hiệu quả")
            int awaitingEffectiveness) {}

    /** Bác sĩ chọn được khi ghi "Bác sĩ đồng ý" (Q-504). */
    public record PrnDoctorBody(Long accountId, String fullName) {}

    public record PrnHistoryBody(
            Long prescriptionId,
            List<PrnAdministrationBody> administrations,
            Instant earliestNextAllowedTime,
            boolean canAdministerNow,

            @Schema(description = "Chỉ định dùng của đơn PRN")
            String indication,

            @Schema(description = "Còn lô thuốc dùng được cho đơn (Q-504, FR-044)")
            boolean medicationAvailable,

            @Schema(description = "Ý kiến người đại diện về hướng dẫn: AGREE, DISPUTE; trống khi chưa có (Q-504)")
            String guidanceDecision,

            Instant guidanceDecidedAt,
            String guidanceDecisionNote) {

        /** {@code names}: họ tên theo id tài khoản người ghi. */
        public static PrnHistoryBody of(
                PrnHistoryResponse h,
                Function<Long, String> names,
                Map<Long, com.eldercare.backend.medication.internal.dose.domain.PrnEffectiveness> effectiveness,
                Map<Long, com.eldercare.backend.medication.internal.dose.domain.PrnDoctorConfirmation> confirmations,
                String indication,
                com.eldercare.backend.medication.internal.prescription.domain.PrnGuidanceDecision guidance) {
            return new PrnHistoryBody(
                    h.getPrescriptionId(),
                    h.getAdministrations().stream()
                            .map(a -> PrnAdministrationBody.of(
                                    a, names, effectiveness.get(a.getId()), confirmations.get(a.getId())))
                            .toList(),
                    h.getEarliestNextAllowedTime(),
                    h.canAdministerNow(),
                    indication,
                    h.isMedicationAvailable(),
                    guidance == null ? null : guidance.getDecision(),
                    guidance == null ? null : guidance.getDecidedAt(),
                    guidance == null ? null : guidance.getNote());
        }
    }
}
