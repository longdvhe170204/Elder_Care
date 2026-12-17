package com.eldercare.backend.staffing.internal.shift.service;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.roombedallocation.api.LocationStructureApi;
import com.eldercare.backend.staffing.internal.shift.domain.FloorShiftStaff;
import com.eldercare.backend.staffing.internal.shift.domain.ShiftMember;
import com.eldercare.backend.staffing.internal.staff.domain.StaffProfile;
import com.eldercare.backend.staffing.internal.staff.persistence.StaffStore;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** Q-540: nhân viên có xếp được vào ca của một phạm vi (tầng, khu vực, toàn viện) hay không. */
@Component
public class ShiftScopeStaff {
    private final StaffStore staff;
    private final AccountApi accounts;
    private final ObjectProvider<LocationStructureApi> structures;

    public ShiftScopeStaff(StaffStore staff, AccountApi accounts, ObjectProvider<LocationStructureApi> structures) {
        this.staff = staff;
        this.accounts = accounts;
        this.structures = structures;
    }

    /** Các tầng của phạm vi; toàn viện thì rỗng. */
    public Set<Long> floors(String scopeType, Long scopeId) {
        if (scopeId == null) return Set.of();
        return switch (scopeType) {
            case "FLOOR" -> Set.of(scopeId);
            case "AREA" -> {
                var api = structures.getIfAvailable();
                yield api == null ? Set.of() : api.floorsInArea(scopeId);
            }
            default -> Set.of();
        };
    }

    /**
     * Lọc cả lịch một lần để danh sách, chi tiết và Excel không lộ người ngoài tầng từ phân công cũ. Lịch toàn viện không
     * lọc: người không phải Bác sĩ xếp trước Q-541 vẫn hiện để người lập gỡ.
     */
    public Map<Long, List<ShiftMember>> visibleMembers(
            String scopeType, Long scopeId, Map<Long, List<ShiftMember>> members) {
        if ("FACILITY".equals(scopeType) || scopeId == null || members.isEmpty()) return members;
        var ids = members.values().stream()
                .flatMap(List::stream)
                .map(ShiftMember::staffId)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) return members;
        var allowedFloors = floors(scopeType, scopeId);
        var workFloors = staff.workFloors(ids);
        var profiles = accounts.byStaff(ids);
        var visibleIds = new HashSet<>(ids);
        visibleIds.removeIf(id -> !profiles.containsKey(id)
                || FloorShiftStaff.problem(
                                scopeType, allowedFloors, profiles.get(id).roles(), workFloors.get(id))
                        .isPresent());
        var visible = new HashMap<Long, List<ShiftMember>>();
        members.forEach((shiftId, people) -> visible.put(
                shiftId,
                people.stream()
                        .filter(m -> !m.onDutyDoctor() && visibleIds.contains(m.staffId()))
                        .toList()));
        return visible;
    }

    /** Lý do không xếp được; rỗng khi được. */
    public Optional<String> problem(String scopeType, Long scopeId, long staffId) {
        if (!"FACILITY".equals(scopeType) && scopeId == null) return Optional.empty();
        var roles = accounts.byStaff(staffId).map(a -> a.roles()).orElse(Set.of());
        Long floor = staff.find(staffId).map(StaffProfile::workFloorId).orElse(null);
        return FloorShiftStaff.problem(scopeType, floors(scopeType, scopeId), roles, floor);
    }
}
