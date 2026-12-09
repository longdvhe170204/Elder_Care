package com.eldercare.backend.medication.web;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.common.error.web.ProblemBody;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.api.dto.AdministerDoseRequest;
import com.eldercare.backend.medication.api.dto.DoseMeasurement;
import com.eldercare.backend.medication.api.dto.RefuseDoseRequest;
import com.eldercare.backend.medication.api.dto.SkipDoseRequest;
import com.eldercare.backend.medication.internal.dose.domain.DoseDetailView;
import com.eldercare.backend.medication.internal.dose.domain.DoseReviewStatus;
import com.eldercare.backend.medication.internal.dose.service.DoseAdministrationService;
import com.eldercare.backend.medication.internal.dose.service.DoseCommandPermission;
import com.eldercare.backend.medication.internal.dose.service.DoseExtrasService;
import com.eldercare.backend.medication.internal.dose.service.DoseReviewService;
import com.eldercare.backend.medication.internal.dose.service.DoseViewService;
import com.eldercare.backend.medication.internal.dose.service.DoseWorkflowService;
import com.eldercare.backend.medication.internal.governance.service.MedicationAccess;
import com.eldercare.backend.medication.web.request.DoseRequests.DoseResultRequest;
import com.eldercare.backend.medication.web.request.DoseRequests.DoseReviewResultRequest;
import com.eldercare.backend.medication.web.request.DoseRequests.HandoffDoseReceiptRequest;
import com.eldercare.backend.medication.web.request.DoseRequests.ReviewResult;
import com.eldercare.backend.medication.web.response.DoseBodies.DoseBody;
import com.eldercare.backend.medication.web.response.DoseBodies.DoseReviewBody;
import com.eldercare.backend.medication.web.response.M07Problems;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Xác nhận liều và xem lại bản ghi theo api-006 (thẻ {@code dose}; FR-020 → FR-033, FR-029). */
@RestController
@Tag(name = "dose")
public class DoseController {

    private static final String PROBLEM = "application/problem+json";

    private final DoseAdministrationService doseAdministrationService;
    private final DoseReviewService doseReviewService;
    private final DoseViewService doseViews;
    private final DoseExtrasService doseExtras;
    private final DoseWorkflowService doseWorkflow;
    private final CurrentUser currentUser;
    private final BusinessTime businessTime;
    private final DoseCommandPermission doseCommands;

    private final MedicationAccess access;

    public DoseController(
            DoseAdministrationService doseAdministrationService,
            DoseReviewService doseReviewService,
            DoseViewService doseViews,
            DoseExtrasService doseExtras,
            DoseWorkflowService doseWorkflow,
            CurrentUser currentUser,
            BusinessTime businessTime,
            DoseCommandPermission doseCommands,
            MedicationAccess access) {
        this.doseAdministrationService = doseAdministrationService;
        this.doseReviewService = doseReviewService;
        this.doseViews = doseViews;
        this.doseExtras = doseExtras;
        this.doseWorkflow = doseWorkflow;
        this.currentUser = currentUser;
        this.businessTime = businessTime;
        this.doseCommands = doseCommands;
        this.access = access;
    }

    @PostMapping("/api/v1/medication-doses/{doseKey}/administer")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Đã dùng"),
        @ApiResponse(
                responseCode = "403",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "409",
                content =
                        @Content(
                                mediaType = PROBLEM,
                                schema = @Schema(implementation = M07Problems.DoseAlreadyClosed.class))),
        @ApiResponse(
                responseCode = "422",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public DoseBody administer(
            @PathVariable("doseKey") String doseKey,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody DoseResultRequest body) {
        doseCommands.require(currentUser);
        var reporter = body.reportedBy();
        AdministerDoseRequest request = new AdministerDoseRequest(
                body.administeredAt() != null ? body.administeredAt() : businessTime.now(),
                null,
                reporter == null || reporter.type() == null
                        ? null
                        : reporter.type().name(),
                reporter == null ? null : reporter.id(),
                reporter == null ? null : reporter.fullName(),
                reporter == null ? null : reporter.relationship(),
                body.adverseReaction(),
                body.note(),
                Boolean.TRUE.equals(body.recordedAfterDisconnect()),
                null,
                body.measurements() == null
                        ? null
                        : body.measurements().stream()
                                .map(m -> new DoseMeasurement(m.code(), m.value()))
                                .toList());
        return view(doseAdministrationService.administerDose(
                doseKey, request, currentUser.accountId(), null, businessTime.now()));
    }

    @PostMapping("/api/v1/medication-doses/{doseKey}/refuse")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Từ chối", content = @Content),
        @ApiResponse(
                responseCode = "409",
                content =
                        @Content(
                                mediaType = PROBLEM,
                                schema = @Schema(implementation = M07Problems.DoseAlreadyClosed.class))),
        @ApiResponse(
                responseCode = "422",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public ResponseEntity<Void> refuse(
            @PathVariable("doseKey") String doseKey,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody DoseResultRequest body) {
        doseCommands.require(currentUser);
        doseAdministrationService.refuseDose(
                doseKey,
                new RefuseDoseRequest(
                        body.reason(), body.note(), null, Boolean.TRUE.equals(body.recordedAfterDisconnect())),
                currentUser.accountId(),
                null,
                businessTime.now());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/api/v1/medication-doses/{doseKey}/skip")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Không thực hiện", content = @Content),
        @ApiResponse(
                responseCode = "409",
                content =
                        @Content(
                                mediaType = PROBLEM,
                                schema = @Schema(implementation = M07Problems.DoseAlreadyClosed.class))),
        @ApiResponse(
                responseCode = "422",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public ResponseEntity<Void> skip(
            @PathVariable("doseKey") String doseKey,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody DoseResultRequest body) {
        doseCommands.require(currentUser);
        doseAdministrationService.skipDose(
                doseKey,
                new SkipDoseRequest(
                        body.reason(), body.note(), null, Boolean.TRUE.equals(body.recordedAfterDisconnect())),
                currentUser.accountId(),
                null,
                businessTime.now());
        return ResponseEntity.ok().build();
    }

    private DoseBody view(DoseDetailView detail) {
        var view = doseViews.view(detail);
        return DoseBody.of(view, doseExtras.of(view));
    }

    @PostMapping("/api/v1/medication-doses/{doseKey}/postpone")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Hoãn có chủ đích"),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "422",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public DoseBody postpone(
            @PathVariable("doseKey") String doseKey,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody DoseResultRequest body) {
        doseCommands.require(currentUser);
        return view(doseWorkflow.postpone(doseKey, body.reason(), currentUser.accountId(), businessTime.now()));
    }

    @PostMapping("/api/v1/medication-doses/{doseKey}/receive")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Đã nhận thuốc của liều (BR-M07-26, Q-490)"),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public DoseBody receive(
            @PathVariable("doseKey") String doseKey,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        doseCommands.require(currentUser);
        return view(doseWorkflow.receive(doseKey, currentUser.accountId(), businessTime.now()));
    }

    @PostMapping("/api/v1/medication-doses/{doseKey}/return")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Đã trả lại thuốc của liều (Q-490)"),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "422",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public DoseBody returnReceipt(
            @PathVariable("doseKey") String doseKey,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody DoseResultRequest body) {
        doseCommands.require(currentUser);
        return view(doseWorkflow.returnReceipt(doseKey, body.reason(), currentUser.accountId(), businessTime.now()));
    }

    @PostMapping("/api/v1/medication-doses/{doseKey}/handoff-receipt")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Đã xử lý liều thuốc khi Điều dưỡng trong ca gặp sự cố"),
        @ApiResponse(
                responseCode = "403",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "422",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public DoseBody handoffReceipt(
            @PathVariable("doseKey") String doseKey,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody HandoffDoseReceiptRequest body) {
        doseCommands.require(currentUser);
        List<DoseMeasurement> measurements = body.measurements() == null
                ? null
                : body.measurements().stream()
                        .map(m -> new DoseMeasurement(m.code(), m.value()))
                        .toList();
        return view(doseWorkflow.handoffReceipt(
                doseKey,
                DoseWorkflowService.HandoffOutcome.valueOf(body.outcome().name()),
                body.reason(),
                body.administeredAt(),
                measurements,
                currentUser.accountId(),
                businessTime.now()));
    }

    @PostMapping("/api/v1/medication-doses/{doseKey}/hold")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Tạm giữ 1 liều"),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "422",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public DoseBody hold(
            @PathVariable("doseKey") String doseKey,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody DoseResultRequest body) {
        doseCommands.require(currentUser);
        return view(doseWorkflow.hold(doseKey, body.reason(), currentUser.accountId(), businessTime.now()));
    }

    @GetMapping("/api/v1/dose-reviews")
    @ApiResponse(responseCode = "200", description = "OK")
    public List<DoseReviewBody> listReviews(@RequestParam(name = "status", required = false) DoseReviewStatus status) {
        access.requireDoseViewer();
        return doseReviewService.listReviews(status).stream()
                .filter(review -> access.seesDoses(review.residentId()))
                .map(DoseReviewBody::of)
                .toList();
    }

    @PostMapping("/api/v1/dose-reviews/{id}/result")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK", content = @Content),
        @ApiResponse(
                responseCode = "403",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public ResponseEntity<Void> processReview(
            @PathVariable("id") Long reviewId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody DoseReviewResultRequest body) {
        access.requireDoseReview(MedicationAccess.resident(doseReviewService.residentOf(reviewId)));
        doseReviewService.reviewDose(
                reviewId,
                body.result() == ReviewResult.ACCEPTED,
                body.note(),
                currentUser.accountId(),
                businessTime.now());
        return ResponseEntity.ok().build();
    }
}
