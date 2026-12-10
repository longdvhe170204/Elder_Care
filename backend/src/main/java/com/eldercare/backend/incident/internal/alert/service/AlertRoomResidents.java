package com.eldercare.backend.incident.internal.alert.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.incident.internal.alert.persistence.AlertStore;
import com.eldercare.backend.incident.internal.alert.persistence.FixedButtonStore;
import com.eldercare.backend.incident.internal.incident.domain.IncidentResident;
import com.eldercare.backend.incident.internal.incident.service.IncidentResidentQueries;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gợi ý người cao tuổi khi gắn vào cảnh báo của nút khẩn cấp cố định (BF-06, đề xuất 2026-12-11): nếu nút được đặt trong
 * một phòng thì gợi ý các cụ đang ở phòng đó, để nhân viên chọn ngay không cần gõ tìm. Nút không gắn phòng thì không gợi ý.
 */
@Service
public class AlertRoomResidents {
    private static final String BUTTON_PREFIX = "FIXED_BUTTON:";
    private static final PermissionKey VIEW = new PermissionKey(Function.ALERT_HANDLING, Operation.VIEW);

    private final AlertStore alerts;
    private final FixedButtonStore buttons;
    private final PermissionApi permissions;
    private final IncidentResidentQueries residents;

    public AlertRoomResidents(
            AlertStore alerts, FixedButtonStore buttons, PermissionApi permissions, IncidentResidentQueries residents) {
        this.alerts = alerts;
        this.buttons = buttons;
        this.permissions = permissions;
        this.residents = residents;
    }

    @Transactional(readOnly = true)
    public List<IncidentResident> forAlert(long alertId, CurrentUser user) {
        var alert = alerts.findById(alertId).orElseThrow(NotFoundException::new);
        if (user.roles().stream().noneMatch(AlertHandlingService.FOLLOWERS::contains)) {
            throw new PermissionDeniedException("Chỉ nhân viên chăm sóc người cao tuổi xem gợi ý này");
        }
        var target = new Target(
                AlertNotices.SOURCE_TYPE, Long.toString(alert.id()), alert.residentId(), alert.floorAreaId());
        if (!permissions.hasPermission(user, VIEW, target).allowed()) throw new NotFoundException();
        String lock = alert.typeLock();
        if (alert.residentId() != null || lock == null || !lock.startsWith(BUTTON_PREFIX)) return List.of();
        long buttonId;
        try {
            buttonId = Long.parseLong(lock.substring(BUTTON_PREFIX.length()));
        } catch (NumberFormatException notAButton) {
            return List.of();
        }
        return buttons.roomIdOf(buttonId).map(residents::inRoom).orElse(List.of());
    }
}
