package com.eldercare.backend.incident.web;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.incident.internal.alert.service.AlertQueryService;
import com.eldercare.backend.incident.internal.incident.service.IncidentResidentQueries;
import com.eldercare.backend.incident.web.response.IncidentResidentResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code GET /alerts/{id}/resident}: tên, phòng, tầng của người cao tuổi trong cảnh báo, cho người xem được cảnh báo đó.
 * Nhân viên đến giúp không phụ trách người này không đọc được hồ sơ nên cần đường này (FR-044a).
 */
@RestController
@RequestMapping("/api/v1/alerts")
public class AlertResidentController {
    private final AlertQueryService alerts;
    private final IncidentResidentQueries residents;
    private final CurrentUser currentUser;

    public AlertResidentController(
            AlertQueryService alerts, IncidentResidentQueries residents, CurrentUser currentUser) {
        this.alerts = alerts;
        this.residents = residents;
        this.currentUser = currentUser;
    }

    @GetMapping("/{id}/resident")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(
            responseCode = "404",
            description = "Không xem được cảnh báo hoặc cảnh báo chưa gắn người",
            content = @Content)
    public IncidentResidentResponse resident(@PathVariable long id) {
        // detail() kiểm quyền và phạm vi xem cảnh báo (kể cả CaregiverAlertGuard)
        Long residentId = alerts.detail(id, currentUser).alert().residentId();
        if (residentId == null) throw new NotFoundException();
        return residents
                .identification(residentId)
                .map(IncidentResidentResponse::of)
                .orElseThrow(NotFoundException::new);
    }
}
