package com.eldercare.backend.care.web;

import com.eldercare.backend.care.internal.task.service.CareTaskService;
import com.eldercare.backend.care.internal.task.service.CareWeekPlanning;
import com.eldercare.backend.care.web.request.CareWeekDraftRequest;
import com.eldercare.backend.care.web.response.CareMonthCopyResponse;
import com.eldercare.backend.care.web.response.CareMonthDraftResponse;
import com.eldercare.backend.care.web.response.CareMonthPublishResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

/** Q-475 (sửa Q-453, FR-054): Trưởng tầng lập công việc mỗi tuần một lần, Nháp rồi Công bố. */
@RestController
@RequestMapping("/api/v1/care-tasks/week-drafts")
public class CareWeekDraftController {
    private final CareWeekPlanning weeks;
    private final CareTaskService commands;

    public CareWeekDraftController(CareWeekPlanning weeks, CareTaskService commands) {
        this.weeks = weeks;
        this.commands = commands;
    }

    @PostMapping
    @ApiResponse(responseCode = "200", description = "OK")
    public CareMonthCopyResponse copy(
            @RequestHeader("Idempotency-Key") String key, @RequestBody CareWeekDraftRequest body) {
        var result = weeks.copyFromPlans(
                CareWeekPlanning.floorTarget(body.floorAreaId()), body.floorAreaId(), body.weekStart());
        return new CareMonthCopyResponse(result.created(), result.skipped(), result.shifts());
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "OK")
    public List<CareMonthDraftResponse> drafts(
            @RequestParam long floorAreaId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart) {
        return weeks.drafts(CareWeekPlanning.floorTarget(floorAreaId), floorAreaId, weekStart).stream()
                .map(CareMonthDraftResponse::of)
                .toList();
    }

    @PostMapping("/publish")
    @ApiResponse(responseCode = "200", description = "OK")
    public CareMonthPublishResponse publish(
            @RequestHeader("Idempotency-Key") String key, @RequestBody CareWeekDraftRequest body) {
        return new CareMonthPublishResponse(
                weeks.publish(CareWeekPlanning.floorTarget(body.floorAreaId()), body.floorAreaId(), body.weekStart()));
    }

    @PostMapping("/{id}/discard")
    @ApiResponse(responseCode = "200", description = "OK")
    public void discard(@PathVariable long id, @RequestHeader("Idempotency-Key") String key) {
        weeks.discard(commands.target(id), id);
    }
}
