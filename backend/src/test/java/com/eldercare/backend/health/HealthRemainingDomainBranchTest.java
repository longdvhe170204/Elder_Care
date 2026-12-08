package com.eldercare.backend.health;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.health.api.dto.MeasurementFrequency;
import com.eldercare.backend.health.api.dto.VitalSignConfirmationStatus;
import com.eldercare.backend.health.api.dto.VitalSignLevel;
import com.eldercare.backend.health.internal.measurement.domain.VitalSignOfflineContent;
import com.eldercare.backend.health.internal.measurement.domain.VitalSignRecord;
import com.eldercare.backend.health.internal.schedule.domain.MeasurementSchedule;
import com.eldercare.backend.health.internal.schedule.domain.MeasurementTimeline;
import com.eldercare.backend.health.internal.schedule.domain.NewMeasurementSchedule;
import com.eldercare.backend.health.internal.schedule.domain.ScheduleFrequency;
import com.eldercare.backend.health.internal.threshold.domain.ResolvedThreshold;
import com.eldercare.backend.health.internal.threshold.domain.ThresholdBand;
import com.eldercare.backend.health.internal.threshold.domain.ThresholdComparator;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** FR-012, FR-014, FR-016 (006): các nhánh còn lại của lớp domain module Sức khỏe. */
class HealthRemainingDomainBranchTest {
    private static final Instant T0 = Instant.parse("2026-11-04T05:00:00Z");

    // ---- MeasurementTimeline.validate
    // --------------------------------------------------------------------------------

    private static ScheduleFrequency frequency(
            MeasurementFrequency type, List<LocalTime> times, Integer hours, Set<Integer> weekdays) {
        return new ScheduleFrequency(type, times, hours, null, weekdays);
    }

    @Test
    void validate_aFrequencyWithoutATypeIsRejected() {
        assertThatThrownBy(() -> MeasurementTimeline.validate(null)).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> MeasurementTimeline.validate(frequency(null, null, null, null)))
                .isInstanceOf(InvalidValueException.class)
                .hasMessageContaining("tần suất");
    }

    @Test
    void validate_clockTimesNeedAtLeastOneTime() {
        assertThatThrownBy(() -> MeasurementTimeline.validate(
                        frequency(MeasurementFrequency.CLOCK_TIMES, List.of(), null, null)))
                .isInstanceOf(InvalidValueException.class);
        MeasurementTimeline.validate(
                frequency(MeasurementFrequency.CLOCK_TIMES, List.of(LocalTime.of(7, 0)), null, null));
    }

    @Test
    void validate_everyNHoursNeedsNOfAtLeastOne() {
        assertThatThrownBy(() ->
                        MeasurementTimeline.validate(frequency(MeasurementFrequency.EVERY_N_HOURS, null, null, null)))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() ->
                        MeasurementTimeline.validate(frequency(MeasurementFrequency.EVERY_N_HOURS, null, 0, null)))
                .isInstanceOf(InvalidValueException.class);
        MeasurementTimeline.validate(frequency(MeasurementFrequency.EVERY_N_HOURS, null, 1, null));
    }

    @Test
    void validate_weekdaysNeedDaysOneToSevenAndAtLeastOneTime() {
        var time = List.of(LocalTime.of(7, 0));

        assertThatThrownBy(() ->
                        MeasurementTimeline.validate(frequency(MeasurementFrequency.WEEKDAYS, time, null, Set.of())))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> MeasurementTimeline.validate(
                        frequency(MeasurementFrequency.WEEKDAYS, List.of(), null, Set.of(1))))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() ->
                        MeasurementTimeline.validate(frequency(MeasurementFrequency.WEEKDAYS, time, null, Set.of(0))))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> MeasurementTimeline.validate(
                        frequency(MeasurementFrequency.WEEKDAYS, time, null, Set.of(1, 8))))
                .isInstanceOf(InvalidValueException.class);
        MeasurementTimeline.validate(frequency(MeasurementFrequency.WEEKDAYS, time, null, Set.of(1, 7)));
    }

    // ---- MeasurementSchedule, NewMeasurementSchedule ----------------------------------------------------------------

    private static MeasurementSchedule schedule(Instant endAt, Instant stoppedAt) {
        var content = new NewMeasurementSchedule(Set.of(1L), null, T0, endAt, "MANDATORY", null);
        return new MeasurementSchedule(1L, 2L, content, "ACTIVE", null, stoppedAt, null, 1);
    }

    @Test
    void basisAt_theScheduleStartsAtItsStartTime() {
        var open = schedule(null, null);

        assertThat(open.basisAt(T0.minusSeconds(1))).isFalse();
        assertThat(open.basisAt(T0)).isTrue();
        assertThat(open.basisAt(T0.plusSeconds(1_000_000))).isTrue();
    }

    @Test
    void basisAt_theScheduleEndsAtItsEndTimeOrWhenItIsStopped() {
        var ending = schedule(T0.plusSeconds(100), null);
        var stopped = schedule(null, T0.plusSeconds(50));

        assertThat(ending.basisAt(T0.plusSeconds(99))).isTrue();
        assertThat(ending.basisAt(T0.plusSeconds(100))).isFalse();
        assertThat(stopped.basisAt(T0.plusSeconds(49))).isTrue();
        assertThat(stopped.basisAt(T0.plusSeconds(50))).isFalse();
    }

    @Test
    void newMeasurementSchedule_defaultsToMandatoryAndNoIndicators() {
        var bare = new NewMeasurementSchedule(null, null, T0, null, null, null);
        var given = new NewMeasurementSchedule(Set.of(3L), null, T0, null, "OPTIONAL", null);

        assertThat(bare.indicatorIds()).isEmpty();
        assertThat(bare.priority()).isEqualTo("MANDATORY");
        assertThat(given.indicatorIds()).containsExactly(3L);
        assertThat(given.priority()).isEqualTo("OPTIONAL");
    }

    // ---- ngưỡng -----------------------------------------------------------------------------------------------------

    @Test
    void mostSevere_ranksNormalBelowNoThresholdBelowWarningBelowDangerous() {
        assertThat(ThresholdComparator.mostSevere(List.of(VitalSignLevel.NORMAL, VitalSignLevel.NO_THRESHOLD)))
                .isEqualTo(VitalSignLevel.NO_THRESHOLD);
        assertThat(ThresholdComparator.mostSevere(List.of(VitalSignLevel.NO_THRESHOLD, VitalSignLevel.WARNING)))
                .isEqualTo(VitalSignLevel.WARNING);
        assertThat(ThresholdComparator.mostSevere(List.of(VitalSignLevel.DANGEROUS, VitalSignLevel.WARNING)))
                .isEqualTo(VitalSignLevel.DANGEROUS);
        assertThat(ThresholdComparator.mostSevere(List.of(VitalSignLevel.NORMAL)))
                .isEqualTo(VitalSignLevel.NORMAL);
        assertThatThrownBy(() -> ThresholdComparator.mostSevere(List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void hasAnyBound_isTrueWhenAnySingleBoundIsSet() {
        var one = new BigDecimal("1");

        assertThat(ThresholdBand.none().hasAnyBound()).isFalse();
        assertThat(new ThresholdBand(one, null, null, null).hasAnyBound()).isTrue();
        assertThat(new ThresholdBand(null, one, null, null).hasAnyBound()).isTrue();
        assertThat(new ThresholdBand(null, null, one, null).hasAnyBound()).isTrue();
        assertThat(new ThresholdBand(null, null, null, one).hasAnyBound()).isTrue();
    }

    @Test
    void resolvedThreshold_withoutBandsHasAnEmptyMap() {
        assertThat(new ResolvedThreshold(1L, null).bands()).isEmpty();
        assertThat(new ResolvedThreshold(1L, java.util.Map.of("A", ThresholdBand.none())).bands())
                .containsKey("A");
    }

    // ---- bản ghi chỉ số
    // --------------------------------------------------------------------------------------------------

    @Test
    void vitalSignRecord_withoutComponentsOrLabelsHasEmptyOnes() {
        var bare = new VitalSignRecord(
                1L, 2L, 3L, T0, VitalSignLevel.NORMAL, VitalSignConfirmationStatus.CONFIRMED, null, null, T0);
        var full = new VitalSignRecord(
                1L,
                2L,
                3L,
                T0,
                VitalSignLevel.NORMAL,
                VitalSignConfirmationStatus.CONFIRMED,
                java.util.Map.of(),
                Set.of(),
                T0);

        assertThat(bare.components()).isEmpty();
        assertThat(bare.labels()).isEmpty();
        assertThat(full.components()).isEmpty();
    }

    @Test
    void vitalSignOfflineContent_withoutValuesHasAnEmptyMap() {
        assertThat(new VitalSignOfflineContent(1L, 2L, null, false, null, null, null).values())
                .isEmpty();
        assertThat(new VitalSignOfflineContent(1L, 2L, java.util.Map.of("A", BigDecimal.ONE), false, null, null, null)
                        .values())
                .containsKey("A");
    }
}
