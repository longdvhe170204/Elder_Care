package com.eldercare.backend.admission.web;

import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.admission.api.dto.ContractStatus;
import com.eldercare.backend.admission.internal.change.service.ResidencyChangeService;
import com.eldercare.backend.admission.internal.contract.domain.Contract;
import com.eldercare.backend.admission.internal.contract.service.ContractReadService;
import com.eldercare.backend.admission.internal.contract.service.ContractService;
import com.eldercare.backend.admission.internal.deposit.service.DepositViewService;
import com.eldercare.backend.admission.web.request.ContractInputBody;
import com.eldercare.backend.admission.web.request.ReasonBody;
import com.eldercare.backend.admission.web.request.RecordSignedBody;
import com.eldercare.backend.admission.web.response.AddendumBody;
import com.eldercare.backend.admission.web.response.ApprovalRequestRefBody;
import com.eldercare.backend.admission.web.response.ContractBody;
import com.eldercare.backend.admission.web.response.ContractContentBody;
import com.eldercare.backend.admission.web.response.ContractResultBody;
import com.eldercare.backend.admission.web.response.DepositBody;
import com.eldercare.backend.admission.web.response.NonStandardTermBody;
import com.eldercare.backend.common.error.web.ProblemBody;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.web.VersionEtag;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
 * Hợp đồng lưu trú (004 US3; contracts/api-004.yaml, tag {@code contracts}). Mọi logic và kiểm quyền ở service. Trạng thái
 * đặt cọc ({@code GET /contracts/{id}/deposit}) do 017 tính, controller chỉ đọc; phụ lục chỉ do yêu cầu thay đổi lưu trú đã
 * duyệt tạo (user story 5) nên chỉ có endpoint đọc.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "contracts")
class ContractController {

    private static final String PROBLEM = "application/problem+json";

    private final ContractService contracts;
    private final ContractReadService reads;
    private final DepositViewService deposits;
    private final ResidencyChangeService changes;
    private final BusinessTime time;

    ContractController(
            ContractService contracts,
            ContractReadService reads,
            DepositViewService deposits,
            ResidencyChangeService changes,
            BusinessTime time) {
        this.contracts = contracts;
        this.reads = reads;
        this.deposits = deposits;
        this.changes = changes;
        this.time = time;
    }

    /** Kèm loại lưu trú, mức chăm sóc theo phiên bản đang hiệu lực hôm nay (kiểm thử BF-08 2026-12-14). */
    private ContractBody withCurrent(Contract contract) {
        ContractBody body = ContractBody.of(contract);
        return reads.currentContent(contract, time.today())
                .map(v -> body.withCurrent(
                        v.content().path("residenceType").isString()
                                ? ResidenceType.valueOf(
                                        v.content().get("residenceType").asString())
                                : null,
                        v.content().path("careLevel").isString()
                                ? CareLevel.valueOf(v.content().get("careLevel").asString())
                                : null))
                .orElse(body);
    }

    @GetMapping("/contracts")
    List<ContractBody> list(
            @RequestParam(name = "residentId", required = false) Long residentId,
            @RequestParam(name = "status", required = false) Set<ContractStatus> status,
            @RequestParam(name = "overdue", required = false) Boolean overdue) {
        return contracts.list(Target.UNSPECIFIED, residentId, status, overdue).stream()
                .map(this::withCurrent)
                .toList();
    }

    @PostMapping("/contracts")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Đã lập"),
        @ApiResponse(
                responseCode = "409",
                description = "REPRESENTATIVE_REQUIRED, RESIDENT_NOT_ELIGIBLE_FOR_CONTRACT",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    ResponseEntity<ContractResultBody> create(
            @RequestHeader(name = "Idempotency-Key", required = false) UUID idempotencyKey,
            @Valid @RequestBody ContractInputBody body) {
        ContractService.Result result =
                contracts.create(ContractService.targetForResident(body.residentId()), body.content());
        return ResponseEntity.status(HttpStatus.CREATED)
                .eTag(VersionEtag.of(result.contract().version()))
                .body(ContractResultBody.of(result));
    }

    @GetMapping("/contracts/{id}")
    ResponseEntity<ContractBody> get(@PathVariable long id) {
        Contract contract = contracts.get(contracts.targetOf(id), id);
        return ResponseEntity.ok().eTag(VersionEtag.of(contract.version())).body(withCurrent(contract));
    }

    @PutMapping("/contracts/{id}")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(
                responseCode = "409",
                description = "CONTRACT_LOCKED",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "412",
                description = "If-Match không khớp",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    ResponseEntity<ContractResultBody> update(
            @PathVariable long id,
            @RequestHeader(name = "If-Match", required = false) String ifMatch,
            @RequestHeader(name = "Idempotency-Key", required = false) UUID idempotencyKey,
            @Valid @RequestBody ContractInputBody body) {
        ContractService.Result result =
                contracts.update(contracts.targetOf(id), id, ifMatch, body.residentId(), body.content());
        return ResponseEntity.ok()
                .eTag(VersionEtag.of(result.contract().version()))
                .body(ContractResultBody.of(result));
    }

    @GetMapping("/contracts/{id}/non-standard-terms")
    List<NonStandardTermBody> nonStandardTerms(@PathVariable long id) {
        return contracts.nonStandardTerms(contracts.targetOf(id), id).stream()
                .map(NonStandardTermBody::of)
                .toList();
    }

    @PostMapping("/contracts/{id}/submit-terms-for-approval")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Đã lập yêu cầu"),
        @ApiResponse(
                responseCode = "409",
                description = "NO_NON_STANDARD_TERMS, CONTRACT_LOCKED, INVALID_TRANSITION",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    ResponseEntity<ApprovalRequestRefBody> submitTermsForApproval(
            @PathVariable long id,
            @RequestHeader(name = "Idempotency-Key", required = false) UUID idempotencyKey,
            @Valid @RequestBody ReasonBody body) {
        var request = contracts.submitTermsForApproval(contracts.targetOf(id), id, body.reason());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApprovalRequestRefBody.of(request));
    }

    @GetMapping("/contracts/{id}/document")
    @ApiResponses({
        @ApiResponse(
                responseCode = "200",
                description = "Bản hợp đồng PDF để in, ký (Q-482)",
                content =
                        @Content(
                                mediaType = MediaType.APPLICATION_PDF_VALUE,
                                schema = @Schema(type = "string", format = "binary"))),
        @ApiResponse(
                responseCode = "409",
                description = "CONDITION_NOT_MET, INVALID_TRANSITION",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    ResponseEntity<byte[]> document(@PathVariable long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .body(contracts.document(contracts.targetOf(id), id));
    }

    @PostMapping("/contracts/{id}/record-signed")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(
                responseCode = "409",
                description = "CONDITION_NOT_MET, INVALID_TRANSITION, CONTRACT_OVERLAP, INVALID_SIGNING_REPRESENTATIVE",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "422",
                description = "Thiếu ngày ký, người đại diện hoặc bản scan",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    ContractResultBody recordSigned(
            @PathVariable long id,
            @RequestHeader(name = "Idempotency-Key", required = false) UUID idempotencyKey,
            @Valid @RequestBody RecordSignedBody body) {
        return ContractResultBody.of(contracts.recordSigned(
                contracts.targetOf(id), id, body.signedDate(), body.signingRepresentativeId(), body.scanFileId()));
    }

    @PostMapping("/contracts/{id}/cancel")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK", content = @Content),
        @ApiResponse(
                responseCode = "409",
                description = "INVALID_TRANSITION",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    ResponseEntity<Void> cancel(
            @PathVariable long id,
            @RequestHeader(name = "Idempotency-Key", required = false) UUID idempotencyKey,
            @Valid @RequestBody ReasonBody body) {
        contracts.cancel(contracts.targetOf(id), id, body.reason());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/contracts/{id}/content")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(
                responseCode = "404",
                description = "Hợp đồng chưa ký hoặc ngày trước ngày bắt đầu",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    ContractContentBody content(
            @PathVariable long id,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        Target target = contracts.targetOf(id);
        return ContractContentBody.of(reads.contentOf(target, id, date), target.residentId());
    }

    @GetMapping("/contracts/{id}/addenda")
    List<AddendumBody> addenda(@PathVariable long id) {
        Contract contract = contracts.get(contracts.targetOf(id), id);
        return changes.addendaOf(contracts.targetOf(id), id).stream()
                .map(addendum -> AddendumBody.of(addendum, contract.residentId()))
                .toList();
    }

    @GetMapping("/contracts/{id}/deposit")
    DepositBody deposit(@PathVariable long id) {
        contracts.get(contracts.targetOf(id), id);
        return DepositBody.of(deposits.view(id));
    }
}
