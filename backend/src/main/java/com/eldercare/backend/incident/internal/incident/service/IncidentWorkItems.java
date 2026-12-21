package com.eldercare.backend.incident.internal.incident.service;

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
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import com.eldercare.backend.incident.internal.alert.service.EmergencyWorkTitle;
import com.eldercare.backend.incident.internal.incident.domain.IncidentDetails;
import com.eldercare.backend.resident.api.ResidentApi;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-073 (BF-06, BR-M05-01, BR-M05-06; kiểm thử 2026-12-15): sự cố chưa ai tiếp nhận mà người xem đã được báo vào
 * "Việc của tôi": Trưởng tầng tiếp nhận khi mức Khẩn cấp hoặc đã leo thang tới cấp 1, Quản lý viện giao người xử lý khi
 * mức Khẩn cấp hoặc tới cấp 2. Sự cố đã có người tiếp nhận không vào danh sách. Chỉ đọc.
 */
@Component
class IncidentWorkItems implements WorkItemSource {

    private static final PermissionKey VIEW = new PermissionKey(Function.INCIDENT_EMERGENCY, Operation.VIEW);

    private final IncidentQueryService incidents;
    private final ResidentApi residents;
    private final PermissionApi permissions;
    private final ObjectProvider<CurrentUser> currentUser;

    IncidentWorkItems(
            IncidentQueryService incidents,
            ResidentApi residents,
            PermissionApi permissions,
            ObjectProvider<CurrentUser> currentUser) {
        this.incidents = incidents;
        this.residents = residents;
        this.permissions = permissions;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        boolean manager = user.roles().contains(Role.NURSING_HOME_MANAGER);
        if (user.type() != AccountType.STAFF
                || !(manager || user.roles().contains(Role.FLOOR_MANAGER))
                || !permissions.permissions(user).contains(VIEW)) return List.of();
        var result = new ArrayList<WorkItem>();
        for (IncidentDetails details : incidents.listNotReceived(user)) {
            var incident = details.incident();
            if (incident.level() != IncidentLevel.CRITICAL && incident.escalationLevel() < (manager ? 2 : 1)) continue;
            WorkStep step = details.allowedCommands().contains("receive")
                    ? WorkStep.RECEIVE_INCIDENT
                    : details.allowedCommands().contains("assign-handler") ? WorkStep.ASSIGN_INCIDENT : null;
            if (step == null) continue;
            result.add(new WorkItem(
                    WorkFlow.INCIDENT,
                    new WorkSubject(WorkSubjectType.INCIDENT, incident.id()),
                    incident.residentId(),
                    EmergencyWorkTitle.of(
                            residents, incident.residentId(), "Sự cố số " + incident.id(), incident.level()),
                    List.of(step),
                    incident.discoveredAt(),
                    EmergencyWorkTitle.priority(incident.level())));
        }
        return result;
    }
}
