package com.eldercare.backend.incident.web;

import com.eldercare.backend.incident.internal.alert.service.SosOutsideQueries;
import com.eldercare.backend.incident.web.response.M05ProblemBody;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Người liên hệ chính xem vị trí lúc cụ bấm SOS khi không ở viện (mở từ thông báo; chỉ đọc). */
@RestController
@RequestMapping("/api/v1/family-portal/sos-outside")
@Tag(name = "family-portal")
class SosOutsideController {
    private final SosOutsideQueries queries;

    SosOutsideController(SosOutsideQueries queries) {
        this.queries = queries;
    }

    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(
            responseCode = "403",
            description = "Lỗi",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = M05ProblemBody.class)))
    @GetMapping("/{id}")
    SosOutsideQueries.View view(@PathVariable long id) {
        return queries.view(id);
    }
}
