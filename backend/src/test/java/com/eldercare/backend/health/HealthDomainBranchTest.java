package com.eldercare.backend.health;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.health.api.dto.MeasurementFrequency;
import com.eldercare.backend.health.internal.schedule.domain.MeasurementTimeline;
import com.eldercare.backend.health.internal.schedule.domain.ScheduleFrequency;
import com.eldercare.backend.health.internal.threshold.domain.ThresholdBand;
import com.eldercare.backend.health.internal.threshold.domain.ThresholdRules;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 006: bổ sung nhánh và điều kiện còn thiếu của các hàm thuần sức khỏe. */
class HealthDomainBranchTest {

    private static final JsonNode RANGE = JsonMapper.builder().build().readTree("{\"pulse\":{\"min\":30,\"max\":200}}");

    private static ThresholdBand band(Integer lowDanger, Integer lowWarn, Integer highWarn, Integer highDanger) {
        return new ThresholdBand(number(lowDanger), number(lowWarn), number(highWarn), number(highDanger));
    }

    private static BigDecimal number(Integer value) {
        return value == null ? null : BigDecimal.valueOf(value);
    }

    private static List<String> violations(Map<String, ThresholdBand> components, JsonNode range) {
        return ThresholdRules.violations(components, Set.of("pulse", "other"), range);
    }

    @Test
    void BR_24_thresholdNeedsAtLeastOneKnownComponent() {
        assertThat(violations(null, RANGE)).hasSize(1);
        assertThat(violations(Map.of(), RANGE)).hasSize(1);
        assertThat(violations(Map.of("weight", band(1, 2, 3, 4)), RANGE)).containsExactly("weight: không thuộc chỉ số");
    }

    @Test
    void BR_24_boundsMustBeInRangeAndIncreasing() {
        assertThat(violations(Map.of("pulse", band(10, null, null, 250)), RANGE))
                .hasSize(2);
        assertThat(violations(Map.of("pulse", band(null, 100, 90, null)), RANGE))
                .hasSize(1);
        assertThat(violations(Map.of("pulse", band(100, 100, null, null)), RANGE))
                .hasSize(1);
        assertThat(violations(Map.of("pulse", band(40, 50, 100, 120)), RANGE)).isEmpty();
    }

    @Test
    void BR_24_missingRangeSkipsTheRangeCheck() {
        assertThat(violations(Map.of("pulse", band(1, null, null, null)), null)).isEmpty();
        assertThat(violations(Map.of("other", band(1, null, null, null)), RANGE))
                .isEmpty();
    }

    private static Instant at(int day, int hour) {
        return LocalDateTime.of(2026, 12, day, hour, 0)
                .atZone(BusinessTime.ZONE)
                .toInstant();
    }

    @Test
    void FR_006_everyNHoursUsesAnchorOrScheduleStartAndRespectsTheEnd() {
        var fromStart = new ScheduleFrequency(MeasurementFrequency.EVERY_N_HOURS, null, 4, null, null);
        var anchored = new ScheduleFrequency(MeasurementFrequency.EVERY_N_HOURS, null, 4, at(6, 1), null);

        assertThat(MeasurementTimeline.occurrences(fromStart, at(6, 8), at(6, 14), at(6, 0), at(7, 0)))
                .containsExactly(at(6, 8), at(6, 12));
        assertThat(MeasurementTimeline.occurrences(anchored, at(6, 0), null, at(6, 0), at(6, 9)))
                .containsExactly(at(6, 1), at(6, 5));
        assertThat(MeasurementTimeline.occurrences(fromStart, at(6, 8), at(7, 0), at(6, 9), at(6, 9)))
                .isEmpty();
    }

    @Test
    void FR_006_clockTimesOutsideTheWindowAreDropped() {
        var daily = new ScheduleFrequency(
                MeasurementFrequency.CLOCK_TIMES, List.of(LocalTime.of(20, 0), LocalTime.of(6, 0)), null, null, null);

        assertThat(MeasurementTimeline.occurrences(daily, at(1, 0), at(30, 0), at(6, 7), at(7, 6)))
                .containsExactly(at(6, 20));
    }

    @Test
    void FR_006_weekdayScheduleOnlyUsesSelectedDays() {
        var sunday = new ScheduleFrequency(
                MeasurementFrequency.WEEKDAYS, List.of(LocalTime.of(8, 0)), null, null, Set.of(7));

        assertThat(MeasurementTimeline.occurrences(sunday, at(1, 0), null, at(5, 0), at(8, 0)))
                .containsExactly(at(6, 8));
    }
}
