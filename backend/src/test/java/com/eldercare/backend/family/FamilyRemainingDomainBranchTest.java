package com.eldercare.backend.family;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.common.notification.FamilyRight;
import com.eldercare.backend.family.internal.feedback.domain.Feedback;
import com.eldercare.backend.family.internal.feedback.domain.FeedbackItem;
import com.eldercare.backend.family.internal.pickup.domain.PickupException;
import com.eldercare.backend.family.internal.pickup.domain.PickupOutcome;
import com.eldercare.backend.family.internal.pickup.domain.PickupRecord;
import com.eldercare.backend.family.internal.pickup.domain.PickupType;
import com.eldercare.backend.family.internal.relationship.domain.FamilyRelationship;
import com.eldercare.backend.family.internal.right.domain.EffectiveRights;
import com.eldercare.backend.family.internal.right.domain.RightChangeRequest;
import com.eldercare.backend.family.internal.right.domain.RightChangeRequest.ConfirmationMethod;
import com.eldercare.backend.family.internal.right.domain.RightChangeRequest.Type;
import com.eldercare.backend.family.internal.right.domain.RightRequestCheck;
import com.eldercare.backend.family.internal.right.domain.RightRequestCheck.ActiveWish;
import com.eldercare.backend.family.internal.right.domain.RightRequestCheck.HeldRights;
import com.eldercare.backend.family.internal.right.domain.RightRequestCheck.Person;
import com.eldercare.backend.family.internal.right.domain.VisitPickupWish;
import com.eldercare.backend.family.internal.stay.domain.FamilyStay;
import com.eldercare.backend.family.internal.visit.domain.Visit;
import com.eldercare.backend.resident.api.dto.OpinionSource;
import com.eldercare.backend.resident.api.dto.OpinionSourceType;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** FR-013, FR-017, FR-020, BR-M10-07: các nhánh còn lại của lớp domain module Người thân. */
class FamilyRemainingDomainBranchTest {
    private static final Instant T0 = Instant.parse("2026-11-04T08:00:00Z");

    // ---- RightChangeRequest ----------------------------------------------------------------------------------------

    @Test
    void ofRegistrationForm_withoutAConflictIsConfirmedByTheSignedForm() {
        var request = RightChangeRequest.ofRegistrationForm(5L, FamilyRight.VIEW_COSTS, 9L, 3L, null);

        assertThat(request.confirmationMethod()).isEqualTo(ConfirmationMethod.SIGNED_FORM);
        assertThat(request.confirmedByFamilyMemberId()).isEqualTo(9L);
        assertThat(request.conflictingWishId()).isNull();
    }

    @Test
    void ofRegistrationForm_withAConflictWaitsForTheManagerAndNobodyHasConfirmedYet() {
        var request = RightChangeRequest.ofRegistrationForm(5L, FamilyRight.VIEW_COSTS, 9L, 3L, 77L);

        assertThat(request.confirmationMethod()).isNull();
        assertThat(request.confirmedByFamilyMemberId()).isNull();
        assertThat(request.conflictingWishId()).isEqualTo(77L);
    }

    @Test
    void pendingKey_usesTheRightNameWhenThereIsARightAndTheTypeOtherwise() {
        var withRight = RightChangeRequest.ofRegistrationForm(5L, FamilyRight.VIEW_COSTS, 9L, 3L, null);
        var withoutRight = new RightChangeRequest(
                Type.SELF_RETURN,
                null,
                null,
                false,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                false,
                null,
                null,
                null,
                null,
                null);

        assertThat(withRight.pendingKey(100L)).isEqualTo("M10.RCR:100:5:VIEW_COSTS");
        assertThat(withoutRight.pendingKey(100L)).isEqualTo("M10.RCR:100:0:SELF_RETURN");
    }

    @Test
    void confirmed_keepsTheEarlierEvidenceUnlessANewOneIsGiven() {
        var base = new RightChangeRequest(
                Type.RIGHT,
                5L,
                FamilyRight.VIEW_COSTS,
                true,
                null,
                null,
                null,
                null,
                null,
                null,
                11L,
                null,
                false,
                null,
                null,
                null,
                null,
                null);

        var kept = base.confirmed(ConfirmationMethod.PORTAL, 9L, null, 1L, T0);
        var replaced = base.confirmed(ConfirmationMethod.PORTAL, 9L, 22L, 1L, T0);

        assertThat(kept.evidenceFileId()).isEqualTo(11L);
        assertThat(replaced.evidenceFileId()).isEqualTo(22L);
    }

    // ---- RightRequestCheck ------------------------------------------------------------------------------------------

    private static ActiveWish wish(long id, Long relationshipId, String idNumber, boolean wanted) {
        return new ActiveWish(id, relationshipId, idNumber, VisitPickupWish.Type.PICKUP, wanted, true);
    }

    @Test
    void conflictingWish_matchesAWishWithoutARelationshipByTheIdentityNumber() {
        var wishes = List.of(wish(1L, null, "0123", false));

        var same = RightRequestCheck.conflictingWish(
                Type.RIGHT, FamilyRight.PICKUP_ALLOWED, true, new Person(8L, "0123"), wishes, false);
        var other = RightRequestCheck.conflictingWish(
                Type.RIGHT, FamilyRight.PICKUP_ALLOWED, true, new Person(8L, "9999"), wishes, false);

        assertThat(same).isPresent();
        assertThat(other).isEmpty();
    }

    @Test
    void conflictingWish_aWishWithNeitherRelationshipNorIdentityNumberMatchesNobody() {
        var wishes = List.of(wish(1L, null, null, false));

        var result = RightRequestCheck.conflictingWish(
                Type.RIGHT, FamilyRight.PICKUP_ALLOWED, true, new Person(8L, null), wishes, false);

        assertThat(result).isEmpty();
    }

    @Test
    void conflictingWish_aWishOfAnotherRelationshipIsNotAConflict() {
        var wishes = List.of(wish(1L, 4L, null, false));

        var result = RightRequestCheck.conflictingWish(
                Type.RIGHT, FamilyRight.PICKUP_ALLOWED, true, new Person(8L, "x"), wishes, false);

        assertThat(result).isEmpty();
    }

    @Test
    void conflictingRights_findsTheRightHeldByAPersonIdentifiedOnlyByTheIdentityNumber() {
        var held = List.of(new HeldRights(8L, "0123", Set.of(FamilyRight.PICKUP_ALLOWED)));

        var byNumber = RightRequestCheck.conflictingRights(held, List.of(wish(1L, null, "0123", false)));
        var otherNumber = RightRequestCheck.conflictingRights(held, List.of(wish(1L, null, "0000", false)));
        var noIdentity = RightRequestCheck.conflictingRights(held, List.of(wish(1L, null, null, false)));

        assertThat(byNumber).hasSize(1);
        assertThat(byNumber.get(0).relationshipId()).isEqualTo(8L);
        assertThat(otherNumber).isEmpty();
        assertThat(noIdentity).isEmpty();
    }

    // ---- EffectiveRights
    // -----------------------------------------------------------------------------------------------

    @Test
    void enabledButNotEffective_isTrueOnlyForAHealthRightWithoutConsent() {
        assertThat(EffectiveRights.enabledButNotEffective(FamilyRight.VIEW_HEALTH, true, false))
                .isTrue();
        assertThat(EffectiveRights.enabledButNotEffective(FamilyRight.VIEW_HEALTH, true, true))
                .isFalse();
        assertThat(EffectiveRights.enabledButNotEffective(FamilyRight.VIEW_HEALTH, false, false))
                .isFalse();
        assertThat(EffectiveRights.enabledButNotEffective(FamilyRight.VIEW_COSTS, true, false))
                .isFalse();
    }

    // ---- Feedback
    // -------------------------------------------------------------------------------------------------------

    private static Feedback feedback(Feedback.SenderType sender, Feedback.Status status) {
        return new Feedback(
                1L,
                2L,
                sender,
                null,
                null,
                Feedback.Type.QUESTION,
                Feedback.ContentGroup.CARE,
                null,
                Feedback.Source.PORTAL,
                T0,
                Feedback.Priority.NORMAL,
                T0,
                T0.plusSeconds(60),
                null,
                null,
                status,
                false,
                null,
                null,
                null,
                null,
                3L,
                0);
    }

    @Test
    void open_isTrueForNewInProgressAndReopenedOnly() {
        for (var status : Feedback.Status.values()) {
            var expected = status == Feedback.Status.NEW
                    || status == Feedback.Status.IN_PROGRESS
                    || status == Feedback.Status.REOPENED;
            assertThat(feedback(Feedback.SenderType.FAMILY_MEMBER, status).open())
                    .as(status.name())
                    .isEqualTo(expected);
        }
    }

    @Test
    void fromResident_tellsTheResidentFromTheFamilyMember() {
        assertThat(feedback(Feedback.SenderType.RESIDENT, Feedback.Status.NEW).fromResident())
                .isTrue();
        assertThat(feedback(Feedback.SenderType.FAMILY_MEMBER, Feedback.Status.NEW)
                        .fromResident())
                .isFalse();
    }

    @Test
    void feedbackItem_withoutFileIdsHasAnEmptyList() {
        assertThat(new FeedbackItem(FeedbackItem.Type.NOTE, "x", false, null).fileIds())
                .isEmpty();
        assertThat(new FeedbackItem(FeedbackItem.Type.NOTE, "x", false, List.of(4L)).fileIds())
                .containsExactly(4L);
    }

    // ---- Pickup
    // -------------------------------------------------------------------------------------------------------

    private static PickupRecord record(Instant expiresAt) {
        return new PickupRecord(
                1L,
                2L,
                PickupType.FAMILY_OUTING,
                null,
                PickupRecord.Basis.PICKUP_LIST,
                null,
                "A",
                null,
                null,
                T0,
                3L,
                4L,
                expiresAt);
    }

    @Test
    void usableAt_needsAnUnusedRecordAtOrAfterThePickupTime() {
        var open = record(null);

        assertThat(open.usableAt(T0, PickupRecord.Status.UNUSED)).isTrue();
        assertThat(open.usableAt(T0, PickupRecord.Status.USED)).isFalse();
        assertThat(open.usableAt(T0.minusSeconds(1), PickupRecord.Status.UNUSED))
                .isFalse();
    }

    @Test
    void usableAt_stopsWorkingAtTheExpiryInstant() {
        var expiring = record(T0.plusSeconds(60));

        assertThat(expiring.usableAt(T0.plusSeconds(59), PickupRecord.Status.UNUSED))
                .isTrue();
        assertThat(expiring.usableAt(T0.plusSeconds(60), PickupRecord.Status.UNUSED))
                .isFalse();
    }

    @Test
    void basis_aPortalExceptionIsTheRepresentativesAndAnyOtherIsTheManagers() {
        var requested = PickupException.requested("A", "1", "con", "việc nhà");

        assertThat(requested
                        .effective(1L, PickupException.Method.PORTAL, "ok", T0, T0)
                        .basis())
                .isEqualTo(PickupRecord.Basis.REPRESENTATIVE_EXCEPTION);
        assertThat(requested
                        .effective(1L, PickupException.Method.MANAGER_APPROVAL, "ok", T0, T0)
                        .basis())
                .isEqualTo(PickupRecord.Basis.MANAGER_EXCEPTION);
    }

    @Test
    void dayCare_isTrueOnlyForTheTypesThatCheckOutOfDayCare() {
        assertThat(PickupType.DAY_CARE_DEPARTURE.dayCare()).isTrue();
        assertThat(PickupType.SELF_RETURN.dayCare()).isTrue();
        assertThat(PickupType.INSTITUTE_RETURN.dayCare()).isTrue();
        assertThat(PickupType.TEMPORARY_ABSENCE.dayCare()).isFalse();
        assertThat(PickupType.RESIDENCY_END.dayCare()).isFalse();
        assertThat(PickupType.RESIDENCY_END.sourceFunction()).isEqualTo(Function.RESIDENCY_END_DEATH);
    }

    @Test
    void status_ofAPickupOutcomeFollowsItsKind() {
        assertThat(new PickupOutcome(PickupOutcome.Kind.USED, null, null, null).status())
                .isEqualTo(PickupRecord.Status.USED);
        assertThat(new PickupOutcome(PickupOutcome.Kind.NOT_USED, null, null, null).status())
                .isEqualTo(PickupRecord.Status.NOT_USED);
    }

    // ---- VisitPickupWish
    // -----------------------------------------------------------------------------------------------

    @Test
    void activeKey_usesTheRelationshipOrTheIdentityNumberOfAGuest() {
        var source = new OpinionSource(OpinionSourceType.RESIDENT, null);
        var known = new VisitPickupWish(5L, "A", null, VisitPickupWish.Type.VISIT, true, source, 1L, T0, null);
        var guest = new VisitPickupWish(null, "A", "0123", VisitPickupWish.Type.PICKUP, false, source, 1L, T0, null);

        assertThat(known.activeKey(100L)).isEqualTo("M10.WISH:100:VISIT:5");
        assertThat(guest.activeKey(100L)).isEqualTo("M10.WISH:100:PICKUP:G0123");
    }

    // ---- FamilyRelationship, FamilyStay, Visit ------------------------------------------------------------------

    @Test
    void activeAt_aRelationshipIsActiveFromItsStartUntilItsEnd() {
        var open = relationship(T0, null);
        var closed = relationship(T0, T0.plusSeconds(100));

        assertThat(open.activeAt(T0.minusSeconds(1))).isFalse();
        assertThat(open.activeAt(T0)).isTrue();
        assertThat(open.activeAt(T0.plusSeconds(1_000_000))).isTrue();
        assertThat(closed.activeAt(T0.plusSeconds(99))).isTrue();
        assertThat(closed.activeAt(T0.plusSeconds(100))).isFalse();
    }

    private static FamilyRelationship relationship(Instant start, Instant end) {
        return new FamilyRelationship(1L, 2L, 3L, null, false, false, 1, Set.of(), true, start, end);
    }

    @Test
    void stayPeriod_usesTheActualTimesOnceTheyAreKnown() {
        var planned = FamilyStay.registered(1L, "phòng", "thăm", false, T0, T0.plusSeconds(3600));
        var started = planned.started(T0.plusSeconds(600));
        var ended = started.ended(T0.plusSeconds(1800));

        assertThat(planned.from()).isEqualTo(T0);
        assertThat(planned.to()).isEqualTo(T0.plusSeconds(3600));
        assertThat(started.from()).isEqualTo(T0.plusSeconds(600));
        assertThat(ended.to()).isEqualTo(T0.plusSeconds(1800));
    }

    @Test
    void overlaps_theStayMustStartBeforeTheEndAndEndAfterTheStart() {
        var stay = FamilyStay.registered(1L, "phòng", "thăm", false, T0, T0.plusSeconds(100));

        assertThat(stay.overlaps(T0.plusSeconds(50), T0.plusSeconds(200))).isTrue();
        assertThat(stay.overlaps(T0.plusSeconds(100), T0.plusSeconds(200))).isFalse();
        assertThat(stay.overlaps(T0.minusSeconds(100), T0)).isFalse();
    }

    @Test
    void visit_withoutCompanionsHasAnEmptyList() {
        var visit = Visit.registered(
                1L,
                LocalDate.of(2026, 11, 4),
                LocalTime.of(9, 0),
                LocalTime.of(10, 0),
                1,
                Visit.Source.PORTAL,
                2L,
                null);
        var withCompanion = Visit.registered(
                1L,
                LocalDate.of(2026, 11, 4),
                LocalTime.of(9, 0),
                LocalTime.of(10, 0),
                2,
                Visit.Source.PORTAL,
                2L,
                List.of(new Visit.Companion("B", "con", null, false, false)));

        assertThat(visit.companions()).isEmpty();
        assertThat(withCompanion.companions()).hasSize(1);
    }
}
