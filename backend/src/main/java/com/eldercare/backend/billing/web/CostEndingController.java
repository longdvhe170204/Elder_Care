package com.eldercare.backend.billing.web;

import com.eldercare.backend.billing.internal.item.service.CostQueries;
import com.eldercare.backend.billing.web.response.CostEndingListBody;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Q-556: chi phí cho lần thanh toán cuối khi kết thúc lưu trú, mọi kỳ của lần gom; bảng kê PDF cho người thân đối chiếu. */
@RestController
@RequestMapping("/api/v1/costs/residents/{residentId}/ending-costs")
class CostEndingController {
    private final CostQueries queries;

    CostEndingController(CostQueries queries) {
        this.queries = queries;
    }

    @GetMapping
    @ApiResponse(
            responseCode = "200",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = CostEndingListBody.class)))
    CostEndingListBody list(@PathVariable long residentId) {
        return CostEndingListBody.of(residentId, queries.endingCosts(residentId));
    }

    @GetMapping("/file")
    @ApiResponse(
            responseCode = "200",
            content =
                    @Content(
                            mediaType = MediaType.APPLICATION_PDF_VALUE,
                            schema = @Schema(type = "string", format = "binary")))
    ResponseEntity<byte[]> file(@PathVariable long residentId) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).body(queries.endingCostsFile(residentId));
    }
}
