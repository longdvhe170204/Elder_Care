package com.eldercare.backend.incident;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.incident.internal.alert.domain.AlertEscalationChain;
import com.eldercare.backend.incident.internal.incident.domain.FallMonitoringSetting;
import com.eldercare.backend.incident.internal.trend.domain.ProlongedInsomniaCounter;
import com.eldercare.backend.incident.internal.trend.domain.ProlongedInsomniaCounter.SleepResult;
import com.eldercare.backend.incident.internal.trend.domain.WeightLoss;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 008: bổ sung nhánh và điều kiện còn thiếu của các hàm thuần sự cố và cảnh báo. */
class IncidentDomainBranchTest {

    private static final Instant NOW = Instant.parse("2026-12-06T05:00:00Z");

    @Test
    void BR_alert_escalationSkipsLevelsWithoutRecipientsAndStopsAtMaximum() {
        assertThat(AlertEscalationChain.next(0, level -> level == 2)).hasValue(2);
        assertThat(AlertEscalationChain.next(0, level -> false)).isEmpty();
        assertThat(AlertEscalationChain.next(AlertEscalationChain.MAX_LEVEL, level -> true))
                .isEmpty();
    }

    @Test
    void BR_insomnia_absentNightsAreSkippedAndAnotherResultEndsTheChain() {
        var night = LocalDate.of(2026, 12, 6);
        var results = List.of(
                new SleepResult(night, NOW, ProlongedInsomniaCounter.INSOMNIA),
                new SleepResult(night.minusDays(2), NOW, ProlongedInsomniaCounter.INSOMNIA),
                new SleepResult(night.minusDays(3), NOW, "GOOD"));

        assertThat(ProlongedInsomniaCounter.consecutiveNights(night, results, Set.of(night.minusDays(1))))
                .isEqualTo(2);
        assertThat(ProlongedInsomniaCounter.consecutiveNights(night.minusDays(1), List.of(), Set.of()))
                .isZero();
    }

    @Test
    void BR_weightLoss_ignoresTheSameRecordAndNonPositiveReadings() {
        var latest = new WeightLoss.Reading(1, new BigDecimal("50"));
        var previous = List.of(
                new WeightLoss.Reading(1, new BigDecimal("90")),
                new WeightLoss.Reading(2, BigDecimal.ZERO),
                new WeightLoss.Reading(3, new BigDecimal("51")));

        assertThat(WeightLoss.detect(latest, previous, new BigDecimal("5"))).isEmpty();
        assertThat(WeightLoss.detect(latest, previous, BigDecimal.ONE)).isPresent();
    }

    @Test
    void BR_fallMonitoring_anchorWithoutOccurrenceTimeIsTheRecordingTime() {
        var setting = new FallMonitoringSetting(
                new FallMonitoringSetting.Amount(2, "HOURS"), new FallMonitoringSetting.Amount(24, "HOURS"));

        assertThat(setting.anchor(null, NOW)).isEqualTo(NOW);
        assertThat(setting.anchor(NOW.minusSeconds(60), NOW)).isEqualTo(NOW.minusSeconds(60));
        assertThat(setting.anchor(NOW.minusSeconds(36_000), NOW)).isEqualTo(NOW.minusSeconds(7_200));
    }
}
