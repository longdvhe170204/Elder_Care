package com.eldercare.backend.care.web;

import com.eldercare.backend.care.internal.task.service.CareMonthPlanning;
import com.eldercare.backend.care.internal.task.service.CareTaskService;
import com.eldercare.backend.care.web.request.CareWeekPlanRequest;
import com.eldercare.backend.care.web.response.CareMonthCopyResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.web.bind.annotation.*;

/** Lập theo tuần (chủ dự án 2026-11-30): lập một mục kế hoạch cho mọi ca đã công bố của tầng trong tuần chứa ca. */
@RestController
@RequestMapping("/api/v1/shifts/{shiftId}/care-tasks/plan-week")
public class CareWeekPlanningController {
    private final CareMonthPlanning planning;
    private final CareTaskService commands;

    public CareWeekPlanningController(CareMonthPlanning planning, CareTaskService commands) {
        this.planning = planning;
        this.commands = commands;
    }

    @PostMapping
    @ApiResponse(responseCode = "200", description = "OK")
    public CareMonthCopyResponse planWeek(
            @PathVariable long shiftId,
            @RequestHeader("Idempotency-Key") String key,
            @RequestBody CareWeekPlanRequest body) {
        var result = planning.copyWeek(
                commands.shiftTarget(shiftId),
                shiftId,
                body.residentId(),
                body.planItemId(),
                body.plannedAt(),
                body.performerId());
        return new CareMonthCopyResponse(result.created(), result.skipped(), result.shifts());
    }
}
