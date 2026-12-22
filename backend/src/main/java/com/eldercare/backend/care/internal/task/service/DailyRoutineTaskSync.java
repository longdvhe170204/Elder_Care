package com.eldercare.backend.care.internal.task.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.spi.BedAllocationApi;
import com.eldercare.backend.care.api.dto.CareEventContext;
import com.eldercare.backend.care.api.dto.CarePlanItemView;
import com.eldercare.backend.care.api.dto.Importance;
import com.eldercare.backend.care.api.dto.TaskStatus;
import com.eldercare.backend.care.api.events.CareTaskAdded;
import com.eldercare.backend.care.api.spi.ShiftStaffPort;
import com.eldercare.backend.care.api.spi.TaskSourcePort.SourceType;
import com.eldercare.backend.care.internal.careplan.service.CarePlanQueries;
import com.eldercare.backend.care.internal.catalog.domain.CareCatalogKinds;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineChanged;
import com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineKinds;
import com.eldercare.backend.care.internal.dailyschedule.service.DailyRoutineTaskSource;
import com.eldercare.backend.care.internal.task.domain.CareTask;
import com.eldercare.backend.care.internal.task.domain.CareTaskDraft;
import com.eldercare.backend.care.internal.task.persistence.CareTaskStore;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * Chủ dự án 2026-12-08: Quản lý viện thêm, sửa, ngừng mốc sinh hoạt có loại công việc thì các ca Trưởng tầng đã gửi việc,
 * từ ngày mốc áp dụng, tự cập nhật, không chờ Trưởng tầng gửi lại; ngày cũ giữ nguyên. Chỉ người cao tuổi ở mức chăm
 * sóc mốc áp dụng (Q-506); người đã có kế hoạch Hiệu lực chỉ nhận mốc riêng của mức (Q-572). Việc mới giao theo vai trò
 * cho người đã phân trong ca và báo người đó (CareTaskAdded); việc Chưa đến hạn của mốc nay không còn (ngừng, đổi giờ, đổi
 * mức) tự hủy. Ca chưa gửi việc nào để nguyên. Là tác động kèm lệnh của Quản lý viện, cùng giao dịch (như Q-507).
 */
@Service
public class DailyRoutineTaskSync {
    private static final Reason ROUTINE_CHANGED = new Reason("Mốc sinh hoạt thay đổi");
    private static final String RULE = "ROUTINE_CHANGED";
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");
    private static final Set<ResidentStatus> PRESENT = Set.of(
            ResidentStatus.IN_RESIDENCE,
            ResidentStatus.TEMPORARILY_ABSENT,
            ResidentStatus.HOSPITALIZED,
            ResidentStatus.OFF_SITE_ACTIVITY);

    private final CareTaskService commands;
    private final CareTaskValidator validator;
    private final CareTaskStore tasks;
    private final CareTaskNotices notices;
    private final CarePlanQueries plans;
    private final CareCatalogStore catalogs;
    private final DailyRoutineTaskSource routines;
    private final ResidentApi residents;
    private final BedAllocationApi beds;
    private final ApplicationEventPublisher events;
    private final CurrentUser user;
    private final BusinessTime time;

    public DailyRoutineTaskSync(
            CareTaskService commands,
            CareTaskValidator validator,
            CareTaskStore tasks,
            CareTaskNotices notices,
            CarePlanQueries plans,
            CareCatalogStore catalogs,
            DailyRoutineTaskSource routines,
            ResidentApi residents,
            BedAllocationApi beds,
            ApplicationEventPublisher events,
            CurrentUser user,
            BusinessTime time) {
        this.commands = commands;
        this.validator = validator;
        this.tasks = tasks;
        this.notices = notices;
        this.plans = plans;
        this.catalogs = catalogs;
        this.routines = routines;
        this.residents = residents;
        this.beds = beds;
        this.events = events;
        this.user = user;
        this.time = time;
    }

    @EventListener
    public void on(DailyRoutineChanged event) {
        var routine = catalogs.require(DailyRoutineKinds.DAILY_ROUTINES, event.routineId());
        // Mốc chỉ hiện trên lịch chung không tác động công việc. Khi bỏ loại công việc, vẫn xử lý việc đã lập,
        // kể cả khi phiên bản có loại công việc đã bị thay bởi lần sửa khác trong cùng ngày.
        if (routine.attributes().versions().stream().noneMatch(v -> v.taskTypeId() != null)
                && tasks.forSource(SourceType.DAILY_ROUTINE, event.routineId()).isEmpty()) return;
        var now = time.now();
        var start = time.startOfDay(event.from());
        var from = start.isAfter(now) ? start : now;
        var to = CarePlanTaskSync.horizon(time);
        // Ca đêm bắt đầu hôm trước vẫn có thể có giờ từ ngày áp dụng
        var dayBefore =
                time.startOfDay(java.time.LocalDate.ofInstant(from, com.eldercare.backend.common.time.BusinessTime.ZONE)
                        .minusDays(1));
        for (long shiftId : tasks.sentShifts(dayBefore, to)) {
            // Việc trỏ tới ca không còn (dữ liệu lệch) thì bỏ qua ca đó, không làm hỏng lệnh lưu mốc sinh hoạt
            var found = commands.staff().shift(shiftId);
            if (found.isEmpty()) continue;
            var shift = found.get();
            if (!shift.published()
                    || !shift.endsAt().isAfter(from)
                    || !shift.startsAt().isBefore(to)) continue;
            sync(event.routineId(), shift, from.isAfter(shift.startsAt()) ? from : shift.startsAt(), now);
        }
    }

    private void sync(long routineId, ShiftStaffPort.ShiftView shift, Instant from, Instant now) {
        var inShift = tasks.inShift(shift.id());
        for (long resident : residents.byStatus(PRESENT)) {
            if (!inFloor(resident, shift)
                    && commands.staff().assignments(resident, shift.id()).isEmpty()) continue;
            var items = new ArrayList<CarePlanItemView>();
            var last = shift.endsAt().minusNanos(1).atZone(BusinessTime.ZONE).toLocalDate();
            for (var day = from.atZone(BusinessTime.ZONE).toLocalDate(); !day.isAfter(last); day = day.plusDays(1))
                plans.effectiveOn(resident, day).ifPresent(p -> items.addAll(p.items()));
            Set<Instant> wanted = new HashSet<>();
            for (var source : routines.sources(resident, from, shift.endsAt()))
                if (source.id() == routineId
                        && !source.at().isBefore(now)
                        && routines.applies(routineId, source.at(), items)) wanted.add(source.at());
            for (var task : inShift) {
                if (task.residentId() == null
                        || task.residentId() != resident
                        || task.basisType() != SourceType.DAILY_ROUTINE
                        || task.basisId() == null
                        || task.basisId() != routineId) continue;
                if (!wanted.remove(task.plannedAt())
                        && task.status() == TaskStatus.NOT_YET_DUE
                        && !task.plannedAt().isBefore(from)) cancel(task);
            }
            for (var at : wanted) add(routineId, resident, shift, at, now, user.accountId());
        }
    }

    /** Lập việc của mốc trong ca đã gửi và báo người làm; mốc đã có việc thì bỏ qua. */
    void add(long routineId, long resident, ShiftStaffPort.ShiftView shift, Instant at, Instant now, long actor) {
        var typeId = routines.taskType(routineId, at);
        if (typeId.isEmpty()) return;
        var type = catalogs.require(CareCatalogKinds.TASK_TYPES, typeId.get());
        var performer = CareWeekPlanning.performer(
                commands.staff().assignments(resident, shift.id()),
                type.attributes().defaultRole());
        var name = routines.titles().apply(typeId.get(), at);
        var draft = new CareTaskDraft(
                resident,
                null,
                null,
                type.id(),
                SourceType.DAILY_ROUTINE,
                routineId,
                name,
                at,
                null,
                null,
                Importance.valueOf(type.attributes().defaultImportance()),
                performer.orElse(null),
                performer.isEmpty());
        var result = validator.validate(draft, shift, now, actor, null);
        if (!result.codes().isEmpty()) return;
        CareTask task;
        try {
            task = tasks.insert(result.task());
        } catch (DuplicateKeyException duplicate) {
            return; // Mốc đã có việc
        }
        commands.record(null, task, "CREATED", null, true);
        var title = "Việc chăm sóc mới: " + Optional.ofNullable(name).orElse(type.name()) + " lúc "
                + HOUR.format(at.atZone(BusinessTime.ZONE));
        events.publishEvent(new CareTaskAdded(
                task.id(),
                task.floorAreaId(),
                title,
                new CareEventContext(
                        "M04.TASK",
                        task.id(),
                        "ROUTINE_ADDED",
                        now,
                        Optional.of(task.floorAreaId()),
                        notices.performer(task))));
    }

    private boolean inFloor(long resident, ShiftStaffPort.ShiftView shift) {
        var floor = BedAllocationApi.floorAt(beds, resident, shift.startsAt());
        var now = time.now();
        if (floor.isEmpty() && now.isAfter(shift.startsAt()) && now.isBefore(shift.endsAt()))
            floor = BedAllocationApi.floorAt(beds, resident, now);
        return floor.map(f -> f == shift.floorAreaId()).orElse(false);
    }

    private void cancel(CareTask candidate) {
        var before = tasks.get(candidate.id(), true);
        if (before.status() != TaskStatus.NOT_YET_DUE) return;
        var after = tasks.transition(before, TaskStatus.CANCELLED, time.now(), ROUTINE_CHANGED.value(), RULE);
        commands.record(before, after, "CANCELLED_ON_ROUTINE_CHANGE", ROUTINE_CHANGED, true);
    }
}
