package com.eldercare.backend.incident;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.incident.internal.alert.domain.AlertDetails;
import com.eldercare.backend.incident.internal.alert.domain.AssistFloorChoice;
import com.eldercare.backend.incident.internal.alert.domain.RepeatWithin24HoursCounter;
import com.eldercare.backend.incident.internal.alert.domain.SosStatusView;
import com.eldercare.backend.incident.internal.emergency.domain.TransferOutCommand;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** FR-011, FR-016, FR-022 (011): các nhánh còn lại của lớp domain module Sự cố và cảnh báo. */
class IncidentRemainingDomainBranchTest {
    private static final Instant T0 = Instant.parse("2026-11-04T08:00:00Z");

    @Test
    void isEmpty_aChoiceIsEmptyOnlyWithoutAFloorAndWithoutTheCommonArea() {
        assertThat(AssistFloorChoice.NONE.isEmpty()).isTrue();
        assertThat(new AssistFloorChoice(3L, false).isEmpty()).isFalse();
        assertThat(new AssistFloorChoice(null, true).isEmpty()).isFalse();
        assertThat(new AssistFloorChoice(3L, true).isEmpty()).isFalse();
    }

    @Test
    void reached_isTrueFromTheThresholdUpwards() {
        assertThat(RepeatWithin24HoursCounter.reached(2, 3)).isFalse();
        assertThat(RepeatWithin24HoursCounter.reached(3, 3)).isTrue();
        assertThat(RepeatWithin24HoursCounter.reached(4, 3)).isTrue();
    }

    @Test
    void count_onlyTheOccurrencesInsideTheWindowUpToNowAreCounted() {
        var occurrences = List.of(
                T0.minus(Duration.ofHours(25)),
                T0.minus(Duration.ofHours(24)),
                T0.minus(Duration.ofHours(23)),
                T0,
                T0.plusSeconds(1));

        assertThat(RepeatWithin24HoursCounter.count(occurrences, T0, Duration.ofHours(24)))
                .isEqualTo(2);
    }

    @Test
    void sosStatusView_withoutHelpersHasAnEmptyList() {
        var bare = new SosStatusView(1L, 2L, "SENT", null, null, "0900", true, 30);
        var helped = new SosStatusView(1L, 2L, "SENT", null, null, "0900", true, 30, T0, List.of("An"));

        assertThat(bare.helperNames()).isEmpty();
        assertThat(new SosStatusView(1L, 2L, "SENT", null, null, "0900", true, 30, T0, null).helperNames())
                .isEmpty();
        assertThat(helped.helperNames()).containsExactly("An");
    }

    @Test
    void alertDetails_withoutAnAssistantUsesTheEmptyAssist() {
        var bare = new AlertDetails(
                null, null, List.of(), Set.of(), AlertDetails.Press.NONE, null, List.of(), null, null, List.of());
        var given = new AlertDetails(
                null,
                null,
                List.of(),
                Set.of(),
                AlertDetails.Press.NONE,
                null,
                List.of(),
                new AlertDetails.Assist(true, false, List.of(), List.of()),
                null,
                List.of());

        assertThat(bare.assist()).isSameAs(AlertDetails.Assist.NONE);
        assertThat(given.assist().mine()).isTrue();
    }

    @Test
    void transferOutCommand_withoutAttachmentsHasAnEmptyListAndKeepsTheRestWhenTheTimeChanges() {
        var bare = new TransferOutCommand("BV A", T0, null, 5L, null, true, null, null, null);
        var moved = bare.withTransferAt(T0.plusSeconds(60));

        assertThat(bare.attachmentIds()).isEmpty();
        assertThat(moved.transferAt()).isEqualTo(T0.plusSeconds(60));
        assertThat(moved.transferUnit()).isEqualTo("BV A");
        assertThat(new TransferOutCommand("BV A", T0, null, 5L, null, true, null, List.of(1L), null).attachmentIds())
                .containsExactly(1L);
    }
}
