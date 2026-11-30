package com.eldercare.backend.staffing.internal.staff.domain;

import com.eldercare.backend.common.Role;
import java.util.*;

/** Chức danh ứng với vai trò ở 2.3 (FR-004a của 002); dùng chung cho tra cứu, tạo hồ sơ kèm tài khoản, import (Q-473). */
public final class StaffPositions {
    private StaffPositions() {}

    public static final Set<Role> STAFF_ROLES = Set.of(
            Role.NURSING_HOME_MANAGER,
            Role.FLOOR_MANAGER,
            Role.DOCTOR,
            Role.NURSING_STAFF,
            Role.CAREGIVER,
            Role.KITCHEN_STAFF,
            Role.OFFICE_STAFF,
            Role.ACCOUNTANT);
    private static final Map<String, Role> POSITIONS = Map.ofEntries(
            Map.entry("quản lý viện", Role.NURSING_HOME_MANAGER),
            Map.entry("trưởng tầng", Role.FLOOR_MANAGER),
            Map.entry("bác sĩ", Role.DOCTOR),
            Map.entry("điều dưỡng", Role.NURSING_STAFF),
            Map.entry("nhân viên chăm sóc", Role.CAREGIVER),
            Map.entry("nhân viên bếp", Role.KITCHEN_STAFF),
            Map.entry("hành chính", Role.OFFICE_STAFF),
            Map.entry("kế toán", Role.ACCOUNTANT));

    /** Vai trò theo chức danh (tên tiếng Việt hoặc mã vai trò); rỗng khi chức danh không dùng hệ thống. */
    public static Optional<Role> role(String position) {
        if (position == null) return Optional.empty();
        String p = position.strip();
        Role mapped = POSITIONS.get(p.toLowerCase(Locale.ROOT));
        if (mapped != null) return Optional.of(mapped);
        try {
            Role role = Role.valueOf(p);
            return STAFF_ROLES.contains(role) ? Optional.of(role) : Optional.empty();
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
