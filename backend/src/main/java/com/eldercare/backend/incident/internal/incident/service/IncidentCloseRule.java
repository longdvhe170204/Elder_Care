package com.eldercare.backend.incident.internal.incident.service;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.incident.api.spi.AlertStaffPort;
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Ai được đóng sự cố theo mức (BR-M05-09, chốt BF-06 2026-11-25, siết 2026-11-30): mức Nhẹ và Trung bình do Điều dưỡng,
 * Trưởng tầng hoặc Bác sĩ; mức Khẩn cấp do Bác sĩ đóng. Lúc đóng không có Bác sĩ trực thì Điều dưỡng, Trưởng tầng đóng để
 * sự cố không tồn đọng qua đêm.
 */
@Component
public class IncidentCloseRule {
    private static final Set<Role> NURSING_OR_DOCTOR = Set.of(Role.NURSING_STAFF, Role.FLOOR_MANAGER, Role.DOCTOR);
    private static final Set<Role> DOCTOR_ONLY = Set.of(Role.DOCTOR);

    private final Optional<AlertStaffPort> staff;
    private final BusinessTime time;

    public IncidentCloseRule(@Autowired(required = false) AlertStaffPort staff, BusinessTime time) {
        this.staff = Optional.ofNullable(staff);
        this.time = time;
    }

    /** Vai trò được đóng sự cố ở mức này, tại thời điểm hiện tại. */
    public Set<Role> closers(IncidentLevel level) {
        if (level == IncidentLevel.CRITICAL && doctorOnDuty()) return DOCTOR_ONLY;
        return NURSING_OR_DOCTOR;
    }

    private boolean doctorOnDuty() {
        return staff.map(port -> !port.onDutyDoctors(time.now()).isEmpty()).orElse(false);
    }
}
