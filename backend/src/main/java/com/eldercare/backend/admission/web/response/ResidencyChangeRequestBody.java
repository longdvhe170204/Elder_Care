package com.eldercare.backend.admission.web.response;

import com.eldercare.backend.administration.account.api.FieldGroup;
import com.eldercare.backend.administration.account.api.SelfHiddenFields;
import com.eldercare.backend.administration.account.api.VisibilityTarget;
import com.eldercare.backend.administration.account.api.dto.InfoGroup;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.admission.internal.change.domain.ChangeType;
import com.eldercare.backend.admission.internal.change.service.ResidencyChangeService;
import com.eldercare.backend.common.Reason;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * Yêu cầu thay đổi lưu trú (contracts/api-004.yaml, schema {@code ResidencyChangeRequest}; FR-038, FR-043). {@code
 * costImpact} là nội dung tài chính (FR-028): chỉ người xem được phần tài chính của hợp đồng thấy, người khác bị bỏ trường
 * và tên ghi vào {@code hiddenFields} ({@link SelfHiddenFields}). Không còn trường {@code minorChange}
 * (Q-492, bỏ "thay đổi nhỏ").
 */
@Schema(name = "ResidencyChangeRequest")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ResidencyChangeRequestBody(
        long contractId,
        Long residentId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ChangeType> changeTypes,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) JsonNode newValue,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate requestedEffectiveDate,
        @Schema(implementation = Reference.class) JsonNode reference,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Reason reason,
        long approvalRequestId,
        JsonNode previousValue,

        @FieldGroup(InfoGroup.FINANCE) List<CostImpactItem> costImpact,

        String status,
        Long addendumId,
        @Schema(accessMode = Schema.AccessMode.READ_ONLY) AddendumSummary addendum,
        @Schema(accessMode = Schema.AccessMode.READ_ONLY) AssessedCareLevel assessedCareLevel,
        @Schema(accessMode = Schema.AccessMode.READ_ONLY) ResidentOpinionBody currentResidentOpinion,

        @Schema(
                accessMode = Schema.AccessMode.READ_ONLY,
                description = "Cảnh báo không chặn: RESIDENT_OPINION_MISSING, RESIDENT_OPINION_OUTDATED (FR-043h)")
        List<String> warnings,

        String requestedBy,

        @Schema(
                accessMode = Schema.AccessMode.READ_ONLY,
                description = "Hành chính lập khi người nhà đến viện làm trực tiếp, ký phụ lục tại viện (Q-562)")
        boolean requestedAtFacility,

        @Schema(
                accessMode = Schema.AccessMode.READ_ONLY,
                description =
                        "Q-564: bước Bác sĩ đánh giá lại của yêu cầu đổi mức: AWAITING_ASSESSMENT, AWAITING_FAMILY_DECISION, MATCHED, CONTINUED; không đổi mức thì null")
        String careLevelReview,

        @Schema(
                accessMode = Schema.AccessMode.READ_ONLY,
                description =
                        "Q-564: quyết định của gia đình sau khi Bác sĩ đánh giá khác mức đề nghị (KEEP_REQUESTED, FOLLOW_ASSESSMENT) kèm ghi chú; null nếu chưa có")
        CareLevelDecisionView careLevelDecision,

        @Schema(
                accessMode = Schema.AccessMode.READ_ONLY,
                description = "Lý do của lần trả về Nháp gần nhất (FR-043e); chỉ có khi yêu cầu đang Nháp")
        String returnReason,

        @Schema(
                accessMode = Schema.AccessMode.READ_ONLY,
                description =
                        "Vị trí giường mới (tầng, phòng, giường) của yêu cầu đổi giường, chỉ có khi yêu cầu đã duyệt hoặc đã áp dụng (D 2026-12-21)")
        String newBedLocation,

        List<String> hiddenFields,
        @JsonIgnore @Schema(hidden = true) boolean financeVisible,
        @JsonIgnore @Schema(hidden = true) Target target)
        implements VisibilityTarget, SelfHiddenFields {

    public static ResidencyChangeRequestBody of(ResidencyChangeService.View view) {
        ApprovalRequestView request = view.details().request();
        JsonNode content = request.content();
        return new ResidencyChangeRequestBody(
                view.content().contractId(),
                view.target() == null ? null : view.target().residentId(),
                List.copyOf(view.content().changeTypes()),
                content.get("newValue"),
                request.requestedEffectiveDate(),
                view.content().reference(),
                request.reason() == null ? null : new Reason(request.reason()),
                request.id(),
                content.get("previousValue"),
                view.financeVisible() ? CostImpactItem.of(content.get("costImpact")) : null,
                request.status(),
                view.addendumId(),
                view.addendum().map(AddendumSummary::of).orElse(null),
                view.assessed()
                        .map(a -> new AssessedCareLevel(a.id(), a.careLevel().name(), a.confirmedAt()))
                        .orElse(null),
                view.currentOpinion()
                        .map(o -> ResidentOpinionBody.of(
                                new ResidencyChangeService.OpinionView(o, null, view.currentOpinionOutdated())))
                        .orElse(null),
                view.warnings(),
                view.requestedBy(),
                view.requestedAtFacility(),
                view.careLevelReview() == null ? null : view.careLevelReview().name(),
                CareLevelDecisionView.of(content.get("continuedAfterAssessment")),
                view.returnReason(),
                view.newBedLocation(),
                List.of(),
                view.financeVisible(),
                view.target());
    }

    /** Quyết định ghi ở nội dung yêu cầu (Q-564); nội dung cũ chưa có {@code decision} thì coi là giữ mức đề nghị. */
    @Schema(name = "CareLevelDecisionView")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CareLevelDecisionView(String decision, String note, Instant decidedAt, String requestedCareLevel) {

        static CareLevelDecisionView of(JsonNode marker) {
            if (marker == null || marker.isNull()) {
                return null;
            }
            String at = marker.path("decidedAt").asString("");
            return new CareLevelDecisionView(
                    marker.path("decision").asString("KEEP_REQUESTED"),
                    marker.hasNonNull("note") ? marker.get("note").asString() : null,
                    at.isEmpty() ? null : Instant.parse(at),
                    marker.hasNonNull("requestedCareLevel")
                                    && !marker.get("requestedCareLevel")
                                            .asString()
                                            .isEmpty()
                            ? marker.get("requestedCareLevel").asString()
                            : null);
        }
    }

    @Override
    @JsonIgnore
    public Target visibilityTarget() {
        return target;
    }

    /** Ảnh hưởng chi phí chỉ hiện với người xem được phần tài chính của hợp đồng (FR-028); tên ghi vào hiddenFields. */
    @Override
    @JsonIgnore
    public Set<String> selfHiddenFields() {
        return financeVisible ? Set.of() : Set.of("costImpact");
    }

    /**
     * Phụ lục của yêu cầu, không gồm nội dung tài chính (FR-043d): số phụ lục, trạng thái (Chờ ký, Chờ hiệu lực, Đã áp
     * dụng, Không áp dụng, Đã hủy), ngày hiệu lực, thông tin ký.
     */
    @Schema(name = "ResidencyChangeAddendum")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AddendumSummary(
            long id,
            int addendumNo,
            AddendumBody.Status status,
            LocalDate effectiveDate,
            boolean signatureRequired,
            LocalDate signedDate,
            Long signedByFamilyMemberId,
            Long facilitySignatoryStaffId,
            Long signedFileId,
            Instant createdAt,
            LocalDate signingAppointmentDate) {

        static AddendumSummary of(com.eldercare.backend.admission.internal.change.domain.Addendum addendum) {
            return new AddendumSummary(
                    addendum.id(),
                    addendum.addendumNo(),
                    AddendumBody.status(addendum.status()),
                    addendum.effectiveDate(),
                    addendum.signatureRequired(),
                    addendum.signedDate(),
                    addendum.signedByFamilyMemberId(),
                    addendum.facilitySignatoryStaffId(),
                    addendum.signedFileId(),
                    addendum.createdAt(),
                    addendum.signingAppointmentDate());
        }
    }

    /** Mức của lần đánh giá gần nhất đã xác nhận (FR-043j): mức chăm sóc mới của yêu cầu đổi mức phải bằng mức này. */
    @Schema(name = "AssessedCareLevel")
    public record AssessedCareLevel(long assessmentId, String careLevel, Instant confirmedAt) {}

    /** Căn cứ của yêu cầu (api-004 {@code reference}): lần đánh giá hoặc lệnh chuyển giường. */
    @Schema(name = "ResidencyChangeReference")
    public record Reference(
            @Schema(allowableValues = {"ASSESSMENT", "BED_TRANSFER_ORDER"})
            String type,

            Long id) {}

    /** Một dòng tác động chi phí (api-004 {@code costImpact[]}), chỉ khi xem được phần tài chính (FR-028). */
    @Schema(name = "ResidencyChangeCostImpact")
    public record CostImpactItem(String item, Long previousUnitPrice, Long newUnitPrice) {
        static List<CostImpactItem> of(JsonNode items) {
            if (items == null || !items.isArray()) return null;
            var list = new java.util.ArrayList<CostImpactItem>();
            for (JsonNode i : items) {
                list.add(new CostImpactItem(
                        i.path("item").asString(null),
                        i.hasNonNull("previousUnitPrice")
                                ? i.get("previousUnitPrice").asLong()
                                : null,
                        i.hasNonNull("newUnitPrice") ? i.get("newUnitPrice").asLong() : null));
            }
            return list;
        }
    }
}
