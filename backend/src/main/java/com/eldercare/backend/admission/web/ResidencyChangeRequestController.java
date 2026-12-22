package com.eldercare.backend.admission.web;

import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.internal.change.service.ResidencyChangeService;
import com.eldercare.backend.admission.web.request.AddendumSignatureBody;
import com.eldercare.backend.admission.web.request.CareLevelDecisionBody;
import com.eldercare.backend.admission.web.request.ResidencyChangeRequestInputBody;
import com.eldercare.backend.admission.web.request.ResidentOpinionInputBody;
import com.eldercare.backend.admission.web.request.SigningAppointmentBody;
import com.eldercare.backend.admission.web.response.ResidencyChangeRequestBody;
import com.eldercare.backend.admission.web.response.ResidentOpinionBody;
import com.eldercare.backend.admission.web.response.RoomTypeOptionBody;
import com.eldercare.backend.admission.web.response.ServiceOptionBody;
import com.eldercare.backend.common.error.web.ProblemBody;
import com.eldercare.backend.common.web.VersionEtag;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Yêu cầu thay đổi lưu trú (004 US5; contracts/api-004.yaml, tag {@code change-requests}). Lập ở Nháp, sửa Nháp và xem; gửi duyệt,
 * duyệt, từ chối, hủy qua {@code /approval-requests} của 000. Mọi logic và kiểm quyền ở service.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "change-requests")
class ResidencyChangeRequestController {

    private static final String PROBLEM = "application/problem+json";

    private final ResidencyChangeService changes;

    ResidencyChangeRequestController(ResidencyChangeService changes) {
        this.changes = changes;
    }

    // [BF-08 B2] Lập yêu cầu → ResidencyChangeService.create
    @PostMapping("/residency-change-requests")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Đã lập"),
        @ApiResponse(
                responseCode = "403",
                description = "Không có quyền lập loại này",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "422",
                description =
                        "Giá trị không hợp lệ, EFFECTIVE_DATE_BEFORE_CONTRACT_START, SERVICE_TYPE_NOT_REGISTRABLE",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    ResponseEntity<ResidencyChangeRequestBody> create(
            @RequestHeader(name = "Idempotency-Key", required = false) UUID idempotencyKey,
            @Valid @RequestBody ResidencyChangeRequestInputBody body) {
        long contractId = changes.contractFor(body.contractId(), body.residentId());
        ResidencyChangeService.View view = changes.create(
                changes.targetOf(contractId), body.toContent(contractId), body.requestedEffectiveDate(), body.reason());
        return ResponseEntity.status(HttpStatus.CREATED)
                .eTag(VersionEtag.of(view.details().request().version()))
                .body(ResidencyChangeRequestBody.of(view));
    }

    /**
     * Sửa yêu cầu còn Nháp (T043, T047; FR-038, FR-039); gửi duyệt qua {@code /approval-requests/{id}/submit}. Hợp đồng
     * không có thân phản hồi; ETag mới để sửa tiếp, xem lại bằng {@code GET}.
     */
    @PutMapping("/residency-change-requests/{id}")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK", content = @Content),
        @ApiResponse(
                responseCode = "409",
                description = "Yêu cầu không còn Nháp, CONTRACT_NOT_ACTIVE",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "412",
                description = "If-Match không khớp",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "422",
                description = "Giá trị không hợp lệ, SERVICE_TYPE_NOT_REGISTRABLE",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    ResponseEntity<Void> edit(
            @PathVariable long id,
            @RequestHeader("If-Match") String ifMatch,
            @RequestHeader(name = "Idempotency-Key", required = false) UUID idempotencyKey,
            @Valid @RequestBody ResidencyChangeRequestInputBody body) {
        long contractId = changes.contractFor(body.contractId(), body.residentId());
        ResidencyChangeService.View view = changes.edit(
                changes.targetOf(contractId),
                id,
                ifMatch,
                body.toContent(contractId),
                body.requestedEffectiveDate(),
                body.reason());
        return ResponseEntity.ok()
                .eTag(VersionEtag.of(view.details().request().version()))
                .build();
    }

    /** Ghi nhận phụ lục đã ký (FR-043d, Q-420): phụ lục Chờ ký → Chờ hiệu lực; ký muộn thì dời ngày hiệu lực. */
    // [BF-08 B5] Ghi nhận phụ lục đã ký → ResidencyChangeService.recordSignature
    @PostMapping("/residency-change-requests/{id}/addendum-signature")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Đã ghi nhận"),
        @ApiResponse(
                responseCode = "403",
                description = "Không phải Hành chính (Q-554)",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "409",
                description = "ADDENDUM_NOT_PENDING_SIGNATURE, SIGNER_NOT_REPRESENTATIVE, điều kiện giữ giường",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "412",
                description = "If-Match không khớp",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "422",
                description = "SIGNED_DATE_INVALID, FACILITY_SIGNATORY_INVALID",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    ResponseEntity<ResidencyChangeRequestBody> recordSignature(
            @PathVariable long id,
            @RequestHeader("If-Match") String ifMatch,
            @RequestHeader(name = "Idempotency-Key", required = false) UUID idempotencyKey,
            @RequestBody AddendumSignatureBody body) {
        ResidencyChangeService.View current = changes.get(id);
        ResidencyChangeService.View view =
                changes.recordSignature(changes.targetOf(current.content().contractId()), id, ifMatch, body.toInput());
        return ResponseEntity.ok()
                .eTag(VersionEtag.of(view.details().request().version()))
                .body(ResidencyChangeRequestBody.of(view));
    }

    /** Hẹn ngày ký phụ lục (FR-043m, Q-559): phụ lục Chờ ký; báo người đại diện. */
    // [BF-08 B5] Hẹn ngày ký → ResidencyChangeService.appointSigning
    @PostMapping("/residency-change-requests/{id}/signing-appointment")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Đã hẹn, người đại diện được báo"),
        @ApiResponse(
                responseCode = "403",
                description = "Không phải Hành chính",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "409",
                description = "ADDENDUM_NOT_PENDING_SIGNATURE",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "422",
                description = "SIGNING_APPOINTMENT_DATE_INVALID",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    ResponseEntity<ResidencyChangeRequestBody> appointSigning(
            @PathVariable long id,
            @RequestHeader(name = "Idempotency-Key", required = false) UUID idempotencyKey,
            @Valid @RequestBody SigningAppointmentBody body) {
        ResidencyChangeService.View current = changes.get(id);
        ResidencyChangeService.View view = changes.appointSigning(
                changes.targetOf(current.content().contractId()), id, body.date(), body.reason());
        return ResponseEntity.ok()
                .eTag(VersionEtag.of(view.details().request().version()))
                .body(ResidencyChangeRequestBody.of(view));
    }

    /**
     * Q-564: Bác sĩ đánh giá lại khác mức đề nghị; Bác sĩ ghi quyết định của gia đình (giữ mức đề nghị hoặc theo mức Bác
     * sĩ); Hành chính được báo hoàn thiện. Gia đình rút đề nghị thì hủy yêu cầu như thường.
     */
    @PostMapping("/residency-change-requests/{id}/continue-after-assessment")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Đã ghi lựa chọn tiếp tục"),
        @ApiResponse(
                responseCode = "403",
                description = "Không phải Bác sĩ, người lập hoặc Hành chính",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "409",
                description = "CARE_LEVEL_DECISION_NOT_PENDING",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    ResponseEntity<ResidencyChangeRequestBody> continueAfterAssessment(
            @PathVariable long id,
            @RequestHeader(name = "Idempotency-Key", required = false) UUID idempotencyKey,
            @Valid @RequestBody(required = false) CareLevelDecisionBody body) {
        ResidencyChangeService.View view = changes.continueAfterAssessment(
                id, body == null ? null : body.decision(), body == null ? null : body.note());
        return ResponseEntity.ok()
                .eTag(VersionEtag.of(view.details().request().version()))
                .body(ResidencyChangeRequestBody.of(view));
    }

    /** Ý kiến người cao tuổi về yêu cầu, mới nhất trước (FR-043h). */
    @GetMapping("/residency-change-requests/{id}/resident-opinions")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(
                responseCode = "403",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "404",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    List<ResidentOpinionBody> opinions(@PathVariable long id) {
        return changes.opinions(id).stream().map(ResidentOpinionBody::of).toList();
    }

    /** Ghi ý kiến người cao tuổi (FR-043h, Q-417): Hành chính, Bác sĩ, Điều dưỡng phụ trách; trả lịch sử ý kiến. */
    @PostMapping("/residency-change-requests/{id}/resident-opinions")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Đã ghi"),
        @ApiResponse(
                responseCode = "403",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "409",
                description = "REQUEST_NOT_OPEN",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "422",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    List<ResidentOpinionBody> recordOpinion(
            @PathVariable long id,
            @RequestHeader(name = "Idempotency-Key", required = false) UUID idempotencyKey,
            @RequestBody ResidentOpinionInputBody body) {
        return changes.recordOpinion(id, body.toInput()).stream()
                .map(ResidentOpinionBody::of)
                .toList();
    }

    /** Loại phòng kèm phí lưu trú để đề nghị đổi loại phòng (Q-548, người đại diện dùng trên app người thân). */
    @GetMapping("/residency-change-requests/room-type-options")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(
                responseCode = "403",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "404",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    List<RoomTypeOptionBody> roomTypeOptions(
            @RequestParam(name = "contractId") long contractId,
            @RequestParam(name = "residencyFeeBillingPeriod", required = false)
                    BillingPeriod residencyFeeBillingPeriod) {
        return changes.roomTypeOptions(changes.targetOf(contractId), contractId, residencyFeeBillingPeriod).stream()
                .map(RoomTypeOptionBody::of)
                .toList();
    }

    @GetMapping("/residency-change-requests/service-options")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(
                responseCode = "403",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "404",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    List<ServiceOptionBody> serviceOptions(@RequestParam(name = "contractId") long contractId) {
        return changes.serviceOptions(changes.targetOf(contractId), contractId).stream()
                .map(ServiceOptionBody::of)
                .toList();
    }

    // [BF-08 B1] Xem danh sách → ResidencyChangeService.list
    @GetMapping("/residency-change-requests")
    List<ResidencyChangeRequestBody> list(
            @RequestParam(name = "contractId", required = false) Long contractId,
            @RequestParam(name = "status", required = false) Set<String> status) {
        return changes.list(contractId, status).stream()
                .map(ResidencyChangeRequestBody::of)
                .toList();
    }

    @GetMapping("/residency-change-requests/{id}")
    ResponseEntity<ResidencyChangeRequestBody> get(@PathVariable long id) {
        ResidencyChangeService.View view = changes.get(id);
        return ResponseEntity.ok()
                .eTag(VersionEtag.of(view.details().request().version()))
                .body(ResidencyChangeRequestBody.of(view));
    }
}
