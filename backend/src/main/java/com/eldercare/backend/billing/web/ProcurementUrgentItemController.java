package com.eldercare.backend.billing.web;

import com.eldercare.backend.billing.internal.procurement.domain.UrgentItem;
import com.eldercare.backend.billing.internal.procurement.service.UrgentItemService;
import com.eldercare.backend.billing.web.request.UrgentItemWrite;
import com.eldercare.backend.billing.web.response.ProcurementProblemBody;
import com.eldercare.backend.billing.web.response.UrgentItemResponse;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.NotFoundException;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.util.List;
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

/** 019 FR-008e (api-019 tag procurement-requests; BR-M11-24, Q-464): bảng Hàng được phép mua gấp của từng bộ phận. */
@RestController
@RequestMapping("/api/v1/procurement-urgent-items")
public class ProcurementUrgentItemController {
    private final UrgentItemService items;

    public ProcurementUrgentItemController(UrgentItemService items) {
        this.items = items;
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(
            responseCode = "403",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProcurementProblemBody.class)))
    public List<UrgentItemResponse> list(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) @Parameter(schema = @Schema(allowableValues = {"ACTIVE", "INACTIVE"}))
                    String status) {
        return items.list(departmentId, status(status)).stream()
                .map(item -> UrgentItemResponse.of(item, items.allowedCommands(item)))
                .toList();
    }

    @PostMapping
    @ApiResponse(responseCode = "201", description = "OK")
    @ApiResponse(
            responseCode = "403",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProcurementProblemBody.class)))
    @ApiResponse(
            responseCode = "409",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProcurementProblemBody.class)))
    @ApiResponse(
            responseCode = "422",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProcurementProblemBody.class)))
    public ResponseEntity<UrgentItemResponse> create(
            @RequestHeader("Idempotency-Key") String key, @RequestBody UrgentItemWrite body) {
        var created = items.create(UrgentItemService.target(null), body.input());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(UrgentItemResponse.of(created, items.allowedCommands(created)));
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(
            responseCode = "403",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProcurementProblemBody.class)))
    @ApiResponse(
            responseCode = "409",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProcurementProblemBody.class)))
    @ApiResponse(
            responseCode = "412",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProcurementProblemBody.class)))
    public void update(
            @PathVariable long id,
            @RequestHeader("If-Match") String ifMatch,
            @RequestHeader("Idempotency-Key") String key,
            @RequestBody UrgentItemWrite body) {
        items.update(UrgentItemService.target(id), id, ifMatch, body.input());
    }

    @PostMapping("/{id}/{command}")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(
            responseCode = "403",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProcurementProblemBody.class)))
    @ApiResponse(
            responseCode = "409",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProcurementProblemBody.class)))
    @ApiResponse(
            responseCode = "412",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProcurementProblemBody.class)))
    public void command(
            @PathVariable long id,
            @PathVariable @Parameter(schema = @Schema(allowableValues = {"deactivate", "activate"})) String command,
            @RequestHeader("If-Match") String ifMatch,
            @RequestHeader("Idempotency-Key") String key) {
        var target = UrgentItemService.target(id);
        switch (command) {
            case "deactivate" -> items.deactivate(target, id, ifMatch);
            case "activate" -> items.activate(target, id, ifMatch);
            default -> throw new NotFoundException();
        }
    }

    private static UrgentItem.Status status(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return UrgentItem.Status.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new InvalidValueException("Trạng thái không hợp lệ");
        }
    }
}
