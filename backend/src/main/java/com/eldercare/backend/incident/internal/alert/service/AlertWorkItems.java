package com.eldercare.backend.incident.internal.alert.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.incident.internal.alert.domain.AlertDetails;
import com.eldercare.backend.incident.internal.alert.domain.AlertStatus;
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import com.eldercare.backend.incident.internal.alert.domain.IncidentTypeView;
import com.eldercare.backend.resident.api.ResidentApi;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-073 (BF-06, BR-M05-01, BR-M05-06; kiểm thử 2026-12-15): cảnh báo chưa ai tiếp nhận mà người xem đã được báo vào
 * "Việc của tôi": Trưởng tầng khi mức Khẩn cấp hoặc đã leo thang tới cấp 1, Quản lý viện khi tới cấp 2 hoặc đã nhận mà
 * chưa giao người xử lý. Cảnh báo còn ở cấp 0 là việc của Điều dưỡng phụ trách, xem ở màn Cảnh báo. Chỉ đọc.
 */
@Component
class AlertWorkItems implements WorkItemSource {

    private static final PermissionKey VIEW = new PermissionKey(Function.ALERT_HANDLING, Operation.VIEW);

    private final IncidentCatalogService catalog;
    private final AlertQueryService alerts;
    private final ResidentApi residents;
    private final PermissionApi permissions;
    private final ObjectProvider<CurrentUser> currentUser;

    AlertWorkItems(
            AlertQueryService alerts,
            ResidentApi residents,
            PermissionApi permissions,
            ObjectProvider<CurrentUser> currentUser,
            IncidentCatalogService catalog) {
        this.catalog = catalog;
        this.alerts = alerts;
        this.residents = residents;
        this.permissions = permissions;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        if (user.type() != AccountType.STAFF
                || !(user.roles().contains(Role.FLOOR_MANAGER) || user.roles().contains(Role.NURSING_HOME_MANAGER))
                || !permissions.permissions(user).contains(VIEW)) return List.of();
        var result = new ArrayList<WorkItem>();
        List<IncidentTypeView> manualTypes = null;
        for (AlertDetails details : alerts.list(
                Set.of(AlertStatus.NEW, AlertStatus.ESCALATED, AlertStatus.RECEIVED), null, null, null, user)) {
            var alert = details.alert();
            boolean called = alert.level() == IncidentLevel.CRITICAL || alert.escalationLevel() >= 1;
            WorkStep step = details.allowedCommands().contains("assign")
                    ? WorkStep.ASSIGN_ALERT
                    : called && details.allowedCommands().contains("receive") ? WorkStep.RECEIVE_ALERT : null;
            if (step == null) continue;
            String name = null;
            if (alert.typeLock() != null && alert.typeLock().startsWith("THU_CONG:")) {
                if (manualTypes == null) manualTypes = catalog.incidentTypes();
                name = manualTypes.stream()
                        .filter(type -> type.code().equals(alert.type()))
                        .map(IncidentTypeView::name)
                        .findFirst()
                        .orElse(null);
            } else if (alert.typeLock() != null && alert.typeLock().startsWith("FIXED_BUTTON:")) {
                name = "Nút khẩn cấp cố định";
            }
            result.add(new WorkItem(
                    WorkFlow.ALERT,
                    new WorkSubject(WorkSubjectType.ALERT, alert.id()),
                    alert.residentId(),
                    EmergencyWorkTitle.of(residents, alert.residentId(), "Cảnh báo số " + alert.id(), alert.level()),
                    List.of(step),
                    alert.firstAt(),
                    EmergencyWorkTitle.priority(alert.level()),
                    alert.type(),
                    name));
        }
        return result;
    }
}
