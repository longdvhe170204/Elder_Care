package com.eldercare.backend.staffing.internal.assignment.service;

import com.eldercare.backend.administration.account.api.spi.*;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.staffing.internal.assignment.domain.*;
import com.eldercare.backend.staffing.internal.assignment.domain.PrimaryAssigneeResolver.TargetRef;
import com.eldercare.backend.staffing.internal.assignment.persistence.AssignmentStore;
import com.eldercare.backend.staffing.internal.shift.domain.WorkShift;
import com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** T021: phân công thật; thành viên ca không tự có phạm vi cả tầng khi chưa được phân công. */
@Service
@Transactional(readOnly = true)
public class AssignmentQueries implements AssignmentApi {
    private final AssignmentStore store;
    private final ShiftStore shifts;
    private final AssignmentSources sources;
    private final ParameterApi parameters;
    private final BusinessTime time;

    public AssignmentQueries(
            AssignmentStore store,
            ShiftStore shifts,
            AssignmentSources sources,
            ParameterApi parameters,
            BusinessTime time) {
        this.store = store;
        this.shifts = shifts;
        this.sources = sources;
        this.parameters = parameters;
        this.time = time;
    }

    /**
     * Trong transaction của nơi gọi thì đọc trong đó; ngoài transaction (kiểm quyền xem liên hệ nhân viên khi ghi JSON, FR-052)
     * thì không mở transaction riêng cho mỗi lần đọc (đo 2026-12-02: {@code GET /staff} 35 transaction, 5 câu mỗi
     * transaction).
     */
    @Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
    public List<AssignmentView> history(long staff, Instant from, Instant to) {
        var views = new ArrayList<AssignmentView>();
        var rows = store.history(staff, from, to);
        shifts.prefetch(rows.stream().map(a -> a.shiftId()).toList());
        for (var a : rows) {
            var s = shifts.shift(a.shiftId(), false);
            Instant cut =
                    a.actualEndAt() != null ? a.actualEndAt() : a.endsAt().isBefore(s.endsAt()) ? a.endsAt() : null;
            Long floor = Set.of("FLOOR", "AREA").contains(a.targetType()) ? a.targetId() : null,
                    room = "ROOM".equals(a.targetType()) ? a.targetId() : null,
                    resident = "RESIDENT".equals(a.targetType()) ? a.targetId() : null;
            views.add(new AssignmentView(
                    AssignmentKind.SHIFT_MEMBER, floor, room, resident, s.id(), a.startsAt(), s.endsAt(), cut));
        }
        for (var a : store.managersForStaff(staff, from, to))
            views.add(new AssignmentView(
                    AssignmentKind.FLOOR_MANAGER, a.floorAreaId(), null, null, null, a.startsAt(), a.endsAt()));
        // Giữ lịch sử của người cũ, cắt quyền ngay khi chuyển người hoặc rời ca; 002 giữ quy tắc biên CFG.
        for (var period : shifts.leadPeriods(staff, from, to))
            views.add(new AssignmentView(
                    AssignmentKind.SHIFT_LEAD,
                    period.floorAreaId(),
                    null,
                    null,
                    period.shiftId(),
                    period.startsAt(),
                    period.shiftEndsAt(),
                    period.endsAt().isBefore(period.shiftEndsAt()) ? period.endsAt() : null));
        return List.copyOf(views);
    }

    /**
     * Hết phạm vi của nhân viên trong ca (008 T056, FR-060; api-008 {@code MyShift.scopeEndsAt}): mốc muộn nhất trong các
     * phân công của họ ở ca, phân công kết thúc sớm thì là mốc kết thúc sớm, còn lại là kết thúc phân công cộng
     * CFG-M15-07 (002 FR-032); rỗng khi không có phân công trong ca.
     */
    public Optional<Instant> scopeEndsAt(long staff, long shiftId) {
        var shift = shifts.shift(shiftId, false);
        Duration margin = parameters.read(ParameterCode.CFG_M15_07).asDuration();
        return history(staff, shift.startsAt(), shift.endsAt()).stream()
                .filter(a -> Objects.equals(a.shiftId(), shiftId))
                .map(a -> a.scopeEndsAt() != null ? a.scopeEndsAt() : a.to().plus(margin))
                .max(Comparator.naturalOrder());
    }

    /**
     * Như {@link #scopeEndsAt(long, long)} cho nhiều ca ({@code GET /me/shifts}): đọc phân công một lần cho cả khoảng các
     * ca thay vì mỗi ca một lần (đo 2026-12-02); ca không có phân công của nhân viên thì không có trong kết quả.
     */
    public Map<Long, Instant> scopeEndsAt(long staff, List<WorkShift> shiftList) {
        if (shiftList.isEmpty()) return Map.of();
        Instant from = shiftList.stream()
                .map(WorkShift::startsAt)
                .min(Comparator.naturalOrder())
                .orElseThrow();
        Instant to = shiftList.stream()
                .map(WorkShift::endsAt)
                .max(Comparator.naturalOrder())
                .orElseThrow();
        Duration margin = parameters.read(ParameterCode.CFG_M15_07).asDuration();
        var ids = new HashSet<Long>();
        shiftList.forEach(s -> ids.add(s.id()));
        var ends = new HashMap<Long, Instant>();
        for (var a : history(staff, from, to)) {
            if (a.shiftId() == null || !ids.contains(a.shiftId())) continue;
            Instant end = a.scopeEndsAt() != null ? a.scopeEndsAt() : a.to().plus(margin);
            ends.merge(a.shiftId(), end, (x, y) -> x.isAfter(y) ? x : y);
        }
        return ends;
    }

    public List<AssignmentView> activeAt(long staff, Instant at) {
        return history(staff, at, at.plusNanos(1000)).stream()
                .filter(a -> !a.from().isAfter(at)
                        && (a.to() == null || a.to().isAfter(at))
                        && (a.scopeEndsAt() == null || a.scopeEndsAt().isAfter(at)))
                .toList();
    }

    public List<Long> staffAssignedToResident(long resident, Instant at) {
        return atResident(resident, at).stream()
                .map(StaffAssignment::staffId)
                .distinct()
                .sorted()
                .toList();
    }

    public List<Long> staffAssignedToRoom(long room, Instant at) {
        var r = sources.structure().room(room);
        if (r.isEmpty()) return List.of();
        Long area = sources.structure()
                .floor(r.get().floorId())
                .map(f -> f.areaId())
                .orElse(null);
        var refs = new HashSet<TargetRef>();
        refs.add(new TargetRef("ROOM", room));
        refs.add(new TargetRef("FLOOR", r.get().floorId()));
        if (area != null) refs.add(new TargetRef("AREA", area));
        return store.atTargets(refs, at).stream()
                .filter(a -> present(a, at))
                .map(StaffAssignment::staffId)
                .distinct()
                .sorted()
                .toList();
    }

    public List<StaffAssignment> atResident(long resident, Instant at) {
        return store.atTargets(positionRefs(resident, at), at).stream()
                .filter(a -> present(a, at))
                .toList();
    }

    public List<StaffAssignment> inResidentShift(long resident, long shift, Instant at) {
        return store.inShift(shift, false).stream()
                .filter(a -> !Set.of("DRAFT", "CANCELLED").contains(a.status())
                        && a.activeAt(at)
                        && sources.matches(a, resident, at)
                        && present(a, at))
                .toList();
    }

    private boolean present(StaffAssignment a, Instant at) {
        return shifts.members(a.shiftId()).stream().anyMatch(m -> m.staffId() == a.staffId() && m.presentAt(at));
    }

    public Optional<Long> primary(long resident, Role role, Long task, Instant at, boolean nurseOnly) {
        var rows = atResident(resident, at).stream()
                .filter(a -> !nurseOnly || a.assignedNurse())
                .toList();
        var refs = new HashSet<TargetRef>();
        refs.add(new TargetRef("RESIDENT", resident));
        sources.position(resident, at).ifPresent(p -> {
            refs.add(new TargetRef("ROOM", p.roomId()));
            if (p.floorId() != null) refs.add(new TargetRef("FLOOR", p.floorId()));
            if (p.areaId() != null) refs.add(new TargetRef("AREA", p.areaId()));
        });
        return PrimaryAssigneeResolver.resolve(rows, refs, role, task, at).map(StaffAssignment::staffId);
    }

    public List<Long> assignedNurses(long resident, Instant at) {
        return primary(resident, Role.NURSING_STAFF, null, at, true).stream().toList();
    }

    public List<com.eldercare.backend.care.api.dto.CareAssignmentView> careAssignments(long resident, long shift) {
        var s = shifts.shift(shift, false);
        if (Set.of("DRAFT", "CANCELLED").contains(s.status())) return List.of();
        // BF-02 bước 1: người tiếp nhận giữa ca được phân công sau giờ bắt đầu ca. Ca đang diễn ra xét tại bây giờ
        // (không chỉ khi chưa có ai): phân công đã kết thúc giữa ca, phân công Hỗ trợ do nhận bàn giao (Q-514) lập sau
        // giờ bắt đầu ca phải được tính đúng, nếu không công việc đã giao bị gán ngược về người đã hết phân công.
        var now = time.now();
        var at = !now.isBefore(s.startsAt()) && now.isBefore(s.endsAt()) ? now : s.startsAt();
        var rows = inResidentShift(resident, shift, at);
        var refs = positionRefs(resident, at);
        var selected = new LinkedHashSet<StaffAssignment>();
        rows.stream().filter(a -> "SUPPORT".equals(a.assignmentKind())).forEach(selected::add);
        for (var role : Role.values()) {
            PrimaryAssigneeResolver.resolve(rows, refs, role, null, at).ifPresent(selected::add);
            for (long task : rows.stream()
                    .map(StaffAssignment::taskTypeId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList())
                PrimaryAssigneeResolver.resolve(rows, refs, role, task, at).ifPresent(selected::add);
        }
        return selected.stream()
                .map(a -> new com.eldercare.backend.care.api.dto.CareAssignmentView(
                        a.id(), a.staffId(), a.role(), a.assignmentKind(), a.taskTypeId(), a.assignedNurse()))
                .toList();
    }

    private Set<TargetRef> positionRefs(long resident, Instant at) {
        var refs = new HashSet<TargetRef>();
        refs.add(new TargetRef("RESIDENT", resident));
        sources.position(resident, at).ifPresent(p -> {
            refs.add(new TargetRef("ROOM", p.roomId()));
            if (p.floorId() != null) refs.add(new TargetRef("FLOOR", p.floorId()));
            if (p.areaId() != null) refs.add(new TargetRef("AREA", p.areaId()));
        });
        return refs;
    }

    public List<com.eldercare.backend.incident.api.dto.AssignmentTraceView> trace(
            long resident, Instant from, Instant to) {
        if (!from.isBefore(to)) return List.of();
        var result = new ArrayList<com.eldercare.backend.incident.api.dto.AssignmentTraceView>();
        var history = sources.stays(resident, from, to);
        var refs = new HashSet<TargetRef>();
        refs.add(new TargetRef("RESIDENT", resident));
        for (var stay : history) {
            var p = stay.location();
            refs.add(new TargetRef("ROOM", p.roomId()));
            if (p.floorId() != null) refs.add(new TargetRef("FLOOR", p.floorId()));
            if (p.areaId() != null) refs.add(new TargetRef("AREA", p.areaId()));
        }
        for (var a : store.effectiveTargets(refs, from, to)) {
            if ("RESIDENT".equals(a.targetType())) {
                if (a.targetId() == resident) addTrace(result, a, from, to);
                continue;
            }
            for (var stay : history)
                if (AssignmentSources.matches(a.targetType(), a.targetId(), stay.location()))
                    addTrace(
                            result,
                            a,
                            stay.from().isAfter(from) ? stay.from() : from,
                            stay.to() != null && stay.to().isBefore(to) ? stay.to() : to);
        }
        return result.stream()
                .distinct()
                .sorted(Comparator.comparing(com.eldercare.backend.incident.api.dto.AssignmentTraceView::from)
                        .thenComparingLong(com.eldercare.backend.incident.api.dto.AssignmentTraceView::assignmentId))
                .toList();
    }

    private static void addTrace(
            List<com.eldercare.backend.incident.api.dto.AssignmentTraceView> rows,
            StaffAssignment a,
            Instant from,
            Instant to) {
        Instant start = a.startsAt().isAfter(from) ? a.startsAt() : from,
                end = a.effectiveEnd().isBefore(to) ? a.effectiveEnd() : to;
        if (start.isBefore(end))
            rows.add(new com.eldercare.backend.incident.api.dto.AssignmentTraceView(
                    a.id(), a.staffId(), a.role(), a.assignmentKind(), a.targetType(), a.targetId(), start, end));
    }

    public Optional<Long> floorManager(long floor, Instant at) {
        var found = store.managers(floor, false).stream()
                .filter(a -> !a.startsAt().isAfter(at)
                        && (a.endsAt() == null || a.endsAt().isAfter(at)))
                .toList();
        if (found.size() > 1)
            throw new InvalidPermissionDataException("M09.FLOOR_MANAGER_ASSIGNMENT", "MULTIPLE_FLOOR_MANAGERS", floor);
        return found.stream().map(FloorManagerAssignment::staffId).findFirst();
    }

    public List<Long> floorReceivers(long floor, long shift) {
        return store.inShift(shift, false).stream()
                .filter(a -> !Set.of("DRAFT", "CANCELLED", "ENDED").contains(a.status())
                        && Set.of(Role.FLOOR_MANAGER, Role.NURSING_STAFF, Role.CAREGIVER)
                                .contains(a.role())
                        && sources.floors(a.targetType(), a.targetId(), a.startsAt())
                                .contains(floor))
                .map(StaffAssignment::staffId)
                .distinct()
                .sorted()
                .toList();
    }
}
