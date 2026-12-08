package com.eldercare.backend.care;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.care.api.dto.CarePlanItemView;
import com.eldercare.backend.care.api.dto.Importance;
import com.eldercare.backend.care.api.dto.ResultType;
import com.eldercare.backend.care.api.dto.TaskStatus;
import com.eldercare.backend.care.internal.careplan.domain.CarePlanItemSequence;
import com.eldercare.backend.care.internal.result.domain.CareResultTiming;
import com.eldercare.backend.care.internal.rules.domain.WaterIntakeRule;
import com.eldercare.backend.care.internal.task.domain.CareTaskTransitions;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** 005: bổ sung nhánh và điều kiện còn thiếu của các hàm thuần chăm sóc. */
class CareDomainBranchTest {

    /** 06/12/2026 là Chủ nhật; bit thứ Hai là 1, Chủ nhật là 64. */
    private static final int MONDAY = 1;

    private static final int SUNDAY = 64;

    private static Instant at(int day, int hour) {
        return LocalDateTime.of(2026, 12, day, hour, 0)
                .atZone(BusinessTime.ZONE)
                .toInstant();
    }

    private static CarePlanItemView item(
            String frequency, Integer interval, LocalTime startsAt, List<LocalTime> times, Integer weekdays) {
        return new CarePlanItemView(
                1,
                1,
                "Xoay trở",
                frequency,
                Optional.ofNullable(interval),
                Optional.empty(),
                Optional.ofNullable(startsAt),
                times,
                Optional.ofNullable(weekdays),
                30,
                30,
                Role.CAREGIVER,
                ResultType.values()[0],
                Importance.NORMAL,
                false,
                Optional.empty());
    }

    private static List<Instant> morning(CarePlanItemView item) {
        return CarePlanItemSequence.withinShift(item, at(6, 7), at(6, 15));
    }

    @Test
    void BR_18_shiftRangeMustBeGivenAndOrdered() {
        var once = item("ONCE_PER_SHIFT", null, null, List.of(), null);

        assertThatThrownBy(() -> CarePlanItemSequence.withinShift(once, null, at(6, 15)))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> CarePlanItemSequence.withinShift(once, at(6, 7), null))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> CarePlanItemSequence.withinShift(once, at(6, 15), at(6, 7)))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void BR_18_unknownFrequencyIsRejected() {
        assertThatThrownBy(() -> morning(item("MONTHLY", null, null, List.of(), null)))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void BR_18_everyNHoursNeedsIntervalFromOneToTwentyThreeAndStart() {
        var eight = LocalTime.of(8, 0);

        for (var invalid : List.of(
                item("EVERY_N_HOURS", null, eight, List.of(), null),
                item("EVERY_N_HOURS", 0, eight, List.of(), null),
                item("EVERY_N_HOURS", 24, eight, List.of(), null),
                item("EVERY_N_HOURS", 2, null, List.of(), null))) {
            assertThatThrownBy(() -> morning(invalid)).isInstanceOf(InvalidValueException.class);
        }
    }

    @Test
    void BR_18_everyNHoursKeepsOnlyTimesInsideTheShift() {
        var times = morning(item("EVERY_N_HOURS", 4, LocalTime.of(3, 0), List.of(), null));

        assertThat(times).containsExactly(at(6, 7), at(6, 11));
    }

    @Test
    void BR_18_itemWithoutClockTimeFallsOnShiftStartOnlyOnSelectedDays() {
        assertThat(morning(item("ONCE_PER_SHIFT", null, null, List.of(), null))).containsExactly(at(6, 7));
        assertThat(morning(item("TIMES_PER_DAY", null, null, List.of(), null))).containsExactly(at(6, 7));
        assertThat(morning(item("DAYS_OF_WEEK", null, null, List.of(), SUNDAY))).containsExactly(at(6, 7));
        assertThat(morning(item("DAYS_OF_WEEK", null, null, List.of(), MONDAY))).isEmpty();
        assertThat(morning(item("DAYS_OF_WEEK", null, null, List.of(), null))).isEmpty();
    }

    @Test
    void BR_18_daysOfWeekSkipsUnselectedDatesAcrossMidnight() {
        var item = item("DAYS_OF_WEEK", null, null, List.of(LocalTime.of(23, 0), LocalTime.of(5, 0)), MONDAY);

        assertThat(CarePlanItemSequence.withinShift(item, at(6, 22), at(7, 6))).containsExactly(at(7, 5));
    }

    @Test
    void BR_18_startTimeIsUsedWhenNoTimeListIsGiven() {
        assertThat(morning(item("TIMES_PER_DAY", null, LocalTime.of(9, 0), List.of(), null)))
                .containsExactly(at(6, 9));
        assertThat(morning(item("TIMES_PER_DAY", null, LocalTime.of(15, 0), List.of(), null)))
                .isEmpty();
    }

    @Test
    void BR_waterTarget_presenceMustFitInElapsedTime() {
        for (long[] invalid : new long[][] {{-1, 10, 10}, {100, 10, 0}, {100, -1, 10}, {100, 11, 10}}) {
            assertThatThrownBy(() -> WaterIntakeRule.adjustedTarget((int) invalid[0], invalid[1], invalid[2]))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        assertThat(WaterIntakeRule.adjustedTarget(1000, 30, 60)).isEqualTo(500);
    }

    @Test
    void BR_careResult_statusFollowsTheTimeWindow() {
        assertThat(CareResultTiming.completedStatus(at(6, 7), at(6, 8), at(6, 8)))
                .isEqualTo(TaskStatus.COMPLETED);
        assertThat(CareResultTiming.completedStatus(at(6, 7), at(6, 8), at(6, 9)))
                .isEqualTo(TaskStatus.COMPLETED_LATE);
        assertThatThrownBy(() -> CareResultTiming.completedStatus(at(6, 8), at(6, 7), at(6, 8)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CareResultTiming.completedStatus(at(6, 7), at(6, 8), at(6, 6)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void BR_careTask_handoverCannotCloseAnImportantTask() {
        assertThat(CareTaskTransitions.next(TaskStatus.OVERDUE, "HANDOVER_CONFIRMED", Importance.NORMAL))
                .contains(TaskStatus.NOT_PERFORMED);
        for (var importance : Importance.values()) {
            if (importance != Importance.NORMAL) {
                assertThat(CareTaskTransitions.next(TaskStatus.OVERDUE, "HANDOVER_CONFIRMED", importance))
                        .isEmpty();
            }
        }
        assertThat(CareTaskTransitions.next(TaskStatus.DUE, "UNKNOWN", Importance.NORMAL))
                .isEmpty();
    }

    @Test
    void BR_careTask_initialStatusFollowsTheTimeWindow() {
        assertThat(CareTaskTransitions.initialStatus(at(6, 7), at(6, 8), at(6, 6)))
                .isEqualTo(TaskStatus.NOT_YET_DUE);
        assertThat(CareTaskTransitions.initialStatus(at(6, 7), at(6, 8), at(6, 7)))
                .isEqualTo(TaskStatus.DUE);
        assertThat(CareTaskTransitions.initialStatus(at(6, 7), at(6, 8), at(6, 9)))
                .isEqualTo(TaskStatus.OVERDUE);
        assertThatThrownBy(() -> CareTaskTransitions.initialStatus(at(6, 8), at(6, 7), at(6, 8)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
