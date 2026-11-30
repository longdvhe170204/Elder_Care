package com.eldercare.backend.staffing.internal.handover.service;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.care.api.TaskHandoverApi;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.*;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.incident.api.AlertHandoverApi;
import com.eldercare.backend.incident.api.AlertHandoverApi.SourceRef;
import com.eldercare.backend.staffing.api.events.PersonalHandoverChanged;
import com.eldercare.backend.staffing.internal.handover.domain.PersonalHandoverGiven;
import com.eldercare.backend.staffing.internal.handover.domain.PersonalHandoverGiven.Details;
import com.eldercare.backend.staffing.internal.handover.domain.PersonalHandoverGiven.Item;
import com.eldercare.backend.staffing.internal.handover.domain.PersonalHandoverView;
import com.eldercare.backend.staffing.internal.handover.persistence.PersonalHandoverStore;
import com.eldercare.backend.staffing.internal.shift.domain.WorkShift;
import com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore;
import com.eldercare.backend.staffing.internal.staff.persistence.StaffStore;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Q-467: bàn giao việc còn lại giữa ca. Người giao không chọn người nhận; người cùng vai trò, cùng tầng, có tên trong
 * ca này hoặc ca sau nhận một lần cả gói. Công việc (005), sự cố, cảnh báo (007) chuyển trong cùng transaction.
 */
@Service
public class PersonalHandoverService {
    public static final String TASK = "CARE_TASK";
    private static final Set<Role> CARE_ROLES = Set.of(Role.NURSING_STAFF, Role.CAREGIVER);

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
            ParameterApi parameters) {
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

    @Transactional
    public PersonalHandoverView give(long shiftId) {
        var user = users.getObject();
        long me = user.staffId().orElseThrow(() -> new PermissionDeniedException("Chỉ nhân viên được bàn giao"));
        Role role = careRole(user);
        var s = shifts.shift(shiftId, false);
        if (s.scopeId() == null || !access.present(s, user) || !access.inWindow(s))
            throw new PermissionDeniedException("Chỉ người đang trong ca của tầng được bàn giao việc còn lại");
        var items = new ArrayList<Item>();
        tasks.openOf(shiftId, me).forEach(id -> items.add(new Item(TASK, id)));
        alerts.heldBy(user.accountId()).forEach(r -> items.add(new Item(r.group(), r.id())));
        if (items.isEmpty()) throw blocked("Không còn việc, sự cố hay cảnh báo để bàn giao");
        var now = time.now();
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
                        name(me) + " bàn giao " + items.size() + " việc còn lại, chờ người nhận",
                        null)));
        return view(given, me);
    }

    @Transactional
    public void cancel(long shiftId) {
        var user = users.getObject();
        long me = user.staffId().orElseThrow(() -> new PermissionDeniedException("Chỉ nhân viên được bàn giao"));
        var given = store.pendingOf(me, shiftId).orElseThrow(NotFoundException::new);
        store.close(given, false, Map.of("by", me));
    }

    @Transactional(readOnly = true)
    public List<PersonalHandoverView> visible() {
        var user = users.getObject();
        var me = user.staffId().orElse(null);
        if (me == null) return List.of();
        return store.pending(time.now().minus(Duration.ofDays(2))).stream()
                .filter(g -> g.staffId() == me || receivable(g, user, me))
                .map(g -> view(g, me))
                .toList();
    }

    /** Nguồn thuộc gói đang chờ, dạng {@code <nhóm bàn giao>:<id>} (TASK, INCIDENT, ALERT) cho nhãn ở bàn giao cuối ca. */
    @Transactional(readOnly = true)
    public Set<String> pendingSources() {
        var out = new HashSet<String>();
        for (var g : store.pending(time.now().minus(Duration.ofDays(2))))
            for (var i : g.details().items()) out.add((TASK.equals(i.type()) ? "TASK" : i.type()) + ":" + i.id());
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
        if (!user.roles().contains(Role.valueOf(given.details().role())))
            throw unmet("Người nhận phải cùng vai trò với người giao");
        if (!receivable(given, user, me)) throw unmet("Người nhận phải cùng tầng và có tên trong ca này hoặc ca sau");
        var taskIds = given.details().items().stream()
                .filter(i -> TASK.equals(i.type()))
                .map(Item::id)
                .toList();
        var refs = given.details().items().stream()
                .filter(i -> !TASK.equals(i.type()))
                .map(i -> new SourceRef(i.type(), i.id()))
                .toList();
        var problems = new ArrayList<String>();
        problems.addAll(tasks.takeoverProblems(taskIds, me, user.roles()));
        problems.addAll(alerts.takeoverProblems(refs, user.accountId()));
        if (!problems.isEmpty())
            throw new ConditionNotMetException(
                    problems.stream().map(p -> new UnmetCondition("Q-467", p)).toList());
        String note = "Nhận bàn giao từ " + name(given.staffId());
        tasks.transfer(taskIds, given.staffId(), me);
        long fromAccount = accounts.byStaff(given.staffId())
                .orElseThrow(() -> blocked("Người giao chưa có tài khoản"))
                .accountId();
        alerts.transferHeld(refs, fromAccount, user.accountId(), note);
        var now = time.now();
        store.close(given, true, Map.of("by", me, "at", now.toString()));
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

    /** Cùng vai trò, cùng tầng; có mặt trong ca của gói hoặc có tên trong ca sau của tầng. */
    private boolean receivable(PersonalHandoverGiven g, CurrentUser user, long me) {
        if (g.staffId() == me || !user.roles().contains(Role.valueOf(g.details().role()))) return false;
        var s = shifts.shift(g.shiftId(), false);
        if (access.present(s, user) && access.inWindow(s)) return true;
        return nextShift(s)
                .map(next -> shifts.members(next.id()).stream()
                        .anyMatch(m -> m.staffId() == me && m.presentAt(later(time.now(), next.startsAt()))))
                .orElse(false);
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
                .filter(n -> n.id() != s.id() && n.startsAt().isAfter(s.startsAt()))
                .min(Comparator.comparing(WorkShift::startsAt).thenComparingLong(WorkShift::id));
    }

    private PersonalHandoverView view(PersonalHandoverGiven g, long viewer) {
        var taskIds = g.details().items().stream()
                .filter(i -> TASK.equals(i.type()))
                .map(Item::id)
                .toList();
        var refs = g.details().items().stream()
                .filter(i -> !TASK.equals(i.type()))
                .map(i -> new SourceRef(i.type(), i.id()))
                .toList();
        var taskRows = taskIds.isEmpty()
                ? Map.<Long, com.eldercare.backend.care.api.dto.TaskHandoverView>of()
                : tasks.currentStatus(taskIds);
        var alertRows = refs.isEmpty()
                ? Map.<SourceRef, com.eldercare.backend.incident.api.dto.AlertHandoverView>of()
                : alerts.currentStatus(refs);
        var items = new ArrayList<PersonalHandoverView.Item>();
        for (var i : g.details().items()) {
            if (TASK.equals(i.type())) {
                var t = taskRows.get(i.id());
                if (t != null) items.add(new PersonalHandoverView.Item(TASK, i.id(), t.description(), t.status()));
            } else {
                var a = alertRows.get(new SourceRef(i.type(), i.id()));
                if (a != null) {
                    String prefix = "INCIDENT".equals(i.type()) ? "Sự cố #" : "Cảnh báo #";
                    items.add(new PersonalHandoverView.Item(
                            i.type(), i.id(), prefix + i.id() + " · " + a.description(), a.status()));
                }
            }
        }
        return new PersonalHandoverView(
                g.key(),
                g.staffId(),
                name(g.staffId()),
                g.shiftId(),
                g.details().floorAreaId(),
                g.givenAt(),
                g.staffId() == viewer,
                items);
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
        return new ConditionNotMetException(List.of(new UnmetCondition("Q-467", message)));
    }
}
