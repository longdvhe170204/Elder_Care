package com.eldercare.backend.incident.internal.alert.service;

import com.eldercare.backend.common.work.WorkPriority;
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import com.eldercare.backend.resident.api.ResidentApi;

/** Tên việc của cảnh báo, sự cố ở "Việc của tôi": người cao tuổi (không gắn ai thì số bản ghi) và mức. */
public final class EmergencyWorkTitle {

    private EmergencyWorkTitle() {}

    public static WorkPriority priority(IncidentLevel level) {
        return switch (level) {
            case CRITICAL -> WorkPriority.CRITICAL;
            case MEDIUM -> WorkPriority.MEDIUM;
            case LOW -> WorkPriority.NORMAL;
        };
    }

    public static String of(ResidentApi residents, Long residentId, String fallback, IncidentLevel level) {
        String name = fallback;
        if (residentId != null) {
            var identity = residents.identity(residentId);
            name = identity.fullName() + " · " + identity.profileCode();
        }
        return name + " · mức "
                + switch (level) {
                    case CRITICAL -> "Khẩn cấp";
                    case MEDIUM -> "Trung bình";
                    case LOW -> "Nhẹ";
                };
    }
}
