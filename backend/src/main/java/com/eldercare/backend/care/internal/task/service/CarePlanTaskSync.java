package com.eldercare.backend.care.internal.task.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.spi.BedAllocationApi;
import com.eldercare.backend.administration.account.api.spi.BedAllocationView;
import com.eldercare.backend.care.api.dto.CarePlanItemView;
import com.eldercare.backend.care.api.dto.TaskStatus;
import com.eldercare.backend.care.api.events.CarePlanChanged;
import com.eldercare.backend.care.api.spi.ShiftStaffPort;
import com.eldercare.backend.care.api.spi.TaskSourcePort.SourceType;
import com.eldercare.backend.care.internal.careplan.domain.CarePlanItemSequence;
import com.eldercare.backend.care.internal.careplan.service.CarePlanQueries;
import com.eldercare.backend.care.internal.task.domain.CareTask;
import com.eldercare.backend.care.internal.task.domain.CareTaskDraft;
import com.eldercare.backend.care.internal.task.persistence.CareTaskStore;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * Q-507 (chủ dự án 2026-12-08): kế hoạch chăm sóc có hiệu lực (lần lưu đầu: ngay; sửa: từ ngày hôm sau, theo các ngày Bác
 * sĩ chọn) thì các ca Trưởng tầng đã gửi việc tự cập nhật, không chờ Trưởng tầng gửi lại: mốc mới thành việc giao theo vai
 * trò cho người đã phân cho người cao tuổi trong ca; việc Chưa đến hạn của mục đã bỏ, đổi giờ (và việc mặc định theo mốc
 * sinh hoạt khi người đó nay có kế hoạch) tự hủy. Ca chưa gửi việc nào để nguyên, việc vào ca ở lần gửi của Trưởng tầng.
 * Là tác động kèm lệnh Lưu kế hoạch của Bác sĩ (Q-306 vẫn giữ: không tự sinh khi không có lệnh). Chạy cùng giao dịch với
 * lệnh Lưu hoặc job cho kế hoạch hiệu lực.
 */
@Service
public class CarePlanTaskSync {
    /**
     * Ca đã gửi đến hết tháng sau (lịch ca công bố theo tháng; Trưởng tầng gửi theo tuần, Q-497 điểm 8). Mốc theo lịch,
     * không phải hằng thời lượng (constitution XIII).
     */
    static Instant horizon(BusinessTime time) {
        return time.startOfDay(time.today().withDayOfMonth(1).plusMonths(2));
    }

    private static final Reason PLAN_CHANGED = new Reason("Kế hoạch chăm sóc thay đổi");
    private static final String RULE = "PLAN_CHANGED";

    private final CareTaskService commands;
    private final CareTaskValidator validator;
    private final CareTaskStore tasks;
    private final CarePlanQueries plans;
    private final BedAllocationApi beds;
    private final CurrentUser user;
    private final BusinessTime time;

    public CarePlanTaskSync(
            CareTaskService commands,
            CareTaskValidator validator,
            CareTaskStore tasks,
            CarePlanQueries plans,
            BedAllocationApi beds,
            CurrentUser user,
            BusinessTime time) {
        this.commands = commands;
        this.validator = validator;
        this.tasks = tasks;
        this.plans = plans;
        this.beds = beds;
        this.user = user;
        this.time = time;
    }

    @EventListener
    public void on(CarePlanChanged event) {
        var now = time.now();
        var floor = beds.openAt(event.residentId(), now).map(BedAllocationView::floorAreaId);
        if (floor.isEmpty()) return;
        // Job (không có người dùng) ghi người lập là Bác sĩ đã lưu kế hoạch
        long actor = user.isScheduler() ? plans.author(event.newVersionId()) : user.accountId();
        var shifts = commands.staff().publishedShifts(floor.get(), now, horizon(time)).stream()
                .filter(s -> s.endsAt().isAfter(now))
                .sorted(Comparator.comparing(ShiftStaffPort.ShiftView::startsAt))
                .toList();
        for (var shift : shifts) sync(event.residentId(), shift, now, actor);
    }

    private void sync(long residentId, ShiftStaffPort.ShiftView shift, Instant now, long actor) {
        var inShift = tasks.inShift(shift.id());
        boolean sent =
                inShift.stream().anyMatch(t -> t.status() != TaskStatus.DRAFT && t.status() != TaskStatus.CANCELLED);
        if (!sent) return;
        var own = inShift.stream()
                .filter(t -> t.residentId() != null && t.residentId() == residentId)
                .toList();

        // Mốc của kế hoạch hiệu lực vào từng ngày của ca, từ bây giờ trở đi
        record Occurrence(CarePlanItemView item, Instant at) {}
        var wanted = new java.util.ArrayList<Occurrence>();
        boolean hasPlan = false;
        var last = shift.endsAt().minusNanos(1).atZone(BusinessTime.ZONE).toLocalDate();
        for (var day = shift.startsAt().atZone(BusinessTime.ZONE).toLocalDate();
                !day.isAfter(last);
                day = day.plusDays(1)) {
            var items = plans.effectiveOn(residentId, day).map(p -> p.items()).orElseGet(List::of);
            hasPlan |= !items.isEmpty();
            for (var item : items)
                for (var at : CarePlanItemSequence.withinShift(item, shift.startsAt(), shift.endsAt()))
                    if (at.atZone(BusinessTime.ZONE).toLocalDate().equals(day) && !at.isBefore(now))
                        wanted.add(new Occurrence(item, at));
        }
        Set<String> keys = new HashSet<>();
        wanted.forEach(o -> keys.add(o.item().id() + "@" + o.at()));

        for (var task : own) {
            if (task.status() != TaskStatus.NOT_YET_DUE || task.plannedAt().isBefore(now)) continue;
            boolean stale = task.basisType() == SourceType.CARE_PLAN_ITEM
                            && !keys.contains(task.basisId() + "@" + task.plannedAt())
                    || task.basisType() == SourceType.DAILY_ROUTINE && hasPlan;
            if (stale) cancel(task);
        }
        for (var o : wanted) {
            var performer = CareWeekPlanning.performer(
                    commands.staff().assignments(residentId, shift.id()),
                    o.item().performerRole());
            var draft = new CareTaskDraft(
                    residentId,
                    null,
                    null,
                    o.item().taskTypeId(),
                    SourceType.CARE_PLAN_ITEM,
                    o.item().id(),
                    null,
                    o.at(),
                    o.item().windowBeforeMinutes(),
                    o.item().windowAfterMinutes(),
                    o.item().importance(),
                    performer.orElse(null),
                    performer.isEmpty());
            var result = validator.validate(draft, shift, now, actor, null);
            if (!result.codes().isEmpty()) continue;
            try {
                commands.record(null, tasks.insert(result.task()), "CREATED", null, true);
            } catch (DuplicateKeyException duplicate) {
                // Mốc đã có việc
            }
        }
    }

    private void cancel(CareTask candidate) {
        var before = tasks.get(candidate.id(), true);
        if (before.status() != TaskStatus.NOT_YET_DUE) return;
        var after = tasks.transition(before, TaskStatus.CANCELLED, time.now(), PLAN_CHANGED.value(), RULE);
        commands.record(before, after, "CANCELLED_ON_PLAN_CHANGE", PLAN_CHANGED, true);
    }
}
