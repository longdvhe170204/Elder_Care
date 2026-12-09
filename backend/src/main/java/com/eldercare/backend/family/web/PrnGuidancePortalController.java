package com.eldercare.backend.family.web;

import com.eldercare.backend.common.error.web.ProblemBody;
import com.eldercare.backend.family.internal.portal.service.PrnGuidancePortalService;
import com.eldercare.backend.medication.api.dto.PrnGuidanceView;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Cổng người thân: hướng dẫn dùng thuốc khi cần theo lời gia đình (006 Q-512; api-012 tag {@code family-portal}). Người
 * đại diện xem và xác nhận hoặc báo sai; không chặn việc dùng thuốc.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "family-portal")
class PrnGuidancePortalController {

    private static final String PROBLEM = "application/problem+json";

    private final PrnGuidancePortalService service;

    PrnGuidancePortalController(PrnGuidancePortalService service) {
        this.service = service;
    }

    /** api-012 {@code PrnGuidanceDecisionRequest}. */
    record PrnGuidanceDecisionRequest(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @NotNull
            Boolean agree,

            @Size(max = 2000) String note) {}

    @GetMapping("/family-portal/residents/{residentId}/prn-guidance")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(
                responseCode = "403",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    List<PrnGuidanceView> list(@PathVariable("residentId") long residentId) {
        return service.list(residentId);
    }

    @PostMapping("/family-portal/residents/{residentId}/prn-guidance/{prescriptionId}/decision")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Đã ghi ý kiến", content = @Content),
        @ApiResponse(
                responseCode = "403",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "404",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "422",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    ResponseEntity<Void> decide(
            @PathVariable("residentId") long residentId,
            @PathVariable("prescriptionId") long prescriptionId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody PrnGuidanceDecisionRequest body) {
        service.decide(residentId, prescriptionId, body.agree(), body.note());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
