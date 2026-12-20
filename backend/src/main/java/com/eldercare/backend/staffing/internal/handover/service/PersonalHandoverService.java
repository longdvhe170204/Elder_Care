package com.eldercare.backend.staffing.internal.handover.service;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountStatus;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.spi.DutyApi;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.*;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.care.api.TaskHandoverApi;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.*;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.incident.api.AlertHandoverApi;
import com.eldercare.backend.incident.api.AlertHandoverApi.SourceRef;
import com.eldercare.backend.medication.api.MedicationScheduleApi;
import com.eldercare.backend.medication.api.dto.DoseDisplayView;
import com.eldercare.backend.medication.api.dto.DoseStatus;
import com.eldercare.backend.staffing.api.events.AssignmentChanged;
import com.eldercare.backend.staffing.api.events.PersonalHandoverChanged;
import com.eldercare.backend.staffing.internal.assignment.domain.StaffAssignment;
import com.eldercare.backend.staffing.internal.assignment.persistence.AssignmentStore;
import com.eldercare.backend.staffing.internal.handover.domain.PersonalHandoverGiven;
import com.eldercare.backend.staffing.internal.handover.domain.PersonalHandoverGiven.Details;
import com.eldercare.backend.staffing.internal.handover.domain.PersonalHandoverGiven.Item;
import com.eldercare.backend.staffing.internal.handover.domain.PersonalHandoverView;
import com.eldercare.backend.staffing.internal.handover.persistence.PersonalHandoverStore;
import com.eldercare.backend.staffing.internal.shift.domain.WorkShift;
import com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore;
import com.eldercare.backend.staffing.internal.staff.persistence.StaffStore;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Q-476: Trưởng tầng duyệt và chỉ định người nhận cùng vai trò (Điều dưỡng được nhận thay Nhân viên chăm sóc).
 * Người được chỉ định trong ca này hoặc ca sau nhận cả gói; các nguồn 005/007 chuyển cùng transaction.
 */
@Service
public class PersonalHandoverService {
    public static final String TASK = "CARE_TASK";
    private static final Set<Role> CARE_ROLES = Set.of(Role.NURSING_STAFF, Role.CAREGIVER);
    private static final Set<String> OPEN_TASK = Set.of("NOT_YET_DUE", "DUE", "OVERDUE");

    private final PersonalHandoverStore store;
    private final ShiftStore shifts;
    private final StaffStore staff;
    private final HandoverAccess access;
    private final ObjectProvider<CurrentUser> users;
    private final AccountApi accounts;
    private final TaskHandoverApi tasks;
    private final AlertHandoverApi alerts;
    private final HandoverNotifications notifications;
    private final ApplicationEventPublisher events;
    private final BusinessTime time;
    private final ParameterApi parameters;
    private final DutyApi duties;
    private final AuditLogApi audit;
    private static final String DOSE = "MEDICATION_DOSE";
    private static final Set<DoseStatus> HANDOVER_DOSES =
            Set.of(DoseStatus.SCHEDULED, DoseStatus.DUE, DoseStatus.LATE, DoseStatus.MISSED);
    private static final DateTimeFormatter DOSE_TIME =
            DateTimeFormatter.ofPattern("HH:mm dd/MM").withZone(BusinessTime.ZONE);
    private final MedicationScheduleApi medication;
    private final AssignmentStore assignments;

    public PersonalHandoverService(
            PersonalHandoverStore store,
            ShiftStore shifts,
            StaffStore staff,
            HandoverAccess access,
            ObjectProvider<CurrentUser> users,
            AccountApi accounts,
            TaskHandoverApi tasks,
            AlertHandoverApi alerts,
            HandoverNotifications notifications,
            ApplicationEventPublisher events,
            BusinessTime time,
            ParameterApi parameters,
            DutyApi duties,
            AuditLogApi audit,
            AssignmentStore assignments,
            MedicationScheduleApi medication) {
        this.medication = medication;
        this.assignments = assignments;
        this.duties = duties;
        this.audit = audit;
        this.parameters = parameters;
        this.store = store;
        this.shifts = shifts;
        this.staff = staff;
        this.access = access;
        this.users = users;
        this.accounts = accounts;
        this.tasks = tasks;
        this.alerts = alerts;
        this.notifications = notifications;
        this.events = events;
        this.time = time;
    }

    public boolean canGive(WorkShift s) {
        var user = users.getObject();
        return !Collections.disjoint(user.roles(), CARE_ROLES)
                && s.scopeId() != null
                && "IN_PROGRESS".equals(s.status())
                && access.present(s, user)
                && access.inWindow(s)
                && access.permitted(Operation.CREATE, s, true, user);
    }

    @Transactional
    public PersonalHandoverView give(long shiftId) {
        var user = users.getObject();
        long me = user.staffId().orElseThrow(() -> new PermissionDeniedException("Chỉ nhân viên được bàn giao"));
        Role role = careRole(user);
        var s = shifts.shift(shiftId, true);
        if (!canGive(s))
            throw new PermissionDeniedException("Chỉ người đang trong ca của tầng được bàn giao việc còn lại");
        var items = new ArrayList<Item>();
        tasks.openOf(shiftId, me).forEach(id -> items.add(new Item(TASK, id)));
        alerts.heldBy(user.accountId(), s.scopeId()).forEach(r -> items.add(new Item(r.group(), r.id())));
        var now = time.now();
        if (role == Role.NURSING_STAFF) {
            var residents = new TreeSet<Long>();
            var primary = new HashSet<Long>();
            for (var a : assignments.history(me, now, s.endsAt()))
                if (a.shiftId() == shiftId && "RESIDENT".equals(a.targetType()) && a.activeAt(now)) {
                    residents.add(a.targetId());
                    if (a.assignedNurse()) primary.add(a.targetId());
                }
            for (var d : shiftDoses(s, residents).values())
                if (HANDOVER_DOSES.contains(d.status())
                        && store.handoverNurse(d.residentId(), d.doseKey(), now)
                                .map(owner -> owner == me)
                                .orElse(primary.contains(d.residentId())))
                    items.add(new Item(DOSE, items.size() + 1L, d.residentId(), d.doseKey(), d.scheduledTime()));
        }
        if (items.isEmpty()) throw blocked("Không còn việc, liều thuốc, sự cố hay cảnh báo để bàn giao");
        store.pendingOf(me, shiftId).ifPresent(old -> store.close(old, false, Map.of("replacedAt", now.toString())));
        var given = store.give(me, shiftId, now, new Details(role.name(), s.scopeId(), shiftId, items));
        events.publishEvent(new PersonalHandoverChanged(
                given.key(),
                "GIVEN",
                now,
                notifications.personal(
                        "PERSONAL_HANDOVER_GIVEN",
                        given.key(),
                        s,
                        now,
                        name(me) + " bàn giao " + items.size() + " việc còn lại, chờ Trưởng tầng duyệt",
                        null)));
        log(given, "PERSONAL_HANDOVER_GIVEN", null);
        return view(given, me);
    }

    private Map<String, DoseDisplayView> shiftDoses(WorkShift shift, Set<Long> residents) {
        var result = new LinkedHashMap<String, DoseDisplayView>();
        for (long id : residents)
            for (var d : medication.byResident(id, shift.startsAt(), shift.endsAt()))
                if (d.residentId() == id
                        && !d.scheduledTime().isBefore(shift.startsAt())
                        && d.scheduledTime().isBefore(shift.endsAt())) result.put(d.doseKey(), d);
        return result;
    }

    private static Set<Long> doseResidents(PersonalHandoverGiven given) {
        var ids = new TreeSet<Long>();
        for (var i : given.details().items()) if (DOSE.equals(i.type())) ids.add(i.residentId());
        return ids;
    }

    @Transactional
    public void cancel(long shiftId) {
        var user = users.getObject();
        long me = user.staffId().orElseThrow(() -> new PermissionDeniedException("Chỉ nhân viên được bàn giao"));
        var s = shifts.shift(shiftId, true);
        var given = store.pendingOf(me, shiftId).orElseThrow(NotFoundException::new);
        if (!access.permitted(Operation.UPDATE, shifts.shift(shiftId, false), true, user))
            throw new PermissionDeniedException("Không có quyền hủy đơn bàn giao");
        store.close(given, false, Map.of("by", me));
        log(given, "PERSONAL_HANDOVER_CANCELLED", null);
        // Báo Trưởng tầng đang xem đơn chờ duyệt: đơn đã rút, không còn phân công người nhận được.
        var now = time.now();
        events.publishEvent(new PersonalHandoverChanged(
                given.key(),
                "CANCELLED",
                now,
                notifications.personal(
                        "PERSONAL_HANDOVER_CANCELLED",
                        given.key(),
                        s,
                        now,
                        name(me) + " đã hủy đơn bàn giao việc còn lại",
                        null)));
    }

    @Transactional(readOnly = true)
    public List<PersonalHandoverView> visible() {
        var user = users.getObject();
        var me = user.staffId().orElse(null);
        if (me == null) return List.of();
        return store.pending(Instant.EPOCH).stream()
                .filter(g -> g.staffId() == me
                        || user.roles().contains(Role.NURSING_HOME_MANAGER)
                        || manager(g, user)
                        || store.approval(g)
                                .filter(a -> a.assignedStaffId() == me)
                                .isPresent())
                .filter(g -> access.permitted(Operation.VIEW, shifts.shift(g.shiftId(), false), true, user))
                .map(g -> view(g, me))
                .toList();
    }

    /** Nguồn thuộc gói đang chờ, dạng {@code <nhóm bàn giao>:<id>} (TASK, INCIDENT, ALERT) cho nhãn ở bàn giao cuối ca. */
    @Transactional(readOnly = true)
    public Set<String> pendingSources() {
        var out = new HashSet<String>();
        for (var g : store.pending(Instant.EPOCH))
            for (var i : g.details().items())
                if (!DOSE.equals(i.type())) out.add((TASK.equals(i.type()) ? "TASK" : i.type()) + ":" + i.id());
        return out;
    }

    @Transactional
    public void receive(String key) {
        var user = users.getObject();
        long me = user.staffId().orElseThrow(() -> new PermissionDeniedException("Chỉ nhân viên được nhận bàn giao"));
        var parts = parse(key);
        shifts.shift(parts[1], true); // khóa dòng ca của gói: hai lệnh nhận cùng lúc xếp hàng, lệnh sau thấy RECEIVED
        var given = store.open(parts[0], parts[1], parts[2]).orElseThrow(() -> blocked("Gói đã được nhận hoặc đã hủy"));
        if (given.staffId() == me) throw blocked("Không tự nhận gói của mình");
        var approval = store.approval(given).orElseThrow(() -> unmet("Đơn chưa được Trưởng tầng duyệt"));
        if (approval.assignedStaffId() != me)
            throw new PermissionDeniedException("Chỉ người được Trưởng tầng chỉ định mới được nhận");
        validateRecipient(given, me, user.roles());
        var receiving = receivingShift(given, user, me).orElseThrow();
        if (!access.permitted(Operation.CONFIRM, receiving, true, user))
            throw new PermissionDeniedException("Không có quyền nhận bàn giao");
        var taskIds = given.details().items().stream()
                .filter(i -> TASK.equals(i.type()))
                .map(Item::id)
                .toList();
        var refs = given.details().items().stream()
                .filter(i -> !TASK.equals(i.type()) && !DOSE.equals(i.type()))
                .map(i -> new SourceRef(i.type(), i.id()))
                .toList();
        var problems = new ArrayList<String>();
        problems.addAll(tasks.takeoverProblems(taskIds, me, user.roles()));
        problems.addAll(alerts.takeoverProblems(refs, user.accountId()));
        if (!problems.isEmpty())
            throw new ConditionNotMetException(
                    problems.stream().map(p -> new UnmetCondition("Q-476", p)).toList());
        String note = "Nhận bàn giao từ " + name(given.staffId());
        tasks.transfer(taskIds, given.staffId(), me, receiving.id());
        var residents = new TreeSet<Long>();
        var inBundle = doseResidents(given);
        inBundle.forEach(medication::lockForHandover);
        var current = shiftDoses(shifts.shift(given.shiftId(), false), inBundle);
        for (var item : given.details().items()) {
            if (!DOSE.equals(item.type())) continue;
            var d = current.get(item.doseKey());
            if (d == null || !HANDOVER_DOSES.contains(d.status())) continue;
            residents.add(d.residentId());
            if (d.status() != DoseStatus.MISSED)
                store.transferDose(given, d.residentId(), d.doseKey(), receiving.id(), me);
        }
        assignResidents(taskIds, receiving, me, careRole(user), residents, given.shiftId());
        long fromAccount = accounts.byStaff(given.staffId())
                .orElseThrow(() -> blocked("Người giao chưa có tài khoản"))
                .accountId();
        alerts.transferHeld(refs, fromAccount, user.accountId(), note);
        var now = time.now();
        store.close(given, true, Map.of("by", me, "at", now.toString()));
        log(given, "PERSONAL_HANDOVER_RECEIVED", me);
        var s = shifts.shift(given.shiftId(), false);
        events.publishEvent(new PersonalHandoverChanged(
                given.key(),
                "RECEIVED",
                now,
                notifications.personal(
                        "PERSONAL_HANDOVER_RECEIVED",
                        given.key(),
                        s,
                        now,
                        name(me) + " đã nhận các việc bạn bàn giao",
                        given.staffId())));
    }

    /**
     * Q-514: phạm vi xem, ghi công việc của nhân viên theo phân công người cao tuổi, nên người nhận được giao thêm
     * (Hỗ trợ) các người cao tuổi của việc nhận trong ca nhận, từ lúc nhận tới hết ca (người ca sau cũng từ lúc nhận,
     * không chờ CFG-M15-07 trước giờ vào ca sau, để thấy việc trên checklist ngay; chủ dự án 2026-12-18); đã có phân
     * công người đó trong ca và đã mở phạm vi tại lúc nhận thì thôi. Việc gắn vị trí, không gắn người cao tuổi thì
     * không cần.
     */
    private void assignResidents(
            Collection<Long> taskIds, WorkShift shift, long me, Role role, Set<Long> residents, long sourceShiftId) {
        if (taskIds.isEmpty() && residents.isEmpty()) return;
        var now = time.now();
        if (!shift.endsAt().isAfter(now)) return;
        for (var t : tasks.currentStatus(taskIds).values())
            if (t.residentId() != null && OPEN_TASK.contains(t.status())) residents.add(t.residentId());
        var existing = new HashSet<Long>();
        for (var a : assignments.history(me, now, shift.endsAt()))
            if (a.shiftId() == shift.id()
                    && "RESIDENT".equals(a.targetType())
                    && a.effectiveEnd().isAfter(now)
                    && !a.startsAt()
                            .minus(parameters.read(ParameterCode.CFG_M15_07).asDuration())
                            .isAfter(now)) existing.add(a.targetId());
        for (long resident : residents) {
            if (existing.contains(resident)) continue;
            long id = assignments.insert(
                    new StaffAssignment(
                            0,
                            shift.id(),
                            me,
                            "RESIDENT",
                            resident,
                            null,
                            role,
                            "SUPPORT",
                            false,
                            now,
                            shift.endsAt(),
                            "ACTIVE",
                            null,
                            "MANUAL",
                            0),
                    me,
                    now);
            audit.write(AuditLogEntry.builder()
                    .action(new AuditAction("ASSIGNMENT_ADDED_BY_HANDOVER", false))
                    .entity("M09.ASSIGNMENT", id)
                    .after(Map.of("staffId", me, "residentId", resident, "shiftId", shift.id()))
                    .basis(new Basis("Q-514", null, sourceShiftId, null))
                    .build());
        }
        if (!residents.isEmpty()) events.publishEvent(new AssignmentChanged(shift.id(), me, now));
    }

    /** Cùng vai trò, cùng tầng; có mặt trong ca của gói hoặc có tên trong ca sau của tầng. */
    private boolean receivable(PersonalHandoverGiven g, CurrentUser user, long me) {
        return g.staffId() != me
                && roleAllowed(g, user.roles())
                && receivingShift(g, user, me).isPresent();
    }

    private Optional<WorkShift> receivingShift(PersonalHandoverGiven g, CurrentUser user, long me) {
        var s = shifts.shift(g.shiftId(), false);
        if (!time.now().isAfter(s.endsAt()) && access.present(s, user) && access.inWindow(s)) return Optional.of(s);
        return nextShift(s)
                .filter(next -> shifts.members(next.id()).stream()
                        .anyMatch(m -> m.staffId() == me && m.presentAt(later(time.now(), next.startsAt()))));
    }

    /** Ca sau: ca cùng tầng bắt đầu sớm nhất sau ca của gói, trong 24 giờ sau khi ca kết thúc (không xét cờ bàn giao). */
    private Optional<WorkShift> nextShift(WorkShift s) {
        return shifts
                .floorRange(
                        s.scopeId(),
                        s.startsAt(),
                        s.endsAt()
                                .plus(parameters.read(ParameterCode.CFG_M09_09).asDuration()))
                .stream()
                .filter(n -> n.id() != s.id()
                        && n.startsAt().isAfter(s.startsAt())
                        && Set.of("PUBLISHED", "IN_PROGRESS").contains(n.status()))
                .min(Comparator.comparing(WorkShift::startsAt).thenComparingLong(WorkShift::id));
    }

    private PersonalHandoverView view(PersonalHandoverGiven g, long viewer) {
        var taskIds = g.details().items().stream()
                .filter(i -> TASK.equals(i.type()))
                .map(Item::id)
                .toList();
        var refs = g.details().items().stream()
                .filter(i -> !TASK.equals(i.type()) && !DOSE.equals(i.type()))
                .map(i -> new SourceRef(i.type(), i.id()))
                .toList();
        var taskRows = taskIds.isEmpty()
                ? Map.<Long, com.eldercare.backend.care.api.dto.TaskHandoverView>of()
                : tasks.currentStatus(taskIds);
        var alertRows = refs.isEmpty()
                ? Map.<SourceRef, com.eldercare.backend.incident.api.dto.AlertHandoverView>of()
                : alerts.currentStatus(refs);
        var shift = shifts.shift(g.shiftId(), false);
        var doses = shiftDoses(shift, doseResidents(g));
        var items = new ArrayList<PersonalHandoverView.Item>();
        for (var i : g.details().items()) {
            if (TASK.equals(i.type())) {
                var t = taskRows.get(i.id());
                if (t != null) items.add(new PersonalHandoverView.Item(TASK, i.id(), t.description(), t.status()));
            } else if (DOSE.equals(i.type())) {
                var d = doses.get(i.doseKey());
                String title = "Người cao tuổi #" + i.residentId() + " · " + DOSE_TIME.format(i.plannedAt());
                items.add(new PersonalHandoverView.Item(
                        DOSE,
                        i.id(),
                        title,
                        d == null ? "UNAVAILABLE" : d.status().name()));
            } else {
                var a = alertRows.get(new SourceRef(i.type(), i.id()));
                if (a != null) {
                    String prefix = "INCIDENT".equals(i.type()) ? "Sự cố #" : "Cảnh báo #";
                    items.add(new PersonalHandoverView.Item(
                            i.type(), i.id(), prefix + i.id() + " · " + a.description(), a.status()));
                }
            }
        }
        var approval = store.approval(g);
        var commands = new ArrayList<String>();
        if (g.staffId() == viewer && access.permitted(Operation.UPDATE, shift, true, users.getObject()))
            commands.add("cancel");
        boolean manages =
                manager(g, users.getObject()) && access.permitted(Operation.APPROVE, shift, true, users.getObject());
        if (manages && approval.isEmpty()) commands.add("approve");
        if (approval.filter(a -> a.assignedStaffId() == viewer).isPresent()
                && receivable(g, users.getObject(), viewer)
                && receivingShift(g, users.getObject(), viewer)
                        .filter(s -> access.permitted(Operation.CONFIRM, s, true, users.getObject()))
                        .isPresent()) commands.add("receive");
        return new PersonalHandoverView(
                g.key(),
                g.staffId(),
                name(g.staffId()),
                g.shiftId(),
                g.details().floorAreaId(),
                g.givenAt(),
                g.staffId() == viewer,
                items,
                approval.isPresent() ? "APPROVED" : "PENDING_APPROVAL",
                approval.map(PersonalHandoverGiven.Approval::assignedStaffId).orElse(null),
                approval.map(a -> name(a.assignedStaffId())).orElse(null),
                commands,
                manages && approval.isEmpty() ? recipients(g) : List.of());
    }

    @Transactional
    public void approve(String key, long recipient) {
        var parts = parse(key);
        shifts.shift(parts[1], true);
        var g = store.open(parts[0], parts[1], parts[2]).orElseThrow(() -> blocked("Đơn đã nhận hoặc đã hủy"));
        var user = users.getObject();
        if (!manager(g, user) || !access.permitted(Operation.APPROVE, shifts.shift(g.shiftId(), false), true, user))
            throw new PermissionDeniedException(
                    "Chỉ Trưởng tầng được giao và có quyền duyệt bàn giao mới được duyệt đơn");
        if (store.approval(g).isPresent()) throw blocked("Đơn đã được duyệt");
        var account = accounts.byStaff(recipient)
                .filter(a -> a.status() == AccountStatus.ACTIVE)
                .orElseThrow(() -> unmet("Người nhận phải có tài khoản đang hoạt động"));
        validateRecipient(g, recipient, account.roles());
        var taskIds = g.details().items().stream()
                .filter(i -> TASK.equals(i.type()))
                .map(Item::id)
                .toList();
        var refs = g.details().items().stream()
                .filter(i -> !TASK.equals(i.type()) && !DOSE.equals(i.type()))
                .map(i -> new SourceRef(i.type(), i.id()))
                .toList();
        var problems = new ArrayList<String>(tasks.takeoverProblems(taskIds, recipient, account.roles()));
        problems.addAll(alerts.takeoverProblems(refs, account.accountId()));
        if (!problems.isEmpty())
            throw new ConditionNotMetException(
                    problems.stream().map(p -> new UnmetCondition("Q-476", p)).toList());
        var now = time.now();
        store.approve(g, recipient, user.staffId().orElseThrow(), now);
        log(g, "PERSONAL_HANDOVER_APPROVED", recipient);
        var shift = shifts.shift(g.shiftId(), false);
        var notices = notifications.personal(
                "PERSONAL_HANDOVER_APPROVED",
                key,
                shift,
                now,
                "Đơn bàn giao của " + name(g.staffId()) + " đã được duyệt, chờ " + name(recipient) + " nhận",
                recipient,
                g.staffId());
        events.publishEvent(new PersonalHandoverChanged(key, "APPROVED", now, notices));
    }

    /** Đơn chờ người dùng hiện tại duyệt (Trưởng tầng được giao của tầng, đơn chưa duyệt), kèm tên người giao. */
    public List<Map.Entry<PersonalHandoverGiven, String>> awaitingMyApproval() {
        var user = users.getObject();
        if (!user.roles().contains(Role.FLOOR_MANAGER)) return List.of();
        return store.pending(Instant.EPOCH).stream()
                .filter(g -> manager(g, user) && store.approval(g).isEmpty())
                .map(g -> Map.entry(g, name(g.staffId())))
                .toList();
    }

    private boolean manager(PersonalHandoverGiven g, CurrentUser u) {
        return u.roles().contains(Role.FLOOR_MANAGER)
                && u.staffId().isPresent()
                && duties.assignedFloorManager(g.details().floorAreaId(), time.now())
                        .filter(u.staffId().get()::equals)
                        .isPresent();
    }

    private static boolean roleAllowed(PersonalHandoverGiven g, Set<Role> roles) {
        return roles.contains(Role.valueOf(g.details().role()))
                || "CAREGIVER".equals(g.details().role()) && roles.contains(Role.NURSING_STAFF);
    }

    private void validateRecipient(PersonalHandoverGiven g, long recipient, Set<Role> roles) {
        if (!roleAllowed(g, roles))
            throw unmet("Người nhận phải cùng vai trò; Điều dưỡng được nhận thay Nhân viên chăm sóc");
        if (recipient == g.staffId()) throw unmet("Không tự nhận đơn của mình");
        if (staff.find(recipient).filter(p -> "WORKING".equals(p.status())).isEmpty())
            throw unmet("Người nhận không còn đang làm việc");
        var account = accounts.byStaff(recipient)
                .filter(a -> a.status() == AccountStatus.ACTIVE)
                .orElseThrow(() -> unmet("Tài khoản người nhận không hoạt động"));
        if (!receivable(g, participant(account.accountId(), recipient, roles), recipient))
            throw unmet("Người nhận phải cùng tầng và có tên trong ca này hoặc ca sau");
    }

    private List<PersonalHandoverView.Recipient> recipients(PersonalHandoverGiven g) {
        var s = shifts.shift(g.shiftId(), false);
        var ids = new LinkedHashSet<Long>();
        shifts.members(s.id()).forEach(m -> ids.add(m.staffId()));
        nextShift(s).ifPresent(n -> shifts.members(n.id()).forEach(m -> ids.add(m.staffId())));
        var result = new ArrayList<PersonalHandoverView.Recipient>();
        for (long id : ids) {
            var account = accounts.byStaff(id);
            if (account.isEmpty()) continue;
            try {
                validateRecipient(g, id, account.get().roles());
                var taskIds = g.details().items().stream()
                        .filter(i -> TASK.equals(i.type()))
                        .map(Item::id)
                        .toList();
                if (!tasks.takeoverProblems(taskIds, id, account.get().roles()).isEmpty()) continue;
                var refs = g.details().items().stream()
                        .filter(i -> !TASK.equals(i.type()) && !DOSE.equals(i.type()))
                        .map(i -> new SourceRef(i.type(), i.id()))
                        .toList();
                if (!alerts.takeoverProblems(refs, account.get().accountId()).isEmpty()) continue;
                result.add(new PersonalHandoverView.Recipient(
                        id,
                        name(id),
                        account.get().roles().contains(Role.NURSING_STAFF) ? "NURSING_STAFF" : "CAREGIVER"));
            } catch (ConditionNotMetException ignored) {
                // Chỉ hiển thị người có thể nhận; lệnh duyệt/nhận kiểm lại.
            }
        }
        return List.copyOf(result);
    }

    private static CurrentUser participant(long account, long person, Set<Role> roles) {
        return new CurrentUser() {
            public long accountId() {
                return account;
            }

            public Optional<Long> staffId() {
                return Optional.of(person);
            }

            public Set<Role> roles() {
                return roles;
            }

            public com.eldercare.backend.administration.account.api.dto.AccountType type() {
                return com.eldercare.backend.administration.account.api.dto.AccountType.STAFF;
            }

            public Optional<Long> familyMemberId() {
                return Optional.empty();
            }

            public Optional<Long> residentId() {
                return Optional.empty();
            }

            public boolean isScheduler() {
                return false;
            }

            public String deviceId() {
                return "";
            }

            public com.eldercare.backend.administration.account.api.dto.AccessChannel channel() {
                return com.eldercare.backend.administration.account.api.dto.AccessChannel.STAFF_APP;
            }
        };
    }

    private void log(PersonalHandoverGiven g, String action, Long recipient) {
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction(action, false))
                .entity("M09.PERSONAL_HANDOVER", g.staffId())
                .after(Map.of("key", g.key(), "recipient", recipient == null ? 0 : recipient))
                .basis(new Basis("Q-476", null, g.shiftId(), null))
                .build());
    }

    private static Role careRole(CurrentUser user) {
        return user.roles().stream()
                .filter(CARE_ROLES::contains)
                .min(Comparator.naturalOrder())
                .orElseThrow(() ->
                        new PermissionDeniedException("Chỉ Điều dưỡng, Nhân viên chăm sóc bàn giao việc còn lại"));
    }

    private String name(long staffId) {
        return staff.find(staffId).map(p -> p.fullName()).orElse("Nhân viên #" + staffId);
    }

    private static Instant later(Instant a, Instant b) {
        return a.isAfter(b) ? a : b;
    }

    private static long[] parse(String key) {
        try {
            var p = key.split("-");
            if (p.length != 3) throw new NotFoundException();
            return new long[] {Long.parseLong(p[0]), Long.parseLong(p[1]), Long.parseLong(p[2])};
        } catch (NumberFormatException e) {
            throw new NotFoundException();
        }
    }

    private static BusinessException blocked(String message) {
        return new BusinessException(HttpStatus.CONFLICT, "CONDITION_NOT_MET", message);
    }

    private static ConditionNotMetException unmet(String message) {
        return new ConditionNotMetException(List.of(new UnmetCondition("Q-476", message)));
    }
}
