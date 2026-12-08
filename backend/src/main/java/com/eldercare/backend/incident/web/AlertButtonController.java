package com.eldercare.backend.incident.web;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.incident.internal.alert.service.FixedButtonAdminService;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Quản lý nút khẩn cấp cố định (cần phiên đăng nhập). Đường dẫn tách khỏi {@code /fixed-buttons/**} vì đường đó bỏ qua
 * phiên cho chính nút bấm.
 */
@RestController
@RequestMapping("/api/v1/alert-buttons")
public class AlertButtonController {
    public record NewAlertButton(
            @NotNull Long floorAreaId,
            @NotBlank @Size(max = 200) String locationLabel) {}

    public record AlertButtonState(@NotNull Boolean active) {}

    private final FixedButtonAdminService buttons;
    private final CurrentUser currentUser;

    public AlertButtonController(FixedButtonAdminService buttons, CurrentUser currentUser) {
        this.buttons = buttons;
        this.currentUser = currentUser;
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "403", description = "Không phải Quản lý viện", content = @Content)
    public FixedButtonAdminService.AlertButtonOverview list() {
        return buttons.overview(currentUser);
    }

    @PostMapping
    @ApiResponse(responseCode = "201", description = "Đã thêm; khóa nút chỉ trả lần này")
    @ApiResponse(responseCode = "403", description = "Không phải Quản lý viện", content = @Content)
    public ResponseEntity<FixedButtonAdminService.AlertButtonAdded> add(@Valid @RequestBody NewAlertButton body) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(buttons.add(currentUser, body.floorAreaId(), body.locationLabel()));
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "204", description = "Đã bật hoặc tắt", content = @Content)
    @ApiResponse(responseCode = "403", description = "Không phải Quản lý viện", content = @Content)
    @ApiResponse(responseCode = "404", description = "Không có nút này", content = @Content)
    public ResponseEntity<Void> setActive(@PathVariable long id, @Valid @RequestBody AlertButtonState body) {
        buttons.setActive(currentUser, id, body.active());
        return ResponseEntity.noContent().build();
    }
}
