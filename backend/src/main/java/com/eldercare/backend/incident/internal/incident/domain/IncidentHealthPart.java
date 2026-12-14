package com.eldercare.backend.incident.internal.incident.domain;

import com.eldercare.backend.common.Role;
import java.util.Set;

/**
 * Phần sức khỏe của sự cố (FR-082) chỉ cho người làm chuyên môn chăm sóc; người khác (bếp, hành chính, kế toán) thấy
 * nhận dạng và phần chung (FR-041). Sự cố không gắn người cao tuổi không có phần sức khỏe.
 */
public final class IncidentHealthPart {
    private static final Set<Role> READERS =
            Set.of(Role.DOCTOR, Role.NURSING_STAFF, Role.FLOOR_MANAGER, Role.CAREGIVER, Role.NURSING_HOME_MANAGER);

    private IncidentHealthPart() {}

    public static boolean hiddenFrom(Set<Role> roles, Long residentId) {
        return residentId != null && roles.stream().noneMatch(READERS::contains);
    }

    public static IncidentView withoutHealth(IncidentView i) {
        return new IncidentView(
                i.id(),
                i.residentId(),
                i.incidentTypeId(),
                i.currentTypeId(),
                null,
                i.occurredAt(),
                i.discoveredAt(),
                i.floorAreaId(),
                i.location(),
                null,
                null,
                null,
                i.initialLevel(),
                null,
                i.sourceAlertId(),
                i.outOfScope(),
                i.recordedBy(),
                i.status(),
                i.level(),
                i.wasEmergency(),
                i.escalationLevel(),
                i.assigneeId(),
                i.receivedAt(),
                i.noOnDutyDoctor(),
                null);
    }
}
