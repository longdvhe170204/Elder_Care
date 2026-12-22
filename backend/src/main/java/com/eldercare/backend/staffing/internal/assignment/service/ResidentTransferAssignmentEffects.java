package com.eldercare.backend.staffing.internal.assignment.service;

import com.eldercare.backend.administration.auditlog.api.*;
import com.eldercare.backend.administration.auditlog.api.dto.*;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.roombedallocation.api.dto.*;
import com.eldercare.backend.roombedallocation.api.events.BedTransferred;
import com.eldercare.backend.staffing.api.events.AssignmentChanged;
import com.eldercare.backend.staffing.internal.assignment.domain.StaffAssignment;
import com.eldercare.backend.staffing.internal.assignment.persistence.AssignmentStore;
import com.eldercare.backend.staffing.internal.shift.domain.WorkShift;
import com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore;
import com.eldercare.backend.staffing.internal.staff.persistence.StaffStore;
import java.time.Instant;
import java.util.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;

/**
 * Chuyển sang tầng khác: gỡ phân công theo người cao tuổi ở các ca không còn chứa người đó (chủ dự án 2026-12-23). Không
 * gỡ thì Trưởng tầng mới không phân được người phụ trách (FR-028 báo trùng với ca của tầng cũ). Nháp thì xóa, chưa tới
 * giờ thì hủy, đang chạy thì kết thúc. Phân công theo phòng, tầng tự áp theo vị trí (FR-026) nên không đụng tới.
 */
@Service
public class ResidentTransferAssignmentEffects {
    private static final String REASON = "Người cao tuổi chuyển sang tầng khác";

    private final AssignmentStore store;
    private final ShiftStore shifts;
    private final StaffStore staff;
    private final AssignmentSources sources;
    private final BusinessTime time;
    private final AuditLogApi audit;
    private final ApplicationEventPublisher events;

    public ResidentTransferAssignmentEffects(
            AssignmentStore store,
            ShiftStore shifts,
            StaffStore staff,
            AssignmentSources sources,
            BusinessTime time,
            AuditLogApi audit,
            ApplicationEventPublisher events) {
        this.store = store;
        this.shifts = shifts;
        this.staff = staff;
        this.sources = sources;
        this.time = time;
        this.audit = audit;
        this.events = events;
    }

    /** Sau commit lệnh chuyển giường; lỗi thì sự kiện được giữ để thử lại, chạy lại không đổi thêm. */
    @ApplicationModuleListener
    public void moved(BedTransferred event) {
        if (event.previousFloorId() == event.nextFloorId()) return;
        // Theo vị trí hiện tại, không theo sự kiện: sự kiện chạy lại muộn có thể đã cũ hơn một lần chuyển sau
        var location = sources.position(event.residentId(), time.now()).orElse(null);
        if (location == null || location.floorId() == null) return;
        var stale = store.openForResident(event.residentId(), false).stream()
                .filter(a -> outside(shifts.shift(a.shiftId(), false), location))
                .toList();
        if (stale.isEmpty()) return;
        // Thứ tự khóa như lệnh phân công: nhân viên, tầng, lịch, ca, phân công
        stale.stream().map(StaffAssignment::staffId).distinct().sorted().forEach(staff::lock);
        var parents = stale.stream()
                .map(StaffAssignment::shiftId)
                .distinct()
                .map(id -> shifts.shift(id, false))
                .toList();
        store.lockFloors(parents.stream()
                .map(WorkShift::scopeId)
                .filter(Objects::nonNull)
                .toList());
        parents.stream().map(WorkShift::scheduleId).distinct().sorted().forEach(id -> shifts.schedule(id, true));
        parents.stream().map(WorkShift::id).sorted().forEach(id -> shifts.shift(id, true));
        var ids = new HashSet<>(stale.stream().map(StaffAssignment::id).toList());
        for (var a : store.openForResident(event.residentId(), true)) if (ids.contains(a.id())) release(a, event);
    }

    private static boolean outside(WorkShift shift, LocationView location) {
        // Ca đã hủy không còn giữ chỗ (FR-028)
        if ("CANCELLED".equals(shift.status())) return false;
        return switch (shift.scopeType()) {
            case "FLOOR" -> !Objects.equals(shift.scopeId(), location.floorId());
            case "AREA" -> !Objects.equals(shift.scopeId(), location.areaId());
            default -> false;
        };
    }

    private void release(StaffAssignment a, BedTransferred event) {
        if ("DRAFT".equals(a.status())) {
            store.delete(a.id());
            return;
        }
        Instant at = event.at();
        // Đã hết giờ khi chuyển: job đổi trạng thái theo giờ, giữ nguyên lịch sử
        if (!a.endsAt().isAfter(at)) return;
        boolean future = a.startsAt().isAfter(at);
        String status = future ? "CANCELLED" : "ENDED";
        if (!future && "SCHEDULED".equals(a.status())) store.transition(a, "ACTIVE", null, null);
        store.transition(a, status, future ? null : at, REASON);
        if (!future) sources.ended(a.id(), a.shiftId());
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction("ASSIGNMENT_ENDED_BY_BED_TRANSFER", false))
                .entity("M09.ASSIGNMENT", a.id())
                .before(Map.of("status", a.status()))
                .after(Map.of("status", status))
                .basis(new Basis("FR-026", null, event.nextAllocationId(), null))
                .details(Map.of(
                        "trigger",
                        "BED_TRANSFER",
                        "residentId",
                        event.residentId(),
                        "previousFloorId",
                        event.previousFloorId(),
                        "nextFloorId",
                        event.nextFloorId()))
                .build());
        events.publishEvent(new AssignmentChanged(a.shiftId(), a.staffId(), at));
    }
}
