package com.eldercare.backend.billing.web;

import com.eldercare.backend.billing.internal.item.service.CostQueries;
import com.eldercare.backend.billing.internal.period.service.CostStatementBatch;
import com.eldercare.backend.billing.internal.period.service.CostStatementService;
import com.eldercare.backend.billing.web.request.CostStatementBatchRequests;
import com.eldercare.backend.billing.web.request.CostWorkflowRequests.FinalizeStatement;
import com.eldercare.backend.billing.web.request.CostWorkflowRequests.ReturnStatement;
import com.eldercare.backend.billing.web.response.CostProblemBody;
import com.eldercare.backend.billing.web.response.CostStatementBatchBody;
import com.eldercare.backend.billing.web.response.CostStatementBody;
import com.eldercare.backend.billing.web.response.CostSubmissionBody;
import com.eldercare.backend.common.web.VersionEtag;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/costs/statements")
class CostStatementController {
    private final CostQueries queries;
    private final CostStatementService commands;
    private final CostStatementBatch batch;

    CostStatementController(CostQueries queries, CostStatementService commands, CostStatementBatch batch) {
        this.queries = queries;
        this.commands = commands;
        this.batch = batch;
    }

    @GetMapping
    @ApiResponse(
            responseCode = "200",
            content =
                    @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = CostStatementBody.class))))
    List<CostStatementBody> list(
            @RequestParam(required = false) Long periodId,
            @RequestParam(required = false) Long residentId,
            @RequestParam(required = false) @Schema(allowableValues = {"OPEN", "AWAITING_FINALIZATION", "FINALIZED"})
                    String status) {
        var rows = queries.list(periodId, residentId, status);
        var progress = queries.progress(rows.stream().map(r -> r.id()).toList());
        return rows.stream()
                .map(r -> CostStatementBody.of(
                        r,
                        progress.getOrDefault(
                                r.id(), com.eldercare.backend.billing.internal.period.domain.StatementProgress.EMPTY)))
                .toList();
    }

    @GetMapping("/{id}")
    @ApiResponse(
            responseCode = "200",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = CostStatementBody.class)))
    ResponseEntity<CostStatementBody> statement(@PathVariable long id) {
        var value = queries.statement(id);
        return ResponseEntity.ok().eTag(VersionEtag.of(value.version())).body(CostStatementBody.of(value.value()));
    }

    @PostMapping("/{id}/submit-for-finalization")
    @ApiResponses({
        @ApiResponse(
                responseCode = "200",
                content =
                        @Content(
                                mediaType = "application/json",
                                schema = @Schema(implementation = CostSubmissionBody.class))),
        @ApiResponse(
                responseCode = "409",
                content =
                        @Content(
                                mediaType = "application/problem+json",
                                schema = @Schema(implementation = CostProblemBody.class)))
    })
    CostSubmissionBody submit(@PathVariable long id, @RequestHeader("Idempotency-Key") UUID key) {
        var warning = commands.submit(id);
        return CostSubmissionBody.of(warning.orElse(null));
    }

    @PostMapping("/batch-submit-for-finalization")
    @ApiResponse(
            responseCode = "200",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = CostStatementBatchBody.class)))
    CostStatementBatchBody submitBatch(
            @RequestHeader("Idempotency-Key") UUID key, @Valid @RequestBody CostStatementBatchRequests.Submit body) {
        return CostStatementBatchBody.of(batch.submit(body.statementIds()));
    }

    @PostMapping("/batch-finalize")
    @ApiResponse(
            responseCode = "200",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = CostStatementBatchBody.class)))
    CostStatementBatchBody finalizeBatch(
            @RequestHeader("Idempotency-Key") UUID key, @Valid @RequestBody CostStatementBatchRequests.Finalize body) {
        return CostStatementBatchBody.of(batch.finalizeAll(body.expectedTotals(), body.excessApprovalReason()));
    }

    @PostMapping("/{id}/return")
    @ApiResponse(responseCode = "200", content = @Content)
    ResponseEntity<Void> returnStatement(
            @PathVariable long id,
            @RequestHeader("Idempotency-Key") UUID key,
            @Valid @RequestBody ReturnStatement body) {
        commands.returnStatement(id, body.itemIds(), body.reason());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/finalize")
    @ApiResponses({
        @ApiResponse(responseCode = "200", content = @Content),
        @ApiResponse(
                responseCode = "409",
                content =
                        @Content(
                                mediaType = "application/problem+json",
                                schema = @Schema(implementation = CostProblemBody.class))),
        @ApiResponse(
                responseCode = "412",
                content =
                        @Content(
                                mediaType = "application/problem+json",
                                schema = @Schema(implementation = CostProblemBody.class)))
    })
    ResponseEntity<Void> finalizeStatement(
            @PathVariable long id,
            @RequestHeader("If-Match") String ifMatch,
            @RequestHeader("Idempotency-Key") UUID key,
            @Valid @RequestBody(required = false) FinalizeStatement body) {
        commands.finalizeStatement(id, ifMatch, body == null ? null : body.excessApprovalReason());
        return ResponseEntity.ok().build();
    }
}
