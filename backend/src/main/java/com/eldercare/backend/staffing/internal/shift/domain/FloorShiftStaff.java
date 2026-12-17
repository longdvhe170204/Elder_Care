package com.eldercare.backend.staffing.internal.shift.domain;

import com.eldercare.backend.common.Role;
import java.util.Collection;
import java.util.Collections;
import java.util.Optional;
import java.util.Set;

/**
 * Q-540: ca của tầng, khu vực chỉ nhận Điều dưỡng, Nhân viên chăm sóc có tầng làm việc thuộc phạm vi ca. Q-545 (thay
 * Q-541, 2026-12-17): Quản lý viện lập lịch cho toàn bộ nhân viên viện; ca toàn viện nhận Điều dưỡng, Nhân viên chăm
 * sóc của mọi tầng, không xếp Quản lý viện, Trưởng tầng, Hành chính, Bếp, Bác sĩ.
 */
public final class FloorShiftStaff {
    public static final Set<Role> ROLES = Set.of(Role.NURSING_STAFF, Role.CAREGIVER);

    private FloorShiftStaff() {}

    /** Lý do không xếp được vào ca của phạm vi; rỗng khi được. {@code floors}: các tầng của phạm vi. */
    public static Optional<String> problem(
            String scopeType, Collection<Long> floors, Set<Role> roles, Long workFloorId) {
        if (Collections.disjoint(roles, ROLES))
            return Optional.of("Lịch ca chỉ xếp Điều dưỡng hoặc Nhân viên chăm sóc");
        if ("FACILITY".equals(scopeType)) return Optional.empty();
        if (workFloorId == null || !floors.contains(workFloorId))
            return Optional.of("Nhân viên không thuộc tầng của lịch (tầng làm việc trong hồ sơ nhân viên)");
        return Optional.empty();
    }
}
