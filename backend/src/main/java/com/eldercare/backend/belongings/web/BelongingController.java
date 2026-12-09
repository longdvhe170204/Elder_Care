package com.eldercare.backend.belongings.web;

import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.belongings.api.dto.BelongingStatus;
import com.eldercare.backend.belongings.internal.belonging.service.BelongingDocuments;
import com.eldercare.backend.belongings.internal.belonging.service.BelongingHandoverService;
import com.eldercare.backend.belongings.internal.belonging.service.BelongingPeople;
import com.eldercare.backend.belongings.internal.belonging.service.BelongingQueries;
import com.eldercare.backend.belongings.internal.belonging.service.IntakeService;
import com.eldercare.backend.belongings.internal.consent.service.SelfCustodyConsentService;
import com.eldercare.backend.belongings.internal.ending.service.BelongingEndingService;
import com.eldercare.backend.belongings.internal.incident.service.BelongingIncidentLinks;
import com.eldercare.backend.belongings.web.request.BelongingIntakeRequest;
import com.eldercare.backend.belongings.web.request.HandoverRequest;
import com.eldercare.backend.belongings.web.response.BelongingCustodianResponse;
import com.eldercare.backend.belongings.web.response.BelongingFamilyContactResponse;
import com.eldercare.backend.belongings.web.response.BelongingResponse;
import com.eldercare.backend.belongings.web.response.EndingConditionResponse;
import com.eldercare.backend.belongings.web.response.HandoverRefResponse;
import com.eldercare.backend.belongings.web.response.HandoverResponse;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.web.ProblemBody;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Đồ gửi của người cao tuổi, Tiếp nhận, chi tiết, bàn giao (013 T011, T015; api-013 tag {@code belongings}). */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "belongings")
class BelongingController {

    private static final String ENTITY = "M12.BELONGING";

    private final IntakeService intake;
    private final BelongingHandoverService handovers;
    private final BelongingIncidentLinks incidentLinks;
    private final BelongingQueries queries;
    private final BelongingEndingService endings;
    private final SelfCustodyConsentService consents;
    private final BelongingPeople people;
    private final BelongingDocuments documents;

    BelongingController(
            IntakeService intake,
            BelongingHandoverService handovers,
            BelongingIncidentLinks incidentLinks,
            BelongingQueries queries,
            BelongingEndingService endings,
            SelfCustodyConsentService consents,
            BelongingPeople people,
            BelongingDocuments documents) {
        this.intake = intake;
        this.handovers = handovers;
        this.incidentLinks = incidentLinks;
        this.queries = queries;
        this.endings = endings;
        this.consents = consents;
        this.people = people;
        this.documents = documents;
    }

    /** Điều kiện (b) kết thúc lưu trú và mục "xử lý đồ gửi" kèm căn cứ (FR-025, FR-026). */
    @GetMapping("/residents/{residentId}/belongings/ending-condition")
    @ApiResponse(responseCode = "200", description = "OK", content = @Content)
    EndingConditionResponse endingCondition(@PathVariable long residentId) {
        return EndingConditionResponse.of(endings.ending(new Target(ENTITY, null, residentId, null)));
    }

    @GetMapping("/residents/{residentId}/belongings")
    List<BelongingResponse> ofResident(
            @PathVariable long residentId, @RequestParam(name = "status", required = false) String status) {
        BelongingStatus wanted;
        try {
            wanted = status == null ? null : BelongingStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(HttpStatus.UNPROCESSABLE_CONTENT, "INVALID_VALUE", "Trạng thái không hợp lệ");
        }
        var names = people.names();
        return queries.ofResident(new Target(ENTITY, null, residentId, null), wanted).stream()
                .map(b -> BelongingResponse.of(b, names))
                .toList();
    }

    @PostMapping("/residents/{residentId}/belongings")
    @ApiResponse(
            responseCode = "409",
            description = "Lỗi",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemBody.class)))
    @ApiResponse(
            responseCode = "422",
            description = "Lỗi",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemBody.class)))
    @ResponseStatus(HttpStatus.CREATED)
    BelongingResponse intake(
            @PathVariable long residentId,
            @RequestHeader(name = "Idempotency-Key", required = false) UUID idempotencyKey,
            @RequestBody BelongingIntakeRequest body) {
        var command = body.toCommand(residentId);
        if (command == null) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "INVALID_VALUE",
                    "Thiếu loại đồ, mô tả, tình trạng, người giao hoặc thời điểm");
        }
        return BelongingResponse.of(intake.intake(new Target(ENTITY, null, residentId, null), command), people.names());
    }

    @GetMapping("/belongings/{id}")
    BelongingResponse.Detail detail(@PathVariable long id) {
        return BelongingResponse.Detail.of(
                queries.detail(id), consents.effectiveOf(id).orElse(null), people.names());
    }

    /** Người thân có quan hệ Hiệu lực để chọn theo tên (FR-033 (b), Q-503). */
    @GetMapping("/residents/{residentId}/belongings/family-contacts")
    List<BelongingFamilyContactResponse> familyContacts(@PathVariable long residentId) {
        return people.familyContacts(new Target(ENTITY, null, residentId, null)).stream()
                .map(BelongingFamilyContactResponse::of)
                .toList();
    }

    /** Hành chính, Điều dưỡng đang làm việc nhận giữ đồ được (FR-033 (a), Q-503). */
    @GetMapping("/belongings/custodians")
    List<BelongingCustodianResponse> custodians() {
        return people.custodians().stream().map(BelongingCustodianResponse::of).toList();
    }

    /** Giấy đồng ý cho người cao tuổi tự giữ đồ, PDF để người đại diện ký (FR-034 (b), Q-503). */
    @GetMapping("/belongings/{id}/self-custody-consent-document")
    @ApiResponse(
            responseCode = "200",
            description = "OK",
            content =
                    @Content(
                            mediaType = MediaType.APPLICATION_PDF_VALUE,
                            schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(
            responseCode = "404",
            description = "Lỗi",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemBody.class)))
    ResponseEntity<byte[]> consentDocument(@PathVariable long id) {
        return pdf(documents.consentForm(id), "giay-dong-y-tu-giu-do.pdf");
    }

    static ResponseEntity<byte[]> pdf(byte[] body, String fileName) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(fileName)
                                .build()
                                .toString())
                .body(body);
    }

    /** Đồ, người cao tuổi của một bản ghi bàn giao, để mở đồ từ thông báo (api-013 bổ sung 2026-11-23). */
    @GetMapping("/belongings/handovers/{id}")
    @ApiResponse(
            responseCode = "200",
            description = "OK",
            content = @Content(schema = @Schema(implementation = HandoverRefResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Lỗi",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemBody.class)))
    HandoverRefResponse handoverRef(@PathVariable long id) {
        return HandoverRefResponse.of(queries.handoverRef(id));
    }

    @PostMapping("/belongings/handovers")
    @ApiResponse(
            responseCode = "409",
            description = "Lỗi",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemBody.class)))
    @ApiResponse(
            responseCode = "422",
            description = "Lỗi",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemBody.class)))
    @ApiResponse(responseCode = "200", description = "OK", content = @Content)
    HandoverResponse handover(
            @RequestHeader(name = "Idempotency-Key", required = false) UUID idempotencyKey,
            @RequestBody HandoverRequest body) {
        var command = body.toCommand();
        if (command == null) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT, "INVALID_VALUE", "Thiếu loại bàn giao hoặc đồ, phiên bản");
        }
        long residentId = queries.residentOf(body.belongingIds());
        return HandoverResponse.of(handovers.handover(new Target(ENTITY, null, residentId, null), command));
    }

    /** Liên kết sự cố ghi sau với bản ghi Báo thất lạc, Ghi hư hỏng; một lần (FR-021, FR-024). */
    @PostMapping("/belongings/handovers/{id}/link-incident")
    @ApiResponse(responseCode = "200", description = "OK", content = @Content)
    @ApiResponse(
            responseCode = "409",
            description = "Lỗi",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemBody.class)))
    void linkIncident(
            @PathVariable long id,
            @RequestHeader(name = "Idempotency-Key", required = false) UUID idempotencyKey,
            @RequestBody LinkIncidentRequest body) {
        if (body == null || body.incidentId() == null) {
            throw new BusinessException(HttpStatus.UNPROCESSABLE_CONTENT, "INVALID_VALUE", "Thiếu mã sự cố");
        }
        incidentLinks.link(new Target(ENTITY, null, incidentLinks.residentOf(id), null), id, body.incidentId());
    }

    record LinkIncidentRequest(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            Long incidentId) {}

    @GetMapping("/staff/{staffId}/held-belongings")
    List<BelongingResponse> heldBelongings(@PathVariable long staffId) {
        var names = people.names();
        return queries.heldValuableBy(staffId).stream()
                .map(b -> BelongingResponse.of(b, names))
                .toList();
    }
}
