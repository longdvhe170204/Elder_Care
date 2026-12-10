package com.eldercare.backend.staffing.web;

import com.eldercare.backend.common.Reason;
import com.eldercare.backend.staffing.internal.shift.service.ShiftImportService;
import com.eldercare.backend.staffing.web.response.M09ProblemBody;
import com.eldercare.backend.staffing.web.response.ShiftImportResponses;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import java.io.IOException;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** Import lịch ca bằng Excel (thay theo file, Q-513), xuất Excel lịch tháng; không lưu file gốc, 409 trả bảng xem trước. */
@RestController
@RequestMapping("/api/v1/shift-schedules/{id}")
class ShiftImportController {
    private final ShiftImportService service;
    private final com.eldercare.backend.staffing.internal.shift.service.ShiftScheduleService schedules;

    ShiftImportController(
            ShiftImportService service,
            com.eldercare.backend.staffing.internal.shift.service.ShiftScheduleService schedules) {
        this.service = service;
        this.schedules = schedules;
    }

    /** Q-513: xuất Excel lịch tháng để xem, cùng dạng file import. */
    @GetMapping(value = "/export", produces = ShiftImportService.MIME)
    @ApiResponses({
        @ApiResponse(
                responseCode = "200",
                content =
                        @Content(
                                mediaType = ShiftImportService.MIME,
                                schema = @Schema(type = "string", format = "binary"))),
        @ApiResponse(
                responseCode = "403",
                content =
                        @Content(
                                mediaType = "application/problem+json",
                                schema = @Schema(implementation = M09ProblemBody.class)))
    })
    ResponseEntity<byte[]> export(@PathVariable long id) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=shift-schedule-" + id + ".xlsx")
                .contentType(MediaType.parseMediaType(ShiftImportService.MIME))
                .body(service.export(id, schedules.targetOfSchedule(id)));
    }

    @GetMapping(value = "/import/template", produces = ShiftImportService.MIME)
    @ApiResponses({
        @ApiResponse(
                responseCode = "200",
                content =
                        @Content(
                                mediaType = ShiftImportService.MIME,
                                schema = @Schema(type = "string", format = "binary"))),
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
    ResponseEntity<byte[]> template(@PathVariable long id) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=shift-schedule-" + id + ".xlsx")
                .contentType(MediaType.parseMediaType(ShiftImportService.MIME))
                .body(service.template(id, schedules.targetOfSchedule(id)));
    }

    @PostMapping(
            value = "/import/preview",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @ApiResponses({
        @ApiResponse(
                responseCode = "200",
                content =
                        @Content(
                                mediaType = "application/json",
                                schema = @Schema(implementation = ShiftImportResponses.Preview.class))),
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
                                schema = @Schema(implementation = M09ProblemBody.class))),
        @ApiResponse(
                responseCode = "422",
                content =
                        @Content(
                                mediaType = "application/problem+json",
                                schema = @Schema(implementation = M09ProblemBody.class)))
    })
    ShiftImportResponses.Preview preview(@PathVariable long id, @RequestPart("file") MultipartFile file)
            throws IOException {
        return ShiftImportResponses.Preview.of(service.preview(
                id,
                file.getOriginalFilename(),
                file.getContentType(),
                file.getBytes(),
                schedules.targetOfSchedule(id)));
    }

    @PostMapping(
            value = "/import/confirm",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @ApiResponses({
        @ApiResponse(
                responseCode = "201",
                content =
                        @Content(
                                mediaType = "application/json",
                                schema = @Schema(implementation = ShiftImportResponses.Result.class))),
        @ApiResponse(
                responseCode = "409",
                content =
                        @Content(
                                mediaType = "application/json",
                                schema = @Schema(implementation = ShiftImportResponses.Preview.class))),
        @ApiResponse(
                responseCode = "403",
                content =
                        @Content(
                                mediaType = "application/problem+json",
                                schema = @Schema(implementation = M09ProblemBody.class))),
        @ApiResponse(
                responseCode = "422",
                content =
                        @Content(
                                mediaType = "application/problem+json",
                                schema = @Schema(implementation = M09ProblemBody.class)))
    })
    ResponseEntity<?> confirm(
            @PathVariable long id,
            @RequestHeader("Idempotency-Key") UUID key,
            @RequestPart("file") MultipartFile file,
            @RequestPart(value = "confirmWarnings", required = false) @Schema(type = "boolean") String confirmWarnings,
            @RequestPart(value = "reason", required = false) String reason)
            throws IOException {
        try {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ShiftImportResponses.Result.of(service.confirm(
                            id,
                            file.getOriginalFilename(),
                            file.getContentType(),
                            file.getBytes(),
                            Boolean.parseBoolean(confirmWarnings),
                            reason == null || reason.isBlank() ? null : Reason.of(reason),
                            schedules.targetOfSchedule(id))));
        } catch (ShiftImportService.Rejected rejected) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(ShiftImportResponses.Preview.of(rejected.preview()));
        }
    }
}
