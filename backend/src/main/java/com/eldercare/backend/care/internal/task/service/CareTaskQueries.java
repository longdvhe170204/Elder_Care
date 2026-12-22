package com.eldercare.backend.care.internal.task.service;

import com.eldercare.backend.administration.account.api.*;
import com.eldercare.backend.administration.account.api.dto.*;
import com.eldercare.backend.administration.account.api.spi.BedAllocationApi;
import com.eldercare.backend.administration.account.api.spi.BedAllocationView;
import com.eldercare.backend.admission.api.ContractReadApi;
import com.eldercare.backend.care.api.*;
import com.eldercare.backend.care.api.dto.CarePlanItemView;
import com.eldercare.backend.care.api.dto.CarePlanView;
import com.eldercare.backend.care.api.spi.ShiftStaffPort;
import com.eldercare.backend.care.api.spi.TaskSourcePort;
import com.eldercare.backend.care.internal.careplan.domain.CarePlanItemSequence;
import com.eldercare.backend.care.internal.careplan.service.CarePlanQueries;
import com.eldercare.backend.care.internal.dailyschedule.service.DailyRoutineTaskSource;
import com.eldercare.backend.care.internal.task.domain.*;
import com.eldercare.backend.care.internal.task.persistence.CareTaskStore;
import com.eldercare.backend.common.error.*;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CareTaskQueries {
    private final CareTaskStore tasks;
    private final CareTaskService commands;
    private final ResidentApi residents;
    private final BedAllocationApi beds;
    private final CarePlanQueries plans;
    private final List<TaskSourcePort> sources;
    private final PermissionApi permissions;
    private final CurrentUser user;
    private final BusinessTime time;
    private final ContractReadApi contracts;
    private final DailyRoutineTaskSource routines;

    public CareTaskQueries(
            CareTaskStore tasks,
            CareTaskService commands,
            ResidentApi residents,
            BedAllocationApi beds,
            CarePlanQueries plans,
            List<TaskSourcePort> sources,
            PermissionApi permissions,
            CurrentUser user,
            BusinessTime time,
            ContractReadApi contracts,
            DailyRoutineTaskSource routines) {
        this.routines = routines;
        this.tasks = tasks;
        this.commands = commands;
        this.residents = residents;
        this.beds = beds;
        this.plans = plans;
        this.sources = List.copyOf(sources);
        this.permissions = permissions;
        this.user = user;
        this.time = time;
        this.contracts = contracts;
    }

    @RequiresPermission(function = Function.SHIFT_TASK_PLANNING, operation = Operation.VIEW)
    public List<CareTask> inShift(Target target, long id) {
        return tasks.inShift(id);
    }

    @RequiresPermission(function = Function.TASK_CHECKLIST, operation = Operation.VIEW)
    public CareTask get(Target target, long id) {
        return tasks.get(id, false);
    }

    @RequiresPermission(function = Function.TASK_CHECKLIST, operation = Operation.VIEW)
    public CareTaskClosure closure(Target target, long id) {
        return tasks.closure(id);
    }

    @RequiresPermission(function = Function.SHIFT_TASK_PLANNING, operation = Operation.VIEW)
    public CareShiftSources sources(Target target, long id) {
        var s = commands.shift(id);
        var staff = commands.staff();
        var rows = new ArrayList<CareShiftSources.ResidentSources>();
        var date = s.startsAt().atZone(BusinessTime.ZONE).toLocalDate();
        var lastDate = s.endsAt().minusNanos(1).atZone(BusinessTime.ZONE).toLocalDate();
        for (long resident : residents.byStatus(Set.of(
                ResidentStatus.IN_RESIDENCE,
                ResidentStatus.TEMPORARILY_ABSENT,
                ResidentStatus.HOSPITALIZED,
                ResidentStatus.OFF_SITE_ACTIVITY))) {
            var assigned = staff.assignments(resident, id);
            boolean inFloor = inFloorDuring(resident, s);
            if (!inFloor && assigned.isEmpty()) continue;
            if (!permissions
                    .hasPermission(
                            user,
                            new PermissionKey(Function.SHIFT_TASK_PLANNING, Operation.VIEW),
                            new Target("M04.TASK", "0", resident, s.floorAreaId()))
                    .allowed()) continue;
            var planItems = new LinkedHashMap<Long, CarePlanItemView>();
            var planOccurrences = new ArrayList<CareShiftSources.PlanOccurrence>();
            for (var day = date; !day.isAfter(lastDate); day = day.plusDays(1)) {
                var effective = plans.effectiveOn(resident, day)
                        .map(CarePlanView::items)
                        .orElseGet(List::of);
                for (var item : effective) {
                    planItems.putIfAbsent(item.id(), item);
                    for (var at : CarePlanItemSequence.withinShift(item, s.startsAt(), s.endsAt())) {
                        if (at.atZone(BusinessTime.ZONE).toLocalDate().equals(day)) {
                            planOccurrences.add(new CareShiftSources.PlanOccurrence(item.id(), at));
                        }
                    }
                }
            }
            var items = List.copyOf(planItems.values());
            // Q-572: đã có kế hoạch thì chỉ còn mốc riêng của mức chăm sóc
            var other = sources.stream()
                    .flatMap(source -> source.sources(resident, s.startsAt(), s.endsAt()).stream())
                    .filter(v -> v.type() != TaskSourcePort.SourceType.DAILY_ROUTINE
                            || routines.applies(v.id(), v.at(), items))
                    .toList();
            rows.add(new CareShiftSources.ResidentSources(
                    resident, residents.status(resident).name(), assigned, items, List.copyOf(planOccurrences), other));
        }
        return new CareShiftSources(s, List.copyOf(staff.members(id)), List.copyOf(rows));
    }

    /**
     * Người cao tuổi có giường ở tầng của ca tại giờ bắt đầu ca; ca đang diễn ra thì xét cả tại bây giờ (BF-02 bước 1:
     * người tiếp nhận giữa ca có công việc từ lúc nhận giường). Người bán trú không có giường thuộc ca của tầng khu nghỉ
     * bán trú (Q-403) khi lịch đến trùng giờ ca (bán trú không qua đêm, Q-286).
     */
    private boolean inFloorDuring(long resident, ShiftStaffPort.ShiftView s) {
        var floor = beds.openAt(resident, s.startsAt()).map(BedAllocationView::floorAreaId);
        var now = time.now();
        if (floor.isEmpty() && now.isAfter(s.startsAt()) && now.isBefore(s.endsAt()))
            floor = beds.openAt(resident, now).map(BedAllocationView::floorAreaId);
        if (floor.isPresent()) return floor.get() == s.floorAreaId();
        return beds.dayCareFloorAt(resident, s.startsAt())
                        .map(f -> f == s.floorAreaId())
                        .orElse(false)
                && visitsDuring(resident, s);
    }

    private boolean visitsDuring(long resident, ShiftStaffPort.ShiftView s) {
        var last = s.endsAt().minusNanos(1).atZone(BusinessTime.ZONE).toLocalDate();
        for (var day = s.startsAt().atZone(BusinessTime.ZONE).toLocalDate(); !day.isAfter(last); day = day.plusDays(1))
            for (var visit : contracts.attendanceOn(resident, day)) {
                var arrival = day.atTime(visit.arrivalTime())
                        .atZone(BusinessTime.ZONE)
                        .toInstant();
                var departure = day.atTime(visit.departureTime())
                        .atZone(BusinessTime.ZONE)
                        .toInstant();
                if (arrival.isBefore(s.endsAt()) && departure.isAfter(s.startsAt())) return true;
            }
        return false;
    }
}
