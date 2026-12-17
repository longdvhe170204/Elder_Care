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
import com.eldercare.backend.staffing.internal.assignment.domain.PrimaryAssigneeResolver.TargetRef;
import com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore;
import java.time.Instant;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * 000 FR-075b, BF-02 bước 1 (kiểm thử 2026-12-07): ca đã công bố chưa kết thúc của tầng trong tháng này và tháng sau còn
 * người cao tuổi chưa có Nhân viên chăm sóc phụ trách vào "Việc của tôi" của Trưởng tầng được giao của tầng, mỗi tháng một
 * việc đếm số người còn thiếu, mở ở ca thiếu sớm nhất (sửa 2026-12-08: mỗi ca một việc thì quá nhiều). Ca đang diễn ra
 * đọc danh sách người cao tuổi của riêng ca đó; ca sắp tới dùng danh sách người cao tuổi của tầng lúc ca sắp tới đầu tiên
 * bắt đầu (người ra viện, vắng mặt có hẹn giữa tháng vẫn được đếm; màn Phân công ca của từng ca tính đúng). Chỉ đọc.
 */
@Component
class ShiftAssignmentWorkItems implements WorkItemSource {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MM/yyyy");

    /** Việc của một tháng: ca thiếu sớm nhất và người cao tuổi còn thiếu. */
    private static final class Month {
        long firstShift;
        Instant firstStart;
        final Set<Long> residents = new LinkedHashSet<>();
    }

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

    // Không mở giao dịch bao ngoài: lỗi của một ca ném trong giao dịch của nguồn đọc sẽ làm hỏng cả danh sách (như
    // FeedbackWorkItems)
    @Override
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        DutyApi duty = duties.getIfAvailable();
        Long me = user.staffId().orElse(null);
        if (me == null || duty == null || !user.roles().contains(Role.FLOOR_MANAGER)) return List.of();
        Instant now = time.now();
        var mine = new HashMap<Long, Boolean>();
        var months = new LinkedHashMap<YearMonth, Month>();
        var expected = new HashMap<String, Map<Long, Set<TargetRef>>>();
        var managed =
                shifts
                        .floorShiftsBetween(
                                now,
                                time.startOfDay(time.today().withDayOfMonth(1).plusMonths(2)))
                        .stream()
                        .filter(shift -> shift.scopeId() != null
                                && mine.computeIfAbsent(
                                        shift.scopeId(),
                                        floor -> Objects.equals(
                                                duty.assignedFloorManager(floor, now)
                                                        .orElse(null),
                                                me)))
                        .toList();
        reads.prefetch(managed);
        for (var shift : managed) {
            List<Long> missing;
            try {
                // Không gọi unassigned(): Trưởng tầng nhận tầng giữa ca không xem được ca theo phạm vi lúc ca bắt đầu
                if (shift.startsAt().isBefore(now)) missing = reads.missingCaregivers(shift, reads.expected(shift));
                else {
                    var people = expected.get(shift.scopeType() + shift.scopeId());
                    if (people == null) {
                        people = reads.expected(shift);
                        expected.put(shift.scopeType() + shift.scopeId(), people);
                    }
                    missing = reads.missingCaregivers(shift, people);
                }
            } catch (BusinessException unreadable) {
                continue;
            }
            if (missing.isEmpty()) continue;
            var month = months.computeIfAbsent(YearMonth.from(shift.startsAt().atZone(BusinessTime.ZONE)), m -> {
                var first = new Month();
                first.firstShift = shift.id();
                first.firstStart = shift.startsAt();
                return first;
            });
            month.residents.addAll(missing);
        }
        var result = new ArrayList<WorkItem>();
        for (Map.Entry<YearMonth, Month> e : months.entrySet()) {
            var month = e.getValue();
            result.add(new WorkItem(
                    WorkFlow.SHIFT_ASSIGNMENT,
                    new WorkSubject(WorkSubjectType.SHIFT, month.firstShift),
                    month.residents.size() == 1 ? month.residents.iterator().next() : null,
                    "Tháng " + MONTH.format(e.getKey()) + ": " + month.residents.size()
                            + " người cao tuổi chưa được phân công người chăm sóc",
                    List.of(WorkStep.ASSIGN_CARE),
                    month.firstStart.isBefore(now) ? month.firstStart : now));
        }
        return result;
    }
}
