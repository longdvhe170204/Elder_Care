package com.eldercare.backend.staffing.internal.shift.domain;

import com.eldercare.backend.common.Role;
import java.util.Collection;
import java.util.Collections;
import java.util.Optional;
import java.util.Set;

/**
 * Q-540: ca của tầng, khu vực chỉ nhận Điều dưỡng, Nhân viên chăm sóc có tầng làm việc thuộc phạm vi ca. Lịch toàn viện
 * không giới hạn (Bác sĩ, bếp, hành chính xếp ở lịch toàn viện).
 */
public final class FloorShiftStaff {
    public static final Set<Role> ROLES = Set.of(Role.NURSING_STAFF, Role.CAREGIVER);

    private FloorShiftStaff() {}

    /** Lý do không xếp được vào ca của phạm vi; rỗng khi được. {@code floors}: các tầng của phạm vi. */
    public static Optional<String> problem(
            String scopeType, Collection<Long> floors, Set<Role> roles, Long workFloorId) {
        if ("FACILITY".equals(scopeType)) return Optional.empty();
        if (Collections.disjoint(roles, ROLES))
            return Optional.of("Ca của tầng chỉ xếp Điều dưỡng hoặc Nhân viên chăm sóc");
        if (workFloorId == null || !floors.contains(workFloorId))
            return Optional.of("Nhân viên không thuộc tầng của lịch (tầng làm việc trong hồ sơ nhân viên)");
        return Optional.empty();
    }
}
