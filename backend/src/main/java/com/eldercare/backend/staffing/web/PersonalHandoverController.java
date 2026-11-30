package com.eldercare.backend.staffing.web;

import com.eldercare.backend.staffing.internal.handover.service.PersonalHandoverService;
import com.eldercare.backend.staffing.web.response.M09ProblemBody;
import com.eldercare.backend.staffing.web.response.PersonalHandoverBody;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Q-467: bàn giao việc còn lại giữa ca; quyền và transaction ở PersonalHandoverService. */
@RestController
@RequestMapping("/api/v1")
class PersonalHandoverController {
    private final PersonalHandoverService service;

    PersonalHandoverController(PersonalHandoverService service) {
        this.service = service;
    }

    @PostMapping("/shifts/{id}/personal-handover")
    @ApiResponses({
        @ApiResponse(
                responseCode = "201",
                content =
                        @Content(
                                mediaType = "application/json",
                                schema = @Schema(implementation = PersonalHandoverBody.class))),
        @ApiResponse(
                responseCode = "403",
                content =
                        @Content(
                                mediaType = "application/problem+json",
                                schema = @Schema(implementation = M09ProblemBody.class))),
        @ApiResponse(
                responseCode = "409",
                content =
                        @Content(
                                mediaType = "application/problem+json",
                                schema = @Schema(implementation = M09ProblemBody.class)))
    })
    ResponseEntity<PersonalHandoverBody> give(@PathVariable long id, @RequestHeader("Idempotency-Key") UUID key) {
        return ResponseEntity.status(HttpStatus.CREATED).body(PersonalHandoverBody.of(service.give(id)));
    }

    @DeleteMapping("/shifts/{id}/personal-handover")
    @ApiResponses({
        @ApiResponse(responseCode = "204", content = @Content),
        @ApiResponse(
                responseCode = "404",
                content =
                        @Content(
                                mediaType = "application/problem+json",
                                schema = @Schema(implementation = M09ProblemBody.class)))
    })
    ResponseEntity<Void> cancel(@PathVariable long id) {
        service.cancel(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/personal-handovers")
    @ApiResponses({
        @ApiResponse(
                responseCode = "200",
                content =
                        @Content(
                                mediaType = "application/json",
                                array = @ArraySchema(schema = @Schema(implementation = PersonalHandoverBody.class))))
    })
    List<PersonalHandoverBody> list() {
        return service.visible().stream().map(PersonalHandoverBody::of).toList();
    }

    @Schema(name = "PersonalHandoverApprovalInput")
    record ApprovalInput(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @Min(1)
            long staffId) {}

    @PostMapping("/personal-handovers/{key}/approve")
    @ApiResponses({
        @ApiResponse(responseCode = "200", content = @Content),
        @ApiResponse(
                responseCode = "403",
                content =
                        @Content(
                                mediaType = "application/problem+json",
                                schema = @Schema(implementation = M09ProblemBody.class))),
        @ApiResponse(
                responseCode = "409",
                content =
                        @Content(
                                mediaType = "application/problem+json",
                                schema = @Schema(implementation = M09ProblemBody.class)))
    })
    ResponseEntity<Void> approve(
            @PathVariable String key,
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @Valid @RequestBody ApprovalInput input) {
        service.approve(key, input.staffId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/personal-handovers/{key}/receive")
    @ApiResponses({
        @ApiResponse(responseCode = "200", content = @Content),
        @ApiResponse(
                responseCode = "403",
                content =
                        @Content(
                                mediaType = "application/problem+json",
                                schema = @Schema(implementation = M09ProblemBody.class))),
        @ApiResponse(
                responseCode = "409",
                content =
                        @Content(
                                mediaType = "application/problem+json",
                                schema = @Schema(implementation = M09ProblemBody.class)))
    })
    ResponseEntity<Void> receive(@PathVariable String key, @RequestHeader("Idempotency-Key") UUID idempotencyKey) {
        service.receive(key);
        return ResponseEntity.ok().build();
    }
}
