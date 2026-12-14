package com.eldercare.backend.staffing.internal.shift.service;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.roombedallocation.api.LocationStructureApi;
import com.eldercare.backend.staffing.internal.shift.domain.FloorShiftStaff;
import com.eldercare.backend.staffing.internal.staff.domain.StaffProfile;
import com.eldercare.backend.staffing.internal.staff.persistence.StaffStore;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** Q-528: nhân viên có xếp được vào ca của một phạm vi (tầng, khu vực, toàn viện) hay không. */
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

    /** Lý do không xếp được; rỗng khi được hoặc khi lịch toàn viện. */
    public Optional<String> problem(String scopeType, Long scopeId, long staffId) {
        if ("FACILITY".equals(scopeType) || scopeId == null) return Optional.empty();
        var roles = accounts.byStaff(staffId).map(a -> a.roles()).orElse(Set.of());
        Long floor = staff.find(staffId).map(StaffProfile::workFloorId).orElse(null);
        return FloorShiftStaff.problem(scopeType, floors(scopeType, scopeId), roles, floor);
    }
}
