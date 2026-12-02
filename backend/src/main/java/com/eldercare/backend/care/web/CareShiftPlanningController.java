package com.eldercare.backend.care.web;

import com.eldercare.backend.care.internal.task.service.CareTaskService;
import com.eldercare.backend.care.internal.task.service.CareWeekPlanning;
import com.eldercare.backend.care.web.response.CareMonthCopyResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.web.bind.annotation.*;

/** Q-478: "Gửi" ở màn Phân công chăm sóc trong ca, lập việc của ca từ kế hoạch theo người phụ trách đã phân. */
@RestController
@RequestMapping("/api/v1/shifts/{shiftId}/care-tasks/plan-from-care-plans")
public class CareShiftPlanningController {
    private final CareWeekPlanning planning;
    private final CareTaskService commands;

    public CareShiftPlanningController(CareWeekPlanning planning, CareTaskService commands) {
        this.planning = planning;
        this.commands = commands;
    }

    @PostMapping
    @ApiResponse(responseCode = "200", description = "OK")
    public CareMonthCopyResponse planShift(@PathVariable long shiftId, @RequestHeader("Idempotency-Key") String key) {
        var result = planning.planShift(commands.shiftTarget(shiftId), shiftId);
        return new CareMonthCopyResponse(result.created(), result.skipped(), result.shifts());
    }
}
