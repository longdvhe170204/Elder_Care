package com.eldercare.backend.belongings;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.belongings.api.dto.BelongingStatus;
import com.eldercare.backend.belongings.internal.belonging.domain.BelongingAmounts;
import com.eldercare.backend.belongings.internal.belonging.domain.BelongingAmounts.Node;
import com.eldercare.backend.belongings.internal.belonging.domain.BelongingNotices;
import com.eldercare.backend.belongings.internal.belonging.domain.GiverType;
import com.eldercare.backend.belongings.internal.belonging.domain.HandoverCommand;
import com.eldercare.backend.belongings.internal.belonging.domain.HandoverRow;
import com.eldercare.backend.belongings.internal.belonging.domain.HandoverType;
import com.eldercare.backend.belongings.internal.belonging.domain.NewHandover;
import com.eldercare.backend.belongings.internal.belonging.domain.ReturnBasis;
import com.eldercare.backend.belongings.internal.belonging.domain.ReturnBlockReason;
import com.eldercare.backend.belongings.internal.belonging.domain.VerificationResult;
import com.eldercare.backend.belongings.internal.catalog.domain.ValuableCategories;
import com.eldercare.backend.belongings.internal.consent.domain.SelfCustodyConsent;
import com.eldercare.backend.belongings.internal.ending.domain.UnclaimedDisposalRules;
import com.eldercare.backend.belongings.internal.ending.domain.UnclaimedDisposalRules.Check;
import com.eldercare.backend.belongings.internal.ending.domain.UnclaimedDisposalRules.Contact;
import com.eldercare.backend.belongings.internal.ending.domain.UnclaimedDisposalRules.DisposalItem;
import com.eldercare.backend.belongings.internal.ending.domain.UnclaimedDisposalRules.Method;
import com.eldercare.backend.belongings.internal.inventorycheck.domain.InventoryCheck;
import com.eldercare.backend.belongings.internal.inventorycheck.domain.InventoryCompletion;
import com.eldercare.backend.belongings.internal.returns.domain.ReturnCommand;
import com.eldercare.backend.belongings.internal.returns.domain.ReturnRecipient;
import com.eldercare.backend.belongings.internal.returns.domain.ReturnRecipient.Declared;
import com.eldercare.backend.belongings.internal.returns.domain.ReturnRecipient.FamilyFacts;
import com.eldercare.backend.belongings.internal.returns.domain.ReturnRecipient.Item;
import com.eldercare.backend.belongings.internal.returns.domain.ReturnRecipient.RegisteredDocument;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.FamilyRight;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.RecipientGroup;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** FR-006, FR-017, FR-026 (012): các nhánh còn lại của lớp domain module Đồ gửi. */
class BelongingsRemainingDomainBranchTest {
    private static final Instant T0 = Instant.parse("2026-11-04T05:00:00Z");

    // ---- BelongingAmounts -------------------------------------------------------------------------------------------

    @Test
    void of_aChildAmountIsTakenOutOfItsParent() {
        var amounts = BelongingAmounts.of(List.of(
                new Node(1L, null, new BigDecimal("10")),
                new Node(2L, 1L, new BigDecimal("3")),
                new Node(3L, 1L, new BigDecimal("2"))));

        assertThat(amounts.get(1L)).isEqualByComparingTo("5");
        assertThat(amounts.get(2L)).isEqualByComparingTo("3");
        assertThat(amounts.get(3L)).isEqualByComparingTo("2");
    }

    @Test
    void of_aChildWhoseParentIsNotListedChangesNothingAndNoNodesGiveAnEmptyMap() {
        var amounts = BelongingAmounts.of(List.of(new Node(2L, 9L, new BigDecimal("3"))));

        assertThat(amounts).containsOnlyKeys(2L);
        assertThat(amounts.get(2L)).isEqualByComparingTo("3");
        assertThat(BelongingAmounts.of(List.of())).isEmpty();
    }

    // ---- ReturnRecipient
    // ------------------------------------------------------------------------------------------------

    private static final Item PLAIN = new Item(1L, false, false);

    private static Declared family(String type, String number, String name) {
        return new Declared(GiverType.FAMILY_MEMBER, 5L, name, type, number);
    }

    private static FamilyFacts facts(String profileName, RegisteredDocument document) {
        return new FamilyFacts(true, false, profileName, Optional.ofNullable(document));
    }

    private static ReturnRecipient.Result check(Declared recipient, FamilyFacts facts) {
        return ReturnRecipient.check(recipient, List.of(PLAIN), facts, Optional.empty(), true);
    }

    @Test
    void allowed_isTrueOnlyWhenThereIsNoBlockReason() {
        var allowed = check(family("CCCD", "123", "Lan"), facts("Lan", new RegisteredDocument("CCCD", "123")));
        var blocked = check(family("CCCD", "999", "Lan"), facts("Lan", new RegisteredDocument("CCCD", "123")));

        assertThat(allowed.allowed()).isTrue();
        assertThat(allowed.basis()).isEqualTo(ReturnBasis.ENTITLED_RECIPIENT);
        assertThat(allowed.verification()).isEqualTo(VerificationResult.MATCHED);
        assertThat(blocked.allowed()).isFalse();
        assertThat(blocked.blockReason()).isEqualTo(ReturnBlockReason.ID_DOCUMENT_MISMATCH);
    }

    @Test
    void check_withoutADocumentOnFileTheDeclaredNameIsCrossCheckedWithTheProfile() {
        var matched = check(family("CCCD", "123", " lan  "), facts("Lan", null));
        var other = check(family("CCCD", "123", "Hoa"), facts("Lan", null));
        var noName = check(family("CCCD", "123", null), facts("Lan", null));
        var blankProfile = check(family("CCCD", "123", "Lan"), facts(" ", null));
        var noProfile = check(family("CCCD", "123", "Lan"), facts(null, null));

        assertThat(matched.allowed()).isTrue();
        assertThat(matched.verification()).isEqualTo(VerificationResult.NO_DOCUMENT_ON_FILE_CROSS_CHECKED);
        assertThat(matched.missingRegisteredDocument()).isTrue();
        assertThat(other.allowed()).isFalse();
        assertThat(noName.allowed()).isFalse();
        assertThat(blankProfile.allowed()).isFalse();
        assertThat(noProfile.allowed()).isFalse();
    }

    @Test
    void check_aRegisteredDocumentWithABlankTypeOrNumberNeverMatches() {
        var blankType = check(family("CCCD", "123", "Lan"), facts("Lan", new RegisteredDocument(" ", "123")));
        var blankNumber = check(family("CCCD", "123", "Lan"), facts("Lan", new RegisteredDocument("CCCD", null)));

        assertThat(blankType.blockReason()).isEqualTo(ReturnBlockReason.ID_DOCUMENT_MISMATCH);
        assertThat(blankNumber.blockReason()).isEqualTo(ReturnBlockReason.ID_DOCUMENT_MISMATCH);
    }

    @Test
    void check_aDeclaredDocumentThatIsOnlyHalfFilledIsRejected() {
        var typeOnly = check(family("CCCD", null, "Lan"), facts("Lan", null));
        var numberOnly = check(family(" ", "123", "Lan"), facts("Lan", new RegisteredDocument("CCCD", "123")));
        var none = check(family(null, null, "Lan"), facts("Lan", new RegisteredDocument("CCCD", "123")));
        var noneAndNothingRegistered = check(family(null, null, "Lan"), facts("Lan", null));

        assertThat(typeOnly.blockReason()).isEqualTo(ReturnBlockReason.ID_DOCUMENT_MISMATCH);
        assertThat(numberOnly.blockReason()).isEqualTo(ReturnBlockReason.ID_DOCUMENT_MISMATCH);
        assertThat(none.verification()).isEqualTo(VerificationResult.MATCHED);
        assertThat(noneAndNothingRegistered.allowed()).isTrue();
    }

    // ---- UnclaimedDisposalRules ----------------------------------------------------------------------------------

    private static Check disposal(List<Long> people, List<Contact> contacts, int attempts) {
        var item = new DisposalItem(1L, BelongingStatus.HELD, false, false, true, T0.minus(Duration.ofDays(400)));
        return new Check(
                T0,
                Duration.ofDays(365),
                T0.minus(Duration.ofDays(400)),
                Method.DESTROY,
                List.of(item),
                true,
                people,
                contacts,
                attempts,
                Duration.ofDays(7));
    }

    @Test
    void violations_withoutAnyContactPersonTheEvidenceIsInsufficient() {
        assertThat(UnclaimedDisposalRules.violations(disposal(List.of(), List.of(), 1)))
                .containsExactly("CONTACT_EVIDENCE_INSUFFICIENT");
    }

    @Test
    void violations_contactsCloserThanTheGapCountAsOneAttempt() {
        var close = List.of(
                new Contact(7L, T0.minus(Duration.ofDays(30)), "KHÔNG NGHE"),
                new Contact(7L, T0.minus(Duration.ofDays(28)), "KHÔNG NGHE"));
        var apart = List.of(
                new Contact(7L, T0.minus(Duration.ofDays(30)), "KHÔNG NGHE"),
                new Contact(7L, T0.minus(Duration.ofDays(20)), "KHÔNG NGHE"));

        assertThat(UnclaimedDisposalRules.violations(disposal(List.of(7L), close, 2)))
                .containsExactly("CONTACT_EVIDENCE_INSUFFICIENT");
        assertThat(UnclaimedDisposalRules.violations(disposal(List.of(7L), apart, 2)))
                .isEmpty();
    }

    @Test
    void violations_aContactWithoutAResultOrATimeIsIgnored() {
        var contacts = List.of(new Contact(7L, T0.minus(Duration.ofDays(30)), " "), new Contact(7L, null, "ok"));

        assertThat(UnclaimedDisposalRules.violations(disposal(List.of(7L), contacts, 1)))
                .containsExactly("CONTACT_EVIDENCE_INSUFFICIENT");
    }

    // ---- BelongingNotices -------------------------------------------------------------------------------------------

    private static com.eldercare.backend.belongings.api.events.BelongingNotice notice(RecipientGroup group) {
        return BelongingNotices.notice(
                "BELONGING_LOST",
                "M12.BELONGING",
                5L,
                NotificationLevel.MEDIUM,
                9L,
                List.of(group),
                "mất đồ",
                null,
                T0);
    }

    @Test
    void notice_aFamilyRecipientMakesItAFamilyMatterAndAStaffOneDoesNot() {
        var groups = List.<RecipientGroup>of(
                new RecipientGroup.Representative(9L),
                new RecipientGroup.PrimaryContact(9L),
                new RecipientGroup.FamilyMember(3L, "x"),
                new RecipientGroup.FamilyWithRight(9L, FamilyRight.VIEW_COSTS));

        for (var group : groups) {
            assertThat(notice(group).notificationRequests().get(0).informationSubject())
                    .as(group.getClass().getSimpleName())
                    .isPresent();
        }
        assertThat(notice(new RecipientGroup.FacilityRole(Role.OFFICE_STAFF))
                        .notificationRequests()
                        .get(0)
                        .informationSubject())
                .isEmpty();
    }

    @Test
    void withStaffDetail_theDetailIsAddedOnlyToStaffRequestsAndOnlyWhenItIsNotBlank() {
        var staff = notice(new RecipientGroup.FacilityRole(Role.OFFICE_STAFF));
        var family = notice(new RecipientGroup.Representative(9L));

        assertThat(BelongingNotices.withStaffDetail(staff, null)).isSameAs(staff);
        assertThat(BelongingNotices.withStaffDetail(staff, "  ")).isSameAs(staff);
        assertThat(BelongingNotices.withStaffDetail(staff, "chi tiết")
                        .notificationRequests()
                        .get(0)
                        .content()
                        .get(0)
                        .content())
                .isEqualTo("mất đồ. chi tiết");
        assertThat(BelongingNotices.withStaffDetail(family, "chi tiết")
                        .notificationRequests()
                        .get(0)
                        .content()
                        .get(0)
                        .content())
                .isEqualTo("mất đồ");
    }

    // ---- bản ghi nhận nullable
    // ---------------------------------------------------------------------------------------

    @Test
    void inventoryCompletion_withoutListsHasEmptyOnes() {
        var completion = new InventoryCompletion(null, null, null);
        var found = new InventoryCompletion.FoundItem(1L, null);
        var line = new InventoryCompletion.LineResult(1L, "MATCHED", null, null, false, null, null);

        assertThat(completion.lines()).isEmpty();
        assertThat(completion.found()).isEmpty();
        assertThat(completion.unknownOwnerItems()).isEmpty();
        assertThat(found.photoFileIds()).isEmpty();
        assertThat(line.photoFileIds()).isEmpty();
    }

    @Test
    void inventoryCheck_withoutLinesHasEmptyListsAndACompletedLineKeepsItsFixedFacts() {
        var check = new InventoryCheck(1L, "2026-Q4", null, false, null, null, null, null, null);
        var line = new InventoryCheck.Line(5L, 6L, BigDecimal.ONE, 2L, null, null, null, null)
                .completed(InventoryCheck.MATCHED, null, "đủ", 8L);

        assertThat(check.lines()).isEmpty();
        assertThat(check.unknownOwnerItems()).isEmpty();
        assertThat(new InventoryCheck.UnknownOwnerItem("áo", null).photoFileIds())
                .isEmpty();
        assertThat(line.result()).isEqualTo(InventoryCheck.MATCHED);
        assertThat(line.amountAtCreation()).isEqualByComparingTo("1");
    }

    @Test
    void returnCommand_withoutItemsOrPhotosHasEmptyLists() {
        var command = new ReturnCommand(null, null, null, null, null, null);
        var item = new ReturnCommand.Item(1L, 1, null, null, null, null);

        assertThat(command.items()).isEmpty();
        assertThat(item.photoFileIds()).isEmpty();
    }

    @Test
    void valuableCategories_matchesATypeNameIgnoringCaseAndSpaces() {
        var categories = new ValuableCategories(List.of("Vàng", "Điện thoại"));

        assertThat(categories.contains(" vàng ")).isTrue();
        assertThat(categories.contains("Áo")).isFalse();
        assertThat(new ValuableCategories(null).categories()).isEmpty();
        assertThat(new ValuableCategories(null).contains("Vàng")).isFalse();
    }

    @Test
    void rootOf_aConsentIsItsOwnRootUnlessItWasInherited() {
        assertThat(consent(null).rootOf(7L)).isEqualTo(7L);
        assertThat(consent(3L).rootOf(7L)).isEqualTo(3L);
    }

    private static SelfCustodyConsent consent(Long root) {
        return new SelfCustodyConsent(1L, 2L, "PORTAL", null, 3L, T0, null, null, null, null, null, root);
    }

    @Test
    void amount_ofAHandoverIsTheQuantityOrElseTheCashAmount() {
        assertThat(handover(new BigDecimal("2"), new BigDecimal("500")).amount())
                .isEqualByComparingTo("2");
        assertThat(handover(null, new BigDecimal("500")).amount()).isEqualByComparingTo("500");
    }

    private static HandoverRow handover(BigDecimal quantity, BigDecimal cash) {
        return new HandoverRow(
                1L,
                2L,
                3L,
                HandoverType.INTAKE,
                BelongingStatus.HELD,
                GiverType.FAMILY_MEMBER,
                null,
                quantity,
                cash,
                null,
                null,
                null,
                4L,
                T0,
                T0);
    }

    @Test
    void handoverCommandsAndNewHandoversWithoutListsHaveEmptyOnes() {
        var command =
                new HandoverCommand(HandoverType.INTAKE, null, null, null, null, null, T0, null, false, null, null);
        var item = new HandoverCommand.Item(1L, 1, null, null, null, null, null, null);
        var created = new NewHandover(
                1L,
                2L,
                HandoverType.INTAKE,
                BelongingStatus.HELD,
                GiverType.STAFF,
                null,
                null,
                null,
                null,
                null,
                null,
                T0,
                null,
                null,
                null,
                null,
                null,
                null,
                false,
                false,
                null,
                null,
                3L,
                T0);

        assertThat(command.items()).isEmpty();
        assertThat(item.photoFileIds()).isEmpty();
        assertThat(created.photoFileIds()).isEmpty();
    }
}
