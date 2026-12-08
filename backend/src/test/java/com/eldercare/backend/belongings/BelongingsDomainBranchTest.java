package com.eldercare.backend.belongings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.admission.api.dto.PostDeathItemStatus;
import com.eldercare.backend.belongings.api.dto.BelongingStatus;
import com.eldercare.backend.belongings.api.dto.HolderType;
import com.eldercare.backend.belongings.internal.belonging.domain.BelongingSplit;
import com.eldercare.backend.belongings.internal.belonging.domain.ConditionHandling;
import com.eldercare.backend.belongings.internal.belonging.domain.GiverType;
import com.eldercare.backend.belongings.internal.belonging.domain.HandoverCommandCheck;
import com.eldercare.backend.belongings.internal.belonging.domain.HandoverCommandCheck.Current;
import com.eldercare.backend.belongings.internal.belonging.domain.HandoverCommandCheck.Request;
import com.eldercare.backend.belongings.internal.belonging.domain.HandoverType;
import com.eldercare.backend.belongings.internal.belonging.domain.ReturnBasis;
import com.eldercare.backend.belongings.internal.belonging.domain.ReturnBlockReason;
import com.eldercare.backend.belongings.internal.belonging.domain.VerificationResult;
import com.eldercare.backend.belongings.internal.ending.domain.PostDeathBelongings;
import com.eldercare.backend.belongings.internal.ending.domain.UnclaimedDisposalRules;
import com.eldercare.backend.belongings.internal.ending.domain.UnclaimedDisposalRules.Check;
import com.eldercare.backend.belongings.internal.ending.domain.UnclaimedDisposalRules.Contact;
import com.eldercare.backend.belongings.internal.ending.domain.UnclaimedDisposalRules.DisposalItem;
import com.eldercare.backend.belongings.internal.ending.domain.UnclaimedDisposalRules.Method;
import com.eldercare.backend.belongings.internal.inventorycheck.domain.InventoryPeriod;
import com.eldercare.backend.belongings.internal.returns.domain.ContactChannel;
import com.eldercare.backend.belongings.internal.returns.domain.ContactEvidence;
import com.eldercare.backend.belongings.internal.returns.domain.ReturnRecipient;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** 013: bổ sung nhánh và điều kiện còn thiếu của các hàm thuần đồ gửi. */
class BelongingsDomainBranchTest {

    private static final long NURSE = 11L;
    private static final long RESIDENT = 7L;

    // ---- HandoverCommandCheck.check

    private static Current held() {
        return new Current(BelongingStatus.HELD, HolderType.STAFF, NURSE, 3, 2);
    }

    private static Current of(BelongingStatus status, HolderType holder, Long holderId, Integer condition) {
        return new Current(status, holder, holderId, 3, condition);
    }

    private static Request.Builder byNurse(HandoverType type) {
        return Request.builder(type, 3).giver(GiverType.STAFF, NURSE).storageLocationId(5L);
    }

    @Test
    void FR_011b_outdatedVersionIsBlocked() {
        var result = HandoverCommandCheck.check(
                held(), Request.builder(HandoverType.RETURN, 2).build());

        assertThat(result.violations()).containsExactly("STATE_CHANGED");
        assertThat(result.target()).isNull();
    }

    @Test
    void FR_011_commandWithoutAllowedSourceStateIsInvalid() {
        assertThat(HandoverCommandCheck.check(
                                held(), byNurse(HandoverType.INTAKE).build())
                        .violations())
                .containsExactly("INVALID_STATE");
    }

    @Test
    void FR_027_giveForUseBlockedForFinalStateResident_allowedWithConsent() {
        var blocked = HandoverCommandCheck.check(
                held(),
                byNurse(HandoverType.GIVE_FOR_USE).residentInFinalState(true).build());
        var missingConsent = HandoverCommandCheck.check(
                held(), byNurse(HandoverType.GIVE_FOR_USE).requiresConsent(true).build());
        var consented = HandoverCommandCheck.check(
                held(),
                byNurse(HandoverType.GIVE_FOR_USE)
                        .requiresConsent(true)
                        .hasEffectiveConsent(true)
                        .build());

        assertThat(blocked.violations()).containsExactly("RESIDENT_FINAL_STATE");
        assertThat(missingConsent.violations()).containsExactly("SELF_CUSTODY_CONSENT_REQUIRED");
        assertThat(consented.violations()).isEmpty();
        assertThat(consented.target()).isEqualTo(BelongingStatus.IN_USE);
    }

    @Test
    void FR_011_reasonMustNotBeMissingOrBlank() {
        assertThat(HandoverCommandCheck.check(
                                held(), byNurse(HandoverType.TRANSFER_CUSTODY).build())
                        .violations())
                .containsExactly("REASON_REQUIRED");
        assertThat(HandoverCommandCheck.check(
                                held(),
                                byNurse(HandoverType.TRANSFER_CUSTODY)
                                        .reason("  ")
                                        .build())
                        .violations())
                .containsExactly("REASON_REQUIRED");
    }

    @Test
    void FR_011_damagedTargetNeedsStorageLocation() {
        var result = HandoverCommandCheck.check(
                held(),
                Request.builder(HandoverType.RECORD_DAMAGE, 3)
                        .giver(GiverType.STAFF, NURSE)
                        .reason("Vỡ")
                        .build());

        assertThat(result.violations()).containsExactly("STORAGE_LOCATION_REQUIRED", "PHOTO_REQUIRED");
    }

    @Test
    void FR_008_valuableItemNeedsPhotoOnReturnAndFound() {
        var returnWithout = HandoverCommandCheck.check(
                held(), byNurse(HandoverType.RETURN).valuable(true).build());
        var returnWith = HandoverCommandCheck.check(
                held(),
                byNurse(HandoverType.RETURN).valuable(true).photoCount(1).build());
        var found = HandoverCommandCheck.check(
                of(BelongingStatus.LOST, null, null, 1),
                byNurse(HandoverType.FOUND).valuable(true).build());
        var notValuable =
                HandoverCommandCheck.check(held(), byNurse(HandoverType.RETURN).build());

        assertThat(returnWithout.violations()).containsExactly("PHOTO_REQUIRED");
        assertThat(returnWith.violations()).isEmpty();
        assertThat(found.violations()).containsExactly("PHOTO_REQUIRED");
        assertThat(notValuable.violations()).isEmpty();
    }

    @Test
    void FR_014_giverMustBeTheCurrentHolder() {
        var noHolder = of(BelongingStatus.HELD, null, null, 1);
        var residentHolder = of(BelongingStatus.IN_USE, HolderType.RESIDENT, RESIDENT, 1);

        assertThat(HandoverCommandCheck.check(
                                noHolder, byNurse(HandoverType.GIVE_FOR_USE).build())
                        .violations())
                .containsExactly("GIVER_NOT_HOLDER");
        assertThat(HandoverCommandCheck.check(
                                residentHolder, byNurse(HandoverType.TAKE_BACK).build())
                        .violations())
                .containsExactly("GIVER_NOT_HOLDER");
        assertThat(HandoverCommandCheck.check(
                                held(),
                                byNurse(HandoverType.GIVE_FOR_USE)
                                        .giver(GiverType.STAFF, 99L)
                                        .build())
                        .violations())
                .containsExactly("GIVER_NOT_HOLDER");
    }

    @Test
    void FR_014_returnInUseLostAndDisposalDoNotCheckTheGiver() {
        var inUse = of(BelongingStatus.IN_USE, HolderType.RESIDENT, RESIDENT, 1);
        var other = Request.builder(HandoverType.RETURN, 3).giver(GiverType.STAFF, 99L);
        var lost = Request.builder(HandoverType.REPORT_LOST, 3).reason("Không thấy");
        var disposal = Request.builder(HandoverType.DISPOSAL, 3);

        assertThat(HandoverCommandCheck.check(inUse, other.build()).violations())
                .isEmpty();
        assertThat(HandoverCommandCheck.check(held(), lost.build()).violations())
                .isEmpty();
        assertThat(HandoverCommandCheck.check(held(), disposal.build()).violations())
                .isEmpty();
    }

    @Test
    void FR_014_absentHolderRequiresOfficeStaffAndStaffHolder() {
        var residentHolder = of(BelongingStatus.IN_USE, HolderType.RESIDENT, RESIDENT, 1);
        var notOffice =
                byNurse(HandoverType.TRANSFER_CUSTODY).holderAbsent(true, true).reason("Vắng");
        var residentHeld = byNurse(HandoverType.TAKE_BACK)
                .officeStaff(true)
                .holderAbsent(true, true)
                .reason("Vắng");

        assertThat(HandoverCommandCheck.check(held(), notOffice.build()).violations())
                .containsExactly("HOLDER_NOT_ABSENT");
        assertThat(HandoverCommandCheck.check(residentHolder, residentHeld.build())
                        .violations())
                .containsExactly("HOLDER_NOT_ABSENT");
    }

    @Test
    void FR_015_conditionRules() {
        var noPreviousCondition = of(BelongingStatus.HELD, HolderType.STAFF, NURSE, null);

        var unusable = HandoverCommandCheck.check(
                held(),
                byNurse(HandoverType.RETURN)
                        .conditionOrder(3)
                        .unusableLevel(true)
                        .build());
        var worseWithoutChoice = HandoverCommandCheck.check(
                held(), byNurse(HandoverType.RETURN).conditionOrder(3).build());
        var worseAcknowledged = HandoverCommandCheck.check(
                held(),
                byNurse(HandoverType.RETURN)
                        .conditionOrder(3)
                        .conditionHandling(ConditionHandling.ACKNOWLEDGE)
                        .build());
        var firstRecord = HandoverCommandCheck.check(
                noPreviousCondition,
                byNurse(HandoverType.RETURN).conditionOrder(3).build());

        assertThat(unusable.violations()).containsExactly("UNUSABLE_LEVEL_ONLY_VIA_RECORD_DAMAGE");
        assertThat(worseWithoutChoice.violations()).containsExactly("CONDITION_HANDLING_REQUIRED");
        assertThat(worseAcknowledged.violations()).isEmpty();
        assertThat(firstRecord.violations()).isEmpty();
    }

    @Test
    void FR_011_unknownViolationCodeHasGenericDescription() {
        assertThat(HandoverCommandCheck.describe(List.of("OTHER"))).isEqualTo("Lệnh bàn giao không đạt điều kiện");
    }

    // ---- UnclaimedDisposalRules.violations

    private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant LONG_AGO = NOW.minus(Duration.ofDays(200));

    private static DisposalItem item(BelongingStatus status, boolean cash, boolean valuable, boolean photo) {
        return new DisposalItem(1, status, cash, valuable, photo, null);
    }

    private static Check disposal(
            Instant finalStatusAt, Method method, List<DisposalItem> items, boolean minutes, List<Contact> contacts) {
        return new Check(
                NOW,
                Duration.ofDays(90),
                finalStatusAt,
                method,
                items,
                minutes,
                List.of(1L),
                contacts,
                1,
                Duration.ofDays(1));
    }

    private static final List<Contact> CONTACTED = List.of(new Contact(1, LONG_AGO, "Không nhận"));

    @Test
    void FR_027a_requestWithoutBelongingsIsRejected() {
        var check = disposal(LONG_AGO, Method.DESTROY, List.of(), true, CONTACTED);

        assertThat(UnclaimedDisposalRules.violations(check)).containsExactly("NO_BELONGINGS");
    }

    @Test
    void FR_027a_statusCashPhotoAndMinutesAreChecked_eachCodeOnce() {
        var items = List.of(
                item(BelongingStatus.IN_USE, true, true, false), item(BelongingStatus.RETURNED, true, true, false));

        assertThat(UnclaimedDisposalRules.violations(disposal(LONG_AGO, Method.SELL, items, false, CONTACTED)))
                .containsExactly(
                        "BELONGING_NOT_DISPOSABLE",
                        "CASH_ONLY_TRANSFER_TO_AUTHORITY",
                        "PHOTO_REQUIRED",
                        "MINUTES_REQUIRED");
    }

    @Test
    void FR_027a_damagedCashWithPhotoMayBeTransferredToAuthority() {
        var items = List.of(item(BelongingStatus.DAMAGED, true, true, true));

        assertThat(UnclaimedDisposalRules.violations(
                        disposal(LONG_AGO, Method.TRANSFER_TO_AUTHORITY, items, true, CONTACTED)))
                .isEmpty();
    }

    @Test
    void FR_026a_waitingTimeCountsFromFoundAtOrFinalStatus() {
        var plain = item(BelongingStatus.HELD, false, false, false);
        var foundRecently = new DisposalItem(2, BelongingStatus.HELD, false, false, false, NOW);

        assertThat(UnclaimedDisposalRules.violations(disposal(null, Method.DESTROY, List.of(plain), true, CONTACTED)))
                .containsExactly("DISPOSAL_TOO_EARLY");
        assertThat(UnclaimedDisposalRules.violations(
                        disposal(LONG_AGO, Method.DESTROY, List.of(foundRecently), true, CONTACTED)))
                .containsExactly("DISPOSAL_TOO_EARLY");
    }

    @Test
    void FR_027a_contactsWithoutResultOrTimeDoNotCount() {
        var items = List.of(item(BelongingStatus.HELD, false, false, false));
        var useless = List.of(
                new Contact(1, LONG_AGO, null), new Contact(1, LONG_AGO, " "), new Contact(1, null, "Không nhận"));

        assertThat(UnclaimedDisposalRules.violations(disposal(LONG_AGO, Method.DESTROY, items, true, useless)))
                .containsExactly("CONTACT_EVIDENCE_INSUFFICIENT");
    }

    // ---- PostDeathBelongings.evaluate

    private static PostDeathBelongings.Entry entry(BelongingStatus atDeath, BelongingStatus now, boolean separate) {
        return new PostDeathBelongings.Entry(atDeath, now, separate);
    }

    @Test
    void FR_026_notApplicableWhenNothingWasUnreturnedAtDeath() {
        var result = PostDeathBelongings.evaluate(List.of(
                entry(null, BelongingStatus.HELD, false),
                entry(BelongingStatus.RETURNED, BelongingStatus.RETURNED, false)));

        assertThat(result.status()).isEqualTo(PostDeathItemStatus.NOT_APPLICABLE);
    }

    @Test
    void FR_026_completedWhenAllSettledOrTrackedSeparately() {
        var result = PostDeathBelongings.evaluate(List.of(
                entry(BelongingStatus.HELD, BelongingStatus.RETURNED, false),
                entry(BelongingStatus.IN_USE, BelongingStatus.LOST, false),
                entry(BelongingStatus.DAMAGED, BelongingStatus.DISPOSED, false),
                entry(BelongingStatus.HELD, BelongingStatus.HELD, true)));

        assertThat(result.status()).isEqualTo(PostDeathItemStatus.COMPLETED);
    }

    @Test
    void FR_026_notCompletedCountsOpenItems() {
        var result = PostDeathBelongings.evaluate(List.of(
                entry(BelongingStatus.HELD, BelongingStatus.HELD, false),
                entry(BelongingStatus.HELD, BelongingStatus.RETURNED, false)));

        assertThat(result.status()).isEqualTo(PostDeathItemStatus.NOT_COMPLETED);
        assertThat(result.basis()).contains("Còn 1 ");
    }

    // ---- ReturnRecipient.check

    private static final List<ReturnRecipient.Item> PLAIN = List.of(new ReturnRecipient.Item(1, false, false));

    private static ReturnRecipient.Declared person(GiverType type, String name, String docType, String number) {
        return new ReturnRecipient.Declared(type, 5L, name, docType, number);
    }

    private static ReturnRecipient.FamilyFacts representative(
            String profileName, ReturnRecipient.RegisteredDocument document) {
        return new ReturnRecipient.FamilyFacts(true, false, profileName, Optional.ofNullable(document));
    }

    private static ReturnRecipient.Result check(
            ReturnRecipient.Declared recipient,
            ReturnRecipient.FamilyFacts family,
            ReturnRecipient.Confirmation confirmation,
            boolean officeStaff) {
        return ReturnRecipient.check(recipient, PLAIN, family, Optional.ofNullable(confirmation), officeStaff);
    }

    @Test
    void FR_016_halfDeclaredDocumentIsRejected() {
        var facts = representative("Trần An", null);

        assertThat(check(person(GiverType.FAMILY_MEMBER, "Trần An", "CCCD", null), facts, null, true)
                        .blockReason())
                .isEqualTo(ReturnBlockReason.ID_DOCUMENT_MISMATCH);
        assertThat(check(person(GiverType.FAMILY_MEMBER, "Trần An", " ", "123"), facts, null, true)
                        .blockReason())
                .isEqualTo(ReturnBlockReason.ID_DOCUMENT_MISMATCH);
    }

    @Test
    void FR_016_registeredDocumentMustMatchBothTypeAndNumber() {
        var facts = representative("Trần An", new ReturnRecipient.RegisteredDocument("CCCD", "123"));

        assertThat(check(person(GiverType.FAMILY_MEMBER, "Trần An", "cccd", " 123 "), facts, null, true)
                        .verification())
                .isEqualTo(VerificationResult.MATCHED);
        assertThat(check(person(GiverType.FAMILY_MEMBER, "Trần An", "CCCD", "999"), facts, null, true)
                        .blockReason())
                .isEqualTo(ReturnBlockReason.ID_DOCUMENT_MISMATCH);
        assertThat(check(person(GiverType.FAMILY_MEMBER, "Trần An", "Hộ chiếu", "123"), facts, null, true)
                        .blockReason())
                .isEqualTo(ReturnBlockReason.ID_DOCUMENT_MISMATCH);
    }

    @Test
    void FR_016_withoutDocumentOnFileTheNameIsCrossChecked() {
        var recipient = person(GiverType.FAMILY_MEMBER, "Trần  An", null, null);
        var picker = new ReturnRecipient.FamilyFacts(false, true, "trần an", Optional.empty());

        var matched = check(recipient, picker, null, true);

        assertThat(matched.missingRegisteredDocument()).isTrue();
        assertThat(check(recipient, representative(null, null), null, true).blockReason())
                .isEqualTo(ReturnBlockReason.ID_DOCUMENT_MISMATCH);
        assertThat(check(recipient, representative("Lê Bình", null), null, true).blockReason())
                .isEqualTo(ReturnBlockReason.ID_DOCUMENT_MISMATCH);
    }

    @Test
    void FR_016a_confirmationIsUsableOnlyByOfficeStaff() {
        var recipient = person(GiverType.RESIDENT, "Bà Lan", null, null);
        var needsConsent = List.of(new ReturnRecipient.Item(1, false, true));
        var confirmation = new ReturnRecipient.Confirmation(true, true, null, null, List.of(1L));

        var byNurse = ReturnRecipient.check(
                recipient, needsConsent, ReturnRecipient.FamilyFacts.none(), Optional.of(confirmation), false);
        var byOffice = ReturnRecipient.check(
                recipient, needsConsent, ReturnRecipient.FamilyFacts.none(), Optional.of(confirmation), true);

        assertThat(byNurse.blockReason()).isEqualTo(ReturnBlockReason.NOT_ENTITLED_TO_RECEIVE);
        assertThat(byOffice.basis()).isEqualTo(ReturnBasis.RECIPIENT_CONFIRMATION);
    }

    @Test
    void FR_017_confirmationMustBeEffectiveMatchThePersonAndCoverEveryItem() {
        var other = person(GiverType.FAMILY_MEMBER, "Lê Bình", "CCCD", "456");
        var none = ReturnRecipient.FamilyFacts.none();
        var expired = new ReturnRecipient.Confirmation(false, false, "Lê Bình", "456", List.of(1L));
        var forResident = new ReturnRecipient.Confirmation(true, true, null, null, List.of(1L));
        var wrongName = new ReturnRecipient.Confirmation(true, false, "Người Khác", "456", List.of(1L));
        var wrongItem = new ReturnRecipient.Confirmation(true, false, "Lê Bình", "456", List.of(2L));
        var typeAndNumber = new ReturnRecipient.Confirmation(true, false, "Lê Bình", "CCCD 456", List.of(1L));

        for (var confirmation : Arrays.asList(expired, forResident, wrongName, wrongItem)) {
            assertThat(check(other, none, confirmation, true).blockReason())
                    .isEqualTo(ReturnBlockReason.INVALID_RECIPIENT_CONFIRMATION);
        }
        assertThat(check(other, none, typeAndNumber, true).basis()).isEqualTo(ReturnBasis.RECIPIENT_CONFIRMATION);
        assertThat(check(person(GiverType.FAMILY_MEMBER, "Lê Bình", null, "999"), none, typeAndNumber, true)
                        .blockReason())
                .isEqualTo(ReturnBlockReason.INVALID_RECIPIENT_CONFIRMATION);
    }

    // ---- BelongingSplit.plan

    @Test
    void FR_012_countedAndHandedQuantitiesMustStayInRange() {
        var three = new BigDecimal("3");

        assertThatThrownBy(() -> BelongingSplit.plan(three, BigDecimal.ZERO, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BelongingSplit.plan(three, new BigDecimal("4"), null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BelongingSplit.plan(three, three, new BigDecimal("-1")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BelongingSplit.plan(three, BigDecimal.ONE, three))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ---- InventoryPeriod.of

    @Test
    void FR_028a_cycleAndDeadlineMustBePositiveAndUnitKnown() {
        var today = LocalDate.of(2026, 12, 6);

        assertThatThrownBy(() -> InventoryPeriod.of(today, 0, "MONTHS", 5))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> InventoryPeriod.of(today, 1, "MONTHS", 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> InventoryPeriod.of(today, 1, "YEARS", 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("YEARS");
    }

    // ---- ContactEvidence.sufficient

    @Test
    void FR_017a_attemptsNeedAResultAndOnlyCountForThatRepresentative() {
        var attempts = List.of(
                new ContactEvidence.Attempt(1, ContactChannel.PHONE_CALL, null),
                new ContactEvidence.Attempt(1, ContactChannel.TEXT_MESSAGE, " "),
                new ContactEvidence.Attempt(2, ContactChannel.PHONE_CALL, "Không nghe máy"));

        assertThat(ContactEvidence.sufficient(List.of(1L), attempts, 1, 1)).isFalse();
        assertThat(ContactEvidence.sufficient(List.of(2L), attempts, 1, 1)).isTrue();
        assertThat(ContactEvidence.sufficient(List.of(2L), attempts, 1, 2)).isFalse();
    }

    @Test
    void FR_011_commandFromTheWrongStateIsInvalid() {
        assertThat(HandoverCommandCheck.check(
                                held(), byNurse(HandoverType.TAKE_BACK).build())
                        .violations())
                .containsExactly("INVALID_STATE");
    }

    @Test
    void FR_008_valuableItemNeedsNoPhotoWhenGivenForUse() {
        assertThat(HandoverCommandCheck.check(
                                held(),
                                byNurse(HandoverType.GIVE_FOR_USE)
                                        .valuable(true)
                                        .build())
                        .violations())
                .isEmpty();
    }

    @Test
    void FR_016a_nurseCannotReturnAValuableItem() {
        var valuable = List.of(new ReturnRecipient.Item(1, true, false));

        var result = ReturnRecipient.check(
                person(GiverType.RESIDENT, "Bà Lan", null, null),
                valuable,
                ReturnRecipient.FamilyFacts.none(),
                Optional.empty(),
                false);

        assertThat(result.blockReason()).isEqualTo(ReturnBlockReason.NURSING_STAFF_VALUABLE_ITEM);
    }

    @Test
    void FR_016a_nurseMayReturnOrdinaryItemsToTheResident() {
        var resident = person(GiverType.RESIDENT, "Bà Lan", null, null);

        assertThat(check(resident, ReturnRecipient.FamilyFacts.none(), null, false)
                        .basis())
                .isEqualTo(ReturnBasis.RESIDENT_Q253_EXCEPTION);
    }
}
