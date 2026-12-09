package com.eldercare.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.administration.account.api.dto.ScopeFilter;
import com.eldercare.backend.common.notification.FamilyRight;
import com.eldercare.backend.family.internal.feedback.domain.Feedback.AssigneeRole;
import com.eldercare.backend.family.internal.feedback.domain.Feedback.ContentGroup;
import com.eldercare.backend.family.internal.feedback.domain.Feedback.Priority;
import com.eldercare.backend.family.internal.feedback.domain.Feedback.Status;
import com.eldercare.backend.family.internal.feedback.domain.Feedback.Type;
import com.eldercare.backend.family.internal.feedback.domain.FeedbackDeadline;
import com.eldercare.backend.family.internal.right.domain.RightChangeRequest;
import com.eldercare.backend.family.internal.right.domain.RightRequestCheck;
import com.eldercare.backend.family.internal.right.domain.VisitPickupWish;
import com.eldercare.backend.incident.internal.alert.domain.AssistDetails;
import com.eldercare.backend.incident.internal.alert.domain.AssistEventType;
import com.eldercare.backend.incident.internal.alert.domain.SosPlace;
import com.eldercare.backend.incident.internal.infection.domain.ContactGroup;
import com.eldercare.backend.incident.internal.infection.domain.ContactPersonContent;
import com.eldercare.backend.incident.internal.infection.domain.ContactType;
import com.eldercare.backend.notification.api.dto.AcknowledgementMethod;
import com.eldercare.backend.notification.internal.domain.NotificationEventContent;
import com.eldercare.backend.notification.internal.domain.NotificationEventType;
import com.eldercare.backend.nutrition.api.dto.Texture;
import com.eldercare.backend.nutrition.internal.closing.domain.CountedKind;
import com.eldercare.backend.nutrition.internal.closing.domain.CountedPerson;
import com.eldercare.backend.nutrition.internal.closing.domain.PortionFlag;
import com.eldercare.backend.reporting.internal.metric.domain.MetricRecord;
import com.eldercare.backend.reporting.internal.metric.domain.ReportFilters;
import com.eldercare.backend.reporting.internal.scope.domain.ReportScope;
import com.eldercare.backend.resident.internal.consent.domain.CourtDecision;
import com.eldercare.backend.staffing.internal.shift.domain.ShiftMember;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Nhánh của các quy tắc thuần còn lại: phản hồi, quyền người thân, báo cáo, thông báo, bữa ăn, ca, sự cố, hồ sơ. */
class RemainingRulesBranchTest {
    private static final Instant T0 = Instant.parse("2026-12-01T00:00:00Z");

    // ---- hạn phản hồi (family) ----------------------------------------------------------------------------------

    @Test
    void feedbackDeadline_priorityDueDateAndAssigneeFollowTheType() {
        var durations = new FeedbackDeadline.Durations(Duration.ofHours(4), Duration.ofHours(24));

        assertThat(FeedbackDeadline.defaultPriority(Type.COMPLAINT)).isEqualTo(Priority.HIGH);
        assertThat(FeedbackDeadline.defaultPriority(Type.SUGGESTION)).isEqualTo(Priority.NORMAL);
        assertThat(FeedbackDeadline.defaultPriority(Type.QUESTION)).isEqualTo(Priority.NORMAL);
        assertThat(FeedbackDeadline.dueAt(T0, Priority.HIGH, durations)).isEqualTo(T0.plus(Duration.ofHours(4)));
        assertThat(FeedbackDeadline.dueAt(T0, Priority.NORMAL, durations)).isEqualTo(T0.plus(Duration.ofHours(24)));
        for (var group : List.of(ContentGroup.CARE, ContentGroup.EATING, ContentGroup.HEALTH_MEDICATION)) {
            assertThat(FeedbackDeadline.defaultAssignee(group)).isEqualTo(AssigneeRole.FLOOR_MANAGER);
        }
        assertThat(FeedbackDeadline.defaultAssignee(ContentGroup.COSTS_CONTRACT))
                .isEqualTo(AssigneeRole.OFFICE_STAFF);
        assertThat(FeedbackDeadline.defaultAssignee(ContentGroup.OTHER)).isEqualTo(AssigneeRole.OFFICE_STAFF);
    }

    @Test
    void feedbackDeadline_escalationOnlyForOpenOverdueFeedbackNotYetEscalatedForThisDeadline() {
        var due = T0;
        for (var open : List.of(Status.NEW, Status.IN_PROGRESS, Status.REOPENED)) {
            assertThat(FeedbackDeadline.shouldEscalate(open, due, null, due)).isTrue();
        }
        assertThat(FeedbackDeadline.shouldEscalate(Status.REPLIED, due, null, due.plusSeconds(60)))
                .isFalse();
        assertThat(FeedbackDeadline.shouldEscalate(Status.CLOSED, due, null, due.plusSeconds(60)))
                .isFalse();
        assertThat(FeedbackDeadline.shouldEscalate(Status.NEW, due, null, due.minusSeconds(1)))
                .isFalse();
        assertThat(FeedbackDeadline.shouldEscalate(Status.NEW, due, due, due.plusSeconds(60)))
                .isFalse();
        assertThat(FeedbackDeadline.shouldEscalate(Status.NEW, due, due.minusSeconds(3600), due.plusSeconds(60)))
                .isTrue();
    }

    @Test
    void feedbackDeadline_autoCloseOnlyRepliedFeedbackAfterTheConfiguredTime() {
        var replied = T0;
        var wait = Duration.ofDays(7);

        assertThat(FeedbackDeadline.shouldAutoClose(Status.REPLIED, replied, wait, replied.plus(wait)))
                .isTrue();
        assertThat(FeedbackDeadline.shouldAutoClose(
                        Status.REPLIED, replied, wait, replied.plus(wait).minusSeconds(1)))
                .isFalse();
        assertThat(FeedbackDeadline.shouldAutoClose(Status.NEW, replied, wait, replied.plus(wait)))
                .isFalse();
    }

    // ---- kiểm yêu cầu quyền (family) ----------------------------------------------------------------------------

    private static RightRequestCheck.ActiveWish wish(
            long id,
            Long relationship,
            String document,
            VisitPickupWish.Type type,
            boolean wanted,
            boolean fromResident) {
        return new RightRequestCheck.ActiveWish(id, relationship, document, type, wanted, fromResident);
    }

    @Test
    void rightRequest_turningOffPickupOrSelfReturnTakesEffectAtOnce() {
        assertThat(RightRequestCheck.appliesOnCreation(RightChangeRequest.Type.SELF_RETURN, null, false))
                .isTrue();
        assertThat(RightRequestCheck.appliesOnCreation(
                        RightChangeRequest.Type.RIGHT, FamilyRight.PICKUP_ALLOWED, false))
                .isTrue();
        assertThat(RightRequestCheck.appliesOnCreation(RightChangeRequest.Type.RIGHT, FamilyRight.PICKUP_ALLOWED, true))
                .isFalse();
        assertThat(RightRequestCheck.appliesOnCreation(RightChangeRequest.Type.RIGHT, FamilyRight.VIEW_COSTS, false))
                .isFalse();
        assertThat(RightRequestCheck.appliesOnCreation(RightChangeRequest.Type.SET_REPRESENTATIVE, null, false))
                .isFalse();
    }

    @Test
    void rightRequest_aRelativeMayOnlyRestrictTheirOwnRight() {
        assertThat(RightRequestCheck.selfRestriction(
                        RightChangeRequest.Type.RIGHT, FamilyRight.VIEW_COSTS, false, true))
                .isTrue();
        assertThat(RightRequestCheck.selfRestriction(RightChangeRequest.Type.RIGHT, FamilyRight.VIEW_COSTS, true, true))
                .isFalse();
        assertThat(RightRequestCheck.selfRestriction(
                        RightChangeRequest.Type.RIGHT, FamilyRight.VIEW_COSTS, false, false))
                .isFalse();
        assertThat(RightRequestCheck.selfRestriction(RightChangeRequest.Type.RIGHT, null, false, true))
                .isFalse();
        assertThat(RightRequestCheck.selfRestriction(
                        RightChangeRequest.Type.SELF_RETURN, FamilyRight.VIEW_COSTS, false, true))
                .isFalse();
    }

    @Test
    void rightRequest_aRequestAgainstTheResidentsWishIsFoundByRelationshipOrDocument() {
        var person = new RightRequestCheck.Person(11, "079");
        var byRelationship = wish(1, 11L, null, VisitPickupWish.Type.PICKUP, false, true);
        var byDocument = wish(2, null, "079", VisitPickupWish.Type.VISIT, false, true);
        var otherPerson = wish(3, 12L, null, VisitPickupWish.Type.PICKUP, false, true);
        var otherDocument = wish(4, null, "080", VisitPickupWish.Type.VISIT, false, true);
        var noDocument = wish(5, null, null, VisitPickupWish.Type.VISIT, false, true);
        var notFromResident = wish(6, 11L, null, VisitPickupWish.Type.PICKUP, false, false);
        var sameValue = wish(7, 11L, null, VisitPickupWish.Type.PICKUP, true, true);

        assertThat(RightRequestCheck.conflictingWish(
                        RightChangeRequest.Type.RIGHT,
                        FamilyRight.PICKUP_ALLOWED,
                        true,
                        person,
                        List.of(byRelationship),
                        false))
                .contains(byRelationship);
        assertThat(RightRequestCheck.conflictingWish(
                        RightChangeRequest.Type.RIGHT,
                        FamilyRight.REGISTER_VISITS,
                        true,
                        person,
                        List.of(byDocument),
                        false))
                .contains(byDocument);
        assertThat(RightRequestCheck.conflictingWish(
                        RightChangeRequest.Type.RIGHT,
                        FamilyRight.PICKUP_ALLOWED,
                        true,
                        person,
                        List.of(otherPerson, otherDocument, noDocument, notFromResident, sameValue),
                        false))
                .isEmpty();
        // quyền khác loại mong muốn
        assertThat(RightRequestCheck.conflictingWish(
                        RightChangeRequest.Type.RIGHT,
                        FamilyRight.VIEW_COSTS,
                        true,
                        person,
                        List.of(byRelationship),
                        false))
                .isEmpty();
        // không phải yêu cầu quyền, hoặc do người đại diện theo pháp luật lập
        assertThat(RightRequestCheck.conflictingWish(
                        RightChangeRequest.Type.SELF_RETURN,
                        FamilyRight.PICKUP_ALLOWED,
                        true,
                        person,
                        List.of(byRelationship),
                        false))
                .isEmpty();
        assertThat(RightRequestCheck.conflictingWish(
                        RightChangeRequest.Type.RIGHT,
                        FamilyRight.PICKUP_ALLOWED,
                        true,
                        person,
                        List.of(byRelationship),
                        true))
                .isEmpty();
    }

    @Test
    void rightRequest_aConflictNeedsManagerApprovalUnlessItAppliesAtOnce() {
        var conflict = Optional.of(wish(1, 11L, null, VisitPickupWish.Type.PICKUP, true, true));

        assertThat(RightRequestCheck.needsManagerApproval(
                        RightChangeRequest.Type.RIGHT, FamilyRight.PICKUP_ALLOWED, true, conflict))
                .isTrue();
        assertThat(RightRequestCheck.needsManagerApproval(
                        RightChangeRequest.Type.RIGHT, FamilyRight.PICKUP_ALLOWED, false, conflict))
                .isFalse();
        assertThat(RightRequestCheck.needsManagerApproval(
                        RightChangeRequest.Type.RIGHT, FamilyRight.PICKUP_ALLOWED, true, Optional.empty()))
                .isFalse();
    }

    @Test
    void rightRequest_rightsHeldAgainstANotWantedWishAreListed() {
        var held = List.of(
                new RightRequestCheck.HeldRights(11, "079", Set.of(FamilyRight.PICKUP_ALLOWED)),
                new RightRequestCheck.HeldRights(12, null, Set.of(FamilyRight.VIEW_COSTS)));
        var wishes = List.of(
                wish(1, 11L, null, VisitPickupWish.Type.PICKUP, false, true),
                wish(2, 12L, null, VisitPickupWish.Type.PICKUP, false, true),
                wish(3, 11L, null, VisitPickupWish.Type.VISIT, false, true),
                wish(4, 11L, null, VisitPickupWish.Type.PICKUP, true, true),
                wish(5, 11L, null, VisitPickupWish.Type.PICKUP, false, false));

        var found = RightRequestCheck.conflictingRights(held, wishes);

        assertThat(found).hasSize(1);
        assertThat(found.get(0).relationshipId()).isEqualTo(11);
        assertThat(found.get(0).right()).isEqualTo(FamilyRight.PICKUP_ALLOWED);
        assertThat(found.get(0).wishId()).isEqualTo(1);
    }

    @Test
    void rightRequest_aRepresentativeChangeIsConfirmedByAnotherRepresentative() {
        assertThat(RightRequestCheck.mayConfirm(RightChangeRequest.Type.SET_REPRESENTATIVE, 5, 5L))
                .isFalse();
        assertThat(RightRequestCheck.mayConfirm(RightChangeRequest.Type.REMOVE_REPRESENTATIVE, 5, 5L))
                .isFalse();
        assertThat(RightRequestCheck.mayConfirm(RightChangeRequest.Type.SET_REPRESENTATIVE, 5, 6L))
                .isTrue();
        assertThat(RightRequestCheck.mayConfirm(RightChangeRequest.Type.SET_REPRESENTATIVE, 5, null))
                .isTrue();
        assertThat(RightRequestCheck.mayConfirm(RightChangeRequest.Type.RIGHT, 5, 5L))
                .isTrue();
    }

    // ---- bộ lọc và phạm vi báo cáo (reporting) -----------------------------------------------------------------

    private record Rec(String sourceKey, Instant referenceTime, Long floorAreaId, Long roomId, Long residentId)
            implements MetricRecord {}

    @Test
    void reportFilters_noneMatchesEverythingAndFiltersOnlyNarrow() {
        var rec = new Rec("a", T0, 3L, null, 8L);
        var noFloor = new Rec("b", T0, null, null, 8L);

        assertThat(ReportFilters.NONE.matches(rec)).isTrue();
        assertThat(ReportFilters.NONE.toMap()).isEmpty();
        var byFloor = new ReportFilters(Set.of(3L), null, null, null, null, null, null);
        assertThat(byFloor.matches(rec)).isTrue();
        assertThat(byFloor.matches(noFloor)).isFalse();
        assertThat(byFloor.matches(new Rec("c", T0, 4L, null, 8L))).isFalse();
        var byResident = new ReportFilters(null, null, null, 8L, null, null, null);
        assertThat(byResident.floorAreaIds()).isEmpty();
        assertThat(byResident.matches(rec)).isTrue();
        assertThat(byResident.matches(new Rec("d", T0, 3L, null, 9L))).isFalse();
        assertThat(byResident.matches(new Rec("e", T0, 3L, null, null))).isFalse();
    }

    @Test
    void reportFilters_toMapKeepsOnlyTheFiltersThatAreSet() {
        var all =
                new ReportFilters(Set.of(9L, 3L), "DAY_CARE", "BASIC", 8L, 5L, 6L, ReportFilters.CostMode.PROVISIONAL);

        var map = all.toMap();

        assertThat(map.get("floorAreaId")).isEqualTo(List.of(3L, 9L));
        assertThat(map.get("residenceType")).isEqualTo("DAY_CARE");
        assertThat(map.get("careLevel")).isEqualTo("BASIC");
        assertThat(map.get("residentId")).isEqualTo(8L);
        assertThat(map.get("staffId")).isEqualTo(5L);
        assertThat(map.get("shiftId")).isEqualTo(6L);
        assertThat(map.get("costMode")).isEqualTo("PROVISIONAL");
        assertThat(new ReportFilters(null, null, null, null, 5L, null, null).toMap())
                .containsOnlyKeys("staffId");
    }

    @Test
    void reportScope_facilityWideCoversEverythingAndEmptyCoversNothing() {
        var rec = new Rec("a", T0, 3L, null, 8L);

        assertThat(ReportScope.FACILITY.covers(rec)).isTrue();
        assertThat(ReportScope.FACILITY.rough()).isEqualTo(ScopeFilter.FACILITY);
        assertThat(ReportScope.FACILITY.isEmpty()).isFalse();
        assertThat(ReportScope.EMPTY.covers(rec)).isFalse();
        assertThat(ReportScope.EMPTY.isEmpty()).isTrue();
    }

    private static ReportScope.Grant grant(
            Set<Long> floors, Set<Long> rooms, Set<Long> residents, Set<Long> common, Instant from, Instant to) {
        return new ReportScope.Grant(floors, rooms, residents, common, from, to);
    }

    @Test
    void reportScope_aGrantCoversByFloorRoomResidentOrCommonFloor() {
        var scope = ReportScope.of(List.of(
                grant(Set.of(1L), Set.of(), Set.of(), Set.of(), null, null),
                grant(Set.of(), Set.of(20L), Set.of(), Set.of(), null, null),
                grant(Set.of(), Set.of(), Set.of(30L), Set.of(), null, null),
                grant(Set.of(), Set.of(), Set.of(), Set.of(2L), null, null)));

        assertThat(scope.covers(new Rec("a", T0, 1L, null, 99L))).isTrue();
        assertThat(scope.covers(new Rec("b", T0, null, 20L, 99L))).isTrue();
        assertThat(scope.covers(new Rec("c", T0, null, null, 30L))).isTrue();
        // việc chung của tầng chung chỉ gồm bản ghi không gắn người cao tuổi
        assertThat(scope.covers(new Rec("d", T0, 2L, null, null))).isTrue();
        assertThat(scope.covers(new Rec("e", T0, 2L, null, 99L))).isFalse();
        assertThat(scope.covers(new Rec("f", T0, 7L, 70L, 99L))).isFalse();
        assertThat(scope.covers(new Rec("g", T0, null, null, null))).isFalse();
    }

    @Test
    void reportScope_aGrantWithATimeRangeCoversOnlyRecordsInsideIt() {
        var from = T0;
        var to = T0.plusSeconds(3600);
        var scope = ReportScope.of(List.of(grant(Set.of(1L), Set.of(), Set.of(), Set.of(), from, to)));

        assertThat(scope.covers(new Rec("a", from, 1L, null, null))).isTrue();
        assertThat(scope.covers(new Rec("b", to.minusSeconds(1), 1L, null, null)))
                .isTrue();
        assertThat(scope.covers(new Rec("c", from.minusSeconds(1), 1L, null, null)))
                .isFalse();
        assertThat(scope.covers(new Rec("d", to, 1L, null, null))).isFalse();
        assertThat(scope.covers(new Rec("e", null, 1L, null, null))).isFalse();
    }

    @Test
    void reportScope_roughUnionsTheGrantsAndEmptyMeansNoPart() {
        var scope = ReportScope.of(List.of(
                grant(Set.of(1L), Set.of(10L), Set.of(100L), Set.of(2L), null, null),
                grant(Set.of(3L), Set.of(), Set.of(), Set.of(), null, null)));

        var rough = scope.rough();

        assertThat(rough.facilityWide()).isFalse();
        assertThat(rough.floorAreaIds()).containsExactlyInAnyOrder(1L, 2L, 3L);
        assertThat(rough.roomIds()).containsExactly(10L);
        assertThat(rough.residentIds()).containsExactly(100L);
        assertThat(scope.isEmpty()).isFalse();
        assertThat(ReportScope.of(List.of(grant(Set.of(), Set.of(), Set.of(), Set.of(), null, null)))
                        .isEmpty())
                .isTrue();
        assertThat(ReportScope.of(List.of()).isEmpty()).isTrue();
        var scopeFilter = new ScopeFilter(false, Set.of(5L), Set.of(6L), Set.of(7L));
        var always = ReportScope.Grant.always(scopeFilter);
        assertThat(always.floorAreaIds()).containsExactly(5L);
        assertThat(always.commonFloorAreaIds()).isEmpty();
        assertThat(ReportScope.Grant.always(scopeFilter, Set.of(9L)).commonFloorAreaIds())
                .containsExactly(9L);
    }

    // ---- sự kiện thông báo (notification) ------------------------------------------------------------------------

    @Test
    void notificationEvent_acknowledgementMethodExistsExactlyForAcknowledgeEvents() {
        assertThat(new NotificationEventContent(
                                NotificationEventType.ACKNOWLEDGE, AcknowledgementMethod.IN_APP, null, null)
                        .acknowledgementMethod())
                .isEqualTo(AcknowledgementMethod.IN_APP);
        assertThatThrownBy(() -> new NotificationEventContent(NotificationEventType.ACKNOWLEDGE, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new NotificationEventContent(
                        NotificationEventType.VIEW, AcknowledgementMethod.IN_APP, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void notificationEvent_holdAndRescheduleNeedAScheduledTime() {
        assertThatThrownBy(() -> new NotificationEventContent(NotificationEventType.HOLD, null, "lý do", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new NotificationEventContent(NotificationEventType.RESCHEDULE, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new NotificationEventContent(NotificationEventType.RESCHEDULE, null, null, T0).scheduledSendAt())
                .isEqualTo(T0);
        assertThat(new NotificationEventContent(NotificationEventType.SEND, null, null, null).type())
                .isEqualTo(NotificationEventType.SEND);
    }

    @Test
    void notificationEvent_onlySendNotSentViewAndAcknowledgeHaveAUniqueKey() {
        assertThat(NotificationEventContent.uniqueKey(5, NotificationEventType.SEND))
                .isEqualTo("M13.NE:5:SEND");
        assertThat(NotificationEventContent.uniqueKey(5, NotificationEventType.NOT_SENT))
                .isEqualTo("M13.NE:5:NOT_SENT");
        assertThat(NotificationEventContent.uniqueKey(5, NotificationEventType.VIEW))
                .isEqualTo("M13.NE:5:VIEW");
        assertThat(NotificationEventContent.uniqueKey(5, NotificationEventType.ACKNOWLEDGE))
                .isEqualTo("M13.NE:5:ACKNOWLEDGE");
        assertThat(NotificationEventContent.uniqueKey(5, NotificationEventType.HOLD))
                .isNull();
        assertThat(NotificationEventContent.uniqueKey(5, NotificationEventType.HIDE))
                .isNull();
    }

    // ---- người được tính suất ăn (nutrition) --------------------------------------------------------------------

    private static CountedPerson person(
            CountedKind kind,
            List<CountedPerson.DishChoice> dishes,
            Set<PortionFlag> flags,
            boolean special,
            Texture texture) {
        return new CountedPerson(kind, 8, 3L, 4L, 1, 2, null, texture, dishes, flags, special);
    }

    @Test
    void countedPerson_keyDependsOnTheKind() {
        assertThat(person(CountedKind.RESIDENTIAL, null, null, false, Texture.REGULAR)
                        .key())
                .isEqualTo("RESIDENT:8");
        assertThat(person(CountedKind.DAY_CARE, null, null, false, Texture.REGULAR)
                        .key())
                .isEqualTo("RESIDENT:8");
        assertThat(person(CountedKind.FAMILY, null, null, false, Texture.REGULAR)
                        .key())
                .isEqualTo("FAMILY:3:8");
        assertThat(person(CountedKind.STAFF, null, null, false, Texture.REGULAR).key())
                .isEqualTo("STAFF:8");
    }

    @Test
    void countedPerson_nullCollectionsBecomeEmptyAndFlagsAreCopied() {
        var empty = person(CountedKind.RESIDENTIAL, null, null, false, Texture.REGULAR);
        var emptyFlags = person(CountedKind.RESIDENTIAL, List.of(), Set.of(), false, Texture.REGULAR);
        var flagged = person(CountedKind.RESIDENTIAL, List.of(), Set.of(PortionFlag.SAFE_DISH), false, Texture.REGULAR);

        assertThat(empty.dishes()).isEmpty();
        assertThat(empty.flags()).isEmpty();
        assertThat(emptyFlags.flags()).isEmpty();
        assertThat(flagged.flags()).containsExactly(PortionFlag.SAFE_DISH);
    }

    @Test
    void countedPerson_sameServingIgnoresTheDishesOfAnOrdinaryPortion() {
        var dishA = List.of(new CountedPerson.DishChoice(1, null));
        var dishB = List.of(new CountedPerson.DishChoice(2, null));
        var plainA = person(CountedKind.RESIDENTIAL, dishA, null, false, Texture.REGULAR);
        var plainB = person(CountedKind.RESIDENTIAL, dishB, null, false, Texture.REGULAR);
        var specialA = person(CountedKind.RESIDENTIAL, dishA, null, true, Texture.REGULAR);
        var specialB = person(CountedKind.RESIDENTIAL, dishB, null, true, Texture.REGULAR);
        var specialA2 = person(CountedKind.RESIDENTIAL, dishA, null, true, Texture.REGULAR);

        assertThat(plainA.sameServing(plainB)).isTrue();
        assertThat(specialA.sameServing(specialB)).isFalse();
        assertThat(specialA.sameServing(specialA2)).isTrue();
        assertThat(plainA.sameServing(specialA)).isFalse();
        assertThat(plainA.sameServing(person(CountedKind.RESIDENTIAL, dishA, null, false, Texture.SOFT)))
                .isFalse();
        assertThat(plainA.sameServing(
                        person(CountedKind.RESIDENTIAL, dishA, Set.of(PortionFlag.SAFE_DISH), false, Texture.REGULAR)))
                .isFalse();
        var flaggedA = person(CountedKind.RESIDENTIAL, dishA, Set.of(PortionFlag.SAFE_DISH), false, Texture.REGULAR);
        var flaggedB = person(CountedKind.RESIDENTIAL, dishB, Set.of(PortionFlag.SAFE_DISH), false, Texture.REGULAR);
        assertThat(flaggedA.sameServing(flaggedB)).isFalse();
    }

    // ---- ca làm việc (staffing) ----------------------------------------------------------------------------------

    @Test
    void shiftMember_isPresentOnlyWhenNoLeaveOrExitHasStartedAndTheMemberWasAdded() {
        var at = T0;
        var present = new ShiftMember(1, false, null, null, null, null, null);

        assertThat(present.presentAt(at)).isTrue();
        assertThat(new ShiftMember(1, false, null, null, null, 9L, null).presentAt(at))
                .isFalse();
        assertThat(new ShiftMember(1, false, at.plusSeconds(1), null, null, null, null).presentAt(at))
                .isTrue();
        assertThat(new ShiftMember(1, false, at, null, null, null, null).presentAt(at))
                .isFalse();
        assertThat(new ShiftMember(1, false, null, at.plusSeconds(1), null, null, null).presentAt(at))
                .isTrue();
        assertThat(new ShiftMember(1, false, null, at, null, null, null).presentAt(at))
                .isFalse();
        assertThat(new ShiftMember(1, false, null, null, null, null, at.plusSeconds(1)).presentAt(at))
                .isTrue();
        assertThat(new ShiftMember(1, false, null, null, null, null, at).presentAt(at))
                .isFalse();
        assertThat(new ShiftMember(1, false, null, null, at, null, null).presentAt(at))
                .isTrue();
        assertThat(new ShiftMember(1, false, null, null, at.plusSeconds(1), null, null).presentAt(at))
                .isFalse();
    }

    // ---- sự cố: người tiếp xúc, chi tiết hỗ trợ -----------------------------------------------------------------

    private static ContactPersonContent contact(
            ContactType type, Instant monitoredFrom, Instant monitoredTo, Instant excludedAt) {
        return new ContactPersonContent(
                type,
                8L,
                "Nguyễn Văn A",
                "bạn cùng phòng",
                "0900000000",
                ContactGroup.SAME_ROOM,
                "ghi nhận",
                T0.minusSeconds(7200),
                T0.minusSeconds(3600),
                null,
                monitoredFrom,
                monitoredTo,
                excludedAt,
                excludedAt == null ? null : "đã xét nghiệm âm tính",
                true);
    }

    @Test
    void contactPerson_onlyAResidentGetsAMonitoringPeriod() {
        var resident = contact(ContactType.RESIDENT, null, null, T0).monitored(T0, T0.plusSeconds(86400));
        var staff = contact(ContactType.STAFF, null, null, null).monitored(T0, T0.plusSeconds(86400));

        assertThat(resident.monitoredFrom()).isEqualTo(T0);
        assertThat(resident.monitoredTo()).isEqualTo(T0.plusSeconds(86400));
        assertThat(resident.excludedAt()).isNull();
        assertThat(resident.exclusionReason()).isNull();
        assertThat(staff.monitoredFrom()).isNull();
        assertThat(staff.monitoredTo()).isNull();
    }

    @Test
    void contactPerson_exclusionKeepsTheMonitoringPeriodAndStopsItAtTheExclusionTime() {
        var base = contact(ContactType.RESIDENT, T0, T0.plusSeconds(86400), null);
        var excluded = base.excluded(T0.plusSeconds(7200), "âm tính");

        assertThat(excluded.excludedAt()).isEqualTo(T0.plusSeconds(7200));
        assertThat(excluded.exclusionReason()).isEqualTo("âm tính");
        assertThat(excluded.monitoredFrom()).isEqualTo(T0);

        assertThat(base.monitoredAt(T0)).isTrue();
        assertThat(base.monitoredAt(T0.minusSeconds(1))).isFalse();
        assertThat(base.monitoredAt(T0.plusSeconds(86400))).isFalse();
        assertThat(excluded.monitoredAt(T0.plusSeconds(7199))).isTrue();
        assertThat(excluded.monitoredAt(T0.plusSeconds(7200))).isFalse();
        assertThat(contact(ContactType.FAMILY_MEMBER, null, null, null).monitoredAt(T0))
                .isFalse();
    }

    @Test
    void assistDetails_isEmptyOnlyWhenEveryFieldIsMissingOrBlank() {
        assertThat(new AssistDetails(null, null, null, null).isEmpty()).isTrue();
        assertThat(new AssistDetails(null, null, null, null, "  ").isEmpty()).isTrue();
        assertThat(new AssistDetails(null, null, null, null, "gần cửa sổ").isEmpty())
                .isFalse();
        assertThat(new AssistDetails(AssistEventType.FALL, null, null, null).isEmpty())
                .isFalse();
        assertThat(new AssistDetails(null, 3L, null, null).isEmpty()).isFalse();
        assertThat(new AssistDetails(null, null, SosPlace.YARD, null).isEmpty()).isFalse();
        assertThat(new AssistDetails(null, null, null, 8L).isEmpty()).isFalse();
        assertThat(new AssistDetails(null, null, null, null).placeNote()).isNull();
    }

    // ---- quyết định của Tòa án (resident) -------------------------------------------------------------------------

    @Test
    void courtDecision_isCompleteOnlyWithAllFourParts() {
        var date = LocalDate.of(2026, 1, 5);

        assertThat(new CourtDecision("12/QĐ", date, "TAND Quận 1", 9L).complete())
                .isTrue();
        assertThat(new CourtDecision(null, date, "TAND", 9L).complete()).isFalse();
        assertThat(new CourtDecision(" ", date, "TAND", 9L).complete()).isFalse();
        assertThat(new CourtDecision("12", null, "TAND", 9L).complete()).isFalse();
        assertThat(new CourtDecision("12", date, null, 9L).complete()).isFalse();
        assertThat(new CourtDecision("12", date, " ", 9L).complete()).isFalse();
        assertThat(new CourtDecision("12", date, "TAND", null).complete()).isFalse();
    }
}
