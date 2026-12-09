package com.eldercare.backend.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.notification.api.dto.AcknowledgementMethod;
import com.eldercare.backend.notification.api.dto.NotificationStatus;
import com.eldercare.backend.notification.api.dto.RecipientType;
import com.eldercare.backend.notification.internal.delivery.domain.AttemptContext;
import com.eldercare.backend.notification.internal.delivery.domain.ChannelSelection;
import com.eldercare.backend.notification.internal.delivery.domain.ChannelSelection.Channel;
import com.eldercare.backend.notification.internal.delivery.domain.ChannelSelection.Recipient;
import com.eldercare.backend.notification.internal.directcontact.domain.DirectContactResultContent;
import com.eldercare.backend.notification.internal.domain.DeliveryOutcome;
import com.eldercare.backend.notification.internal.domain.NotificationEventType;
import com.eldercare.backend.notification.internal.domain.NotificationStatusRules;
import com.eldercare.backend.notification.internal.domain.NotificationStatusRules.AttemptFact;
import com.eldercare.backend.notification.internal.domain.NotificationStatusRules.EventFact;
import com.eldercare.backend.notification.internal.inbox.domain.InboxItem;
import com.eldercare.backend.notification.internal.urgent.domain.CallReminderTarget;
import com.eldercare.backend.notification.internal.urgent.domain.CallReminderTarget.Candidate;
import com.eldercare.backend.notification.internal.urgent.domain.CallReminderTarget.Tier;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** FR-007, FR-012, FR-020 (013): các nhánh còn lại của lớp domain module Thông báo. */
class NotificationRemainingDomainBranchTest {
    private static final Instant T0 = Instant.parse("2026-11-04T08:00:00Z");

    // ---- NotificationStatusRules ------------------------------------------------------------------------------------

    private static EventFact event(NotificationEventType type, int minutes) {
        return new EventFact(type, Optional.empty(), Optional.empty(), T0.plusSeconds(minutes * 60L));
    }

    private static AttemptFact attempt(DeliveryOutcome outcome) {
        return new AttemptFact(Optional.ofNullable(outcome));
    }

    private static Optional<NotificationStatus> status(List<EventFact> events, List<AttemptFact> attempts) {
        return NotificationStatusRules.of(events, attempts).status();
    }

    @Test
    void status_anAcknowledgementWinsOverEveryOtherEvent() {
        var events = List.of(
                event(NotificationEventType.SEND, 1),
                event(NotificationEventType.VIEW, 2),
                event(NotificationEventType.ACKNOWLEDGE, 3),
                event(NotificationEventType.UNREACHABLE, 4));

        assertThat(status(events, List.of())).contains(NotificationStatus.ACKNOWLEDGED);
    }

    @Test
    void status_unreachableBeatsNotSentAndNotSentBeatsAHold() {
        assertThat(status(
                        List.of(event(NotificationEventType.UNREACHABLE, 1), event(NotificationEventType.NOT_SENT, 2)),
                        List.of()))
                .contains(NotificationStatus.UNREACHABLE);
        assertThat(status(
                        List.of(event(NotificationEventType.NOT_SENT, 1), event(NotificationEventType.HOLD, 2)),
                        List.of()))
                .contains(NotificationStatus.NOT_SENT);
    }

    @Test
    void status_beforeItIsSentItIsHeldOrHasNoStatusYet() {
        assertThat(status(List.of(event(NotificationEventType.HOLD, 1)), List.of()))
                .contains(NotificationStatus.HELD_FOR_QUIET_HOURS);
        assertThat(status(List.of(), List.of())).isEmpty();
    }

    @Test
    void status_aSentNotificationIsViewedSentOrFailedByItsAttempts() {
        var sent = List.of(event(NotificationEventType.SEND, 1));
        var viewed = List.of(event(NotificationEventType.SEND, 1), event(NotificationEventType.VIEW, 2));

        assertThat(status(viewed, List.of())).contains(NotificationStatus.VIEWED);
        assertThat(status(sent, List.of(attempt(DeliveryOutcome.FAILED), attempt(DeliveryOutcome.SENT))))
                .contains(NotificationStatus.SENT);
        assertThat(status(sent, List.of(attempt(DeliveryOutcome.BATCHED)))).contains(NotificationStatus.SENT);
        assertThat(status(sent, List.of(attempt(DeliveryOutcome.FAILED), attempt(DeliveryOutcome.NO_ADDRESS))))
                .contains(NotificationStatus.DELIVERY_FAILED);
    }

    @Test
    void status_aSentNotificationWithoutAnyResultYetHasNoStatus() {
        var sent = List.of(event(NotificationEventType.SEND, 1));

        assertThat(status(sent, List.of())).isEmpty();
        assertThat(status(sent, List.of(attempt(null)))).isEmpty();
        assertThat(status(sent, List.of(attempt(DeliveryOutcome.FAILED), attempt(null))))
                .isEmpty();
    }

    @Test
    void of_theStateKeepsTheTimesTheAcknowledgementMethodAndTheHiddenFlag() {
        var ack = new EventFact(
                NotificationEventType.ACKNOWLEDGE,
                Optional.of(AcknowledgementMethod.BY_CALL),
                Optional.empty(),
                T0.plusSeconds(180));
        var hold = new EventFact(
                NotificationEventType.RESCHEDULE,
                Optional.empty(),
                Optional.of(T0.plusSeconds(600)),
                T0.plusSeconds(10));

        var state = NotificationStatusRules.of(
                List.of(ack, hold, event(NotificationEventType.HIDE, 4), event(NotificationEventType.SEND, 1)),
                List.of());

        assertThat(state.hidden()).isTrue();
        assertThat(state.acknowledgementMethod()).contains(AcknowledgementMethod.BY_CALL);
        assertThat(state.scheduledSendAt()).contains(T0.plusSeconds(600));
        assertThat(state.sentAt()).contains(T0.plusSeconds(60));
        assertThat(state.viewedAt()).isEmpty();
    }

    // ---- DeliveryOutcome, AttemptContext, InboxItem --------------------------------------------------------------

    @Test
    void delivered_isTrueOnlyForSentAndBatched() {
        for (var outcome : DeliveryOutcome.values()) {
            var expected = outcome == DeliveryOutcome.SENT || outcome == DeliveryOutcome.BATCHED;
            assertThat(outcome.delivered()).as(outcome.name()).isEqualTo(expected);
        }
    }

    @Test
    void urgent_ofAnAttemptFollowsItsLevel() {
        for (var level : NotificationLevel.values()) {
            var attempt = new AttemptContext(
                    1L, 2L, "SMS", Optional.empty(), Optional.empty(), level, Optional.empty(), Optional.empty());
            assertThat(attempt.urgent()).as(level.name()).isEqualTo(level == NotificationLevel.URGENT);
        }
    }

    private static InboxItem inbox(NotificationLevel level, Instant acknowledgedAt) {
        return new InboxItem(
                1L,
                2L,
                RecipientType.STAFF,
                3L,
                level,
                "EVT",
                "Tiêu đề",
                Set.of(),
                false,
                NotificationStatus.SENT,
                T0,
                null,
                acknowledgedAt,
                null,
                false,
                null,
                null,
                null,
                null,
                null);
    }

    @Test
    void urgentUnacknowledged_needsAnUrgentLevelAndNoAcknowledgement() {
        assertThat(inbox(NotificationLevel.URGENT, null).urgentUnacknowledged()).isTrue();
        assertThat(inbox(NotificationLevel.URGENT, T0).urgentUnacknowledged()).isFalse();
        assertThat(inbox(NotificationLevel.MEDIUM, null).urgentUnacknowledged()).isFalse();
    }

    // ---- ChannelSelection -------------------------------------------------------------------------------------------

    @Test
    void outOfApp_isTrueForSmsAndForOtherChannelsOnly() {
        assertThat(ChannelSelection.outOfApp("SMS")).isTrue();
        assertThat(ChannelSelection.outOfApp("OTHER_ZALO")).isTrue();
        assertThat(ChannelSelection.outOfApp("IN_APP")).isFalse();
        assertThat(ChannelSelection.outOfApp("FAMILY_PORTAL")).isFalse();
    }

    private static List<ChannelSelection.Planned> smsPlan(
            RecipientType type, NotificationLevel level, boolean onShift, Optional<String> address, boolean invalid) {
        var recipient = new Recipient(type, false, address, onShift);
        return ChannelSelection.plan(level, recipient, invalid, List.of(new Channel("SMS", true, Set.of())));
    }

    @Test
    void plan_aMediumSmsToAStaffMemberOffShiftIsSkipped() {
        var plan = smsPlan(RecipientType.STAFF, NotificationLevel.MEDIUM, false, Optional.of("0900"), false);

        assertThat(plan).hasSize(1);
        assertThat(plan.get(0).immediate()).contains(DeliveryOutcome.SKIPPED_OFF_SHIFT);
    }

    @Test
    void plan_anOnShiftStaffMemberOrAnUrgentSmsIsNotSkipped() {
        var onShift = smsPlan(RecipientType.STAFF, NotificationLevel.MEDIUM, true, Optional.of("0900"), false);
        var urgent = smsPlan(RecipientType.STAFF, NotificationLevel.URGENT, false, Optional.of("0900"), false);
        var family = smsPlan(RecipientType.FAMILY_MEMBER, NotificationLevel.MEDIUM, false, Optional.of("0900"), false);

        assertThat(onShift.get(0).immediate()).isEmpty();
        assertThat(urgent.get(0).immediate()).isEmpty();
        assertThat(family.get(0).immediate()).isEmpty();
    }

    @Test
    void plan_anSmsWithInvalidContentOrWithoutAnAddressFailsAtOnce() {
        var invalid = smsPlan(RecipientType.FAMILY_MEMBER, NotificationLevel.URGENT, true, Optional.of("0900"), true);
        var none = smsPlan(RecipientType.FAMILY_MEMBER, NotificationLevel.URGENT, true, Optional.empty(), false);
        var blank = smsPlan(RecipientType.FAMILY_MEMBER, NotificationLevel.URGENT, true, Optional.of(" "), false);

        assertThat(invalid.get(0).immediate()).contains(DeliveryOutcome.INVALID_CONTENT);
        assertThat(none.get(0).immediate()).contains(DeliveryOutcome.NO_ADDRESS);
        assertThat(blank.get(0).immediate()).contains(DeliveryOutcome.NO_ADDRESS);
    }

    // ---- CallReminderTarget ----------------------------------------------------------------------------------------

    private static Optional<Candidate> candidate(long id, boolean eligible) {
        return Optional.of(new Candidate(id, eligible));
    }

    @Test
    void of_theShiftLeadIsCalledFirstUnlessIneligibleOrTheCalleeThemselves() {
        var lead = CallReminderTarget.of(candidate(1L, true), candidate(2L, true), List.of(), Optional.empty());
        var skipped = CallReminderTarget.of(candidate(1L, true), candidate(2L, true), List.of(), Optional.of(1L));
        var ineligible = CallReminderTarget.of(candidate(1L, false), candidate(2L, true), List.of(), Optional.empty());

        assertThat(lead.orElseThrow().tier()).isEqualTo(Tier.SHIFT_LEAD);
        assertThat(skipped.orElseThrow().tier()).isEqualTo(Tier.FLOOR_MANAGER);
        assertThat(ineligible.orElseThrow().staffIds()).containsExactly(2L);
    }

    @Test
    void of_theManagersAreCalledWhenNobodyBelowThemIsUsable() {
        var managers = List.of(new Candidate(3L, true), new Candidate(4L, false), new Candidate(5L, true));

        var target = CallReminderTarget.of(Optional.empty(), Optional.empty(), managers, Optional.of(5L));
        var nobody = CallReminderTarget.of(
                Optional.empty(), Optional.empty(), List.of(new Candidate(4L, false)), Optional.empty());

        assertThat(target.orElseThrow().tier()).isEqualTo(Tier.MANAGERS);
        assertThat(target.orElseThrow().staffIds()).containsExactly(3L);
        assertThat(nobody).isEmpty();
    }

    @Test
    void after_theNextTierIsTheFloorManagerAfterTheLeadAndTheManagersAfterThat() {
        var next = CallReminderTarget.after(
                Tier.SHIFT_LEAD,
                candidate(1L, true),
                candidate(2L, true),
                List.of(new Candidate(3L, true)),
                Optional.empty());
        var last = CallReminderTarget.after(
                Tier.FLOOR_MANAGER,
                candidate(1L, true),
                candidate(2L, true),
                List.of(new Candidate(3L, true)),
                Optional.empty());

        assertThat(next.orElseThrow().tier()).isEqualTo(Tier.FLOOR_MANAGER);
        assertThat(last.orElseThrow().tier()).isEqualTo(Tier.MANAGERS);
    }

    // ---- DirectContactResultContent ------------------------------------------------------------------------------

    @Test
    void directContactResult_anUnreachableResultNeedsAReason() {
        assertThatThrownBy(() -> new DirectContactResultContent(T0, "UNREACHABLE", null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DirectContactResultContent(T0, "UNREACHABLE", " ", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new DirectContactResultContent(T0, "UNREACHABLE", "tắt máy", null).reason())
                .isEqualTo("tắt máy");
        assertThat(new DirectContactResultContent(T0, "REACHED", null, null).result())
                .isEqualTo("REACHED");
        assertThat(DirectContactResultContent.uniqueKey(5L)).isEqualTo("M13.DCR:5");
    }
}
