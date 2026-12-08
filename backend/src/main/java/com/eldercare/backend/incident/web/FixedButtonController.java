package com.eldercare.backend.incident.web;

import com.eldercare.backend.incident.internal.alert.service.FixedButtonService;
import com.eldercare.backend.incident.web.response.M05ProblemBody;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Nút bấm cố định tại chỗ: không cần phiên, xác thực bằng khóa bí mật của nút ở header {@code X-Button-Key}. */
@RestController
@RequestMapping("/api/v1/fixed-buttons")
public class FixedButtonController {
    private static final String PROBLEM = "application/problem+json";

    private final FixedButtonService buttons;

    public FixedButtonController(FixedButtonService buttons) {
        this.buttons = buttons;
    }

    @PostMapping("/press")
    @ApiResponse(responseCode = "201", description = "Đã gửi")
    @ApiResponse(
            responseCode = "401",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = M05ProblemBody.class)))
    public ResponseEntity<FixedButtonService.Status> press(
            @RequestHeader(value = "X-Button-Key", required = false) String key,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return ResponseEntity.status(HttpStatus.CREATED).body(buttons.press(key, idempotencyKey));
    }

    @GetMapping("/current")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "204", description = "Không còn cảnh báo đang mở", content = @Content)
    @ApiResponse(
            responseCode = "401",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = M05ProblemBody.class)))
    public ResponseEntity<FixedButtonService.Status> current(
            @RequestHeader(value = "X-Button-Key", required = false) String key) {
        return buttons.current(key)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
