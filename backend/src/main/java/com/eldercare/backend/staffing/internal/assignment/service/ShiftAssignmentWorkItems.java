package com.eldercare.backend.staffing.internal.assignment.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.spi.DutyApi;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-075b, BF-02 bước 1 (kiểm thử 2026-12-07): ca đã công bố của tầng chưa kết thúc, bắt đầu từ giờ tới hết ngày mai còn
 * người cao tuổi chưa có Nhân viên chăm sóc phụ trách vào "Việc của tôi" của Trưởng tầng được giao của tầng, mỗi ca một
 * việc. Cùng cách tính của {@link AssignmentReadService#unassigned} (màn Phân công ca đọc cùng nguồn). Chỉ đọc.
 */
@Component
class ShiftAssignmentWorkItems implements WorkItemSource {

    private static final DateTimeFormatter HOUR =
            DateTimeFormatter.ofPattern("HH:mm").withZone(BusinessTime.ZONE);
    private static final DateTimeFormatter DAY =
            DateTimeFormatter.ofPattern("dd/MM").withZone(BusinessTime.ZONE);

    private final ShiftStore shifts;
    private final AssignmentReadService reads;
    private final ObjectProvider<DutyApi> duties;
    private final ObjectProvider<CurrentUser> currentUser;
    private final BusinessTime time;

    ShiftAssignmentWorkItems(
            ShiftStore shifts,
            AssignmentReadService reads,
            ObjectProvider<DutyApi> duties,
            ObjectProvider<CurrentUser> currentUser,
            BusinessTime time) {
        this.shifts = shifts;
        this.reads = reads;
        this.duties = duties;
        this.currentUser = currentUser;
        this.time = time;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        DutyApi duty = duties.getIfAvailable();
        Long me = user.staffId().orElse(null);
        if (me == null || duty == null || !user.roles().contains(Role.FLOOR_MANAGER)) return List.of();
        Instant now = time.now();
        var result = new ArrayList<WorkItem>();
        for (var shift :
                shifts.floorShiftsBetween(now, time.startOfDay(time.today().plusDays(2)))) {
            if (shift.scopeId() == null
                    || !Objects.equals(
                            duty.assignedFloorManager(shift.scopeId(), now).orElse(null), me)) continue;
            List<Long> missing;
            try {
                missing = reads.unassigned(shift.id()).items().stream()
                        .filter(AssignmentReadService.Missing::missingPrimaryCaregiver)
                        .map(AssignmentReadService.Missing::residentId)
                        .toList();
            } catch (BusinessException unreadable) {
                continue;
            }
            if (missing.isEmpty()) continue;
            result.add(new WorkItem(
                    WorkFlow.SHIFT_ASSIGNMENT,
                    new WorkSubject(WorkSubjectType.SHIFT, shift.id()),
                    missing.size() == 1 ? missing.getFirst() : null,
                    "Ca " + HOUR.format(shift.startsAt()) + "–" + HOUR.format(shift.endsAt()) + " ngày "
                            + DAY.format(shift.startsAt()) + ": " + missing.size()
                            + " người cao tuổi chưa có người chăm sóc",
                    List.of(WorkStep.ASSIGN_CARE),
                    shift.startsAt().isBefore(now) ? shift.startsAt() : now));
        }
        return result;
    }
}
