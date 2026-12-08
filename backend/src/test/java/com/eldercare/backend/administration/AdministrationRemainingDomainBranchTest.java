package com.eldercare.backend.administration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.administration.account.api.dto.AccessChannel;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.internal.auth.domain.Portals;
import com.eldercare.backend.administration.account.internal.auth.domain.QrCode;
import com.eldercare.backend.administration.account.internal.permission.domain.FootnoteRules;
import com.eldercare.backend.administration.account.internal.permission.domain.GrantSource;
import com.eldercare.backend.administration.account.internal.permission.domain.PermissionScope;
import com.eldercare.backend.administration.account.internal.permission.domain.RoleGrant;
import com.eldercare.backend.administration.account.internal.permission.domain.RoleGrants;
import com.eldercare.backend.administration.account.internal.scope.domain.PermissionDataErrorContent;
import com.eldercare.backend.administration.parameter.api.dto.ParameterKind;
import com.eldercare.backend.administration.parameter.internal.domain.ParameterValidator;
import com.eldercare.backend.administration.parameter.internal.domain.ParameterValidator.Definition;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.InvalidValueException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** FR-015, FR-025, FR-069, Q-462 (002, 015): các nhánh còn lại của lớp domain module Quản trị. */
class AdministrationRemainingDomainBranchTest {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Instant NOW = Instant.parse("2026-11-04T08:00:00Z");

    private static JsonNode json(String text) {
        return JSON.readTree(text);
    }

    private static Definition def(String code, ParameterKind kind, String constraints, String current) {
        return new Definition(
                code,
                kind,
                "HOUR",
                constraints == null ? null : json(constraints),
                current == null ? null : json(current));
    }

    // ---- Portals
    // -----------------------------------------------------------------------------------------------------

    @Test
    void available_residentAccountHasOnlyTheResidentPortal() {
        assertThat(Portals.available(AccountType.RESIDENT, Optional.empty(), Optional.empty(), Set.of()))
                .containsExactly(AccountType.RESIDENT);
    }

    @Test
    void available_staffAndFamilyProfilesGiveTheirPortalsOnlyWhenTheRolesStillExist() {
        var both = Portals.available(
                AccountType.STAFF, Optional.of(1L), Optional.of(2L), Set.of(Role.CAREGIVER, Role.FAMILY_MEMBER));
        var staffOnlyRole =
                Portals.available(AccountType.STAFF, Optional.of(1L), Optional.of(2L), Set.of(Role.CAREGIVER));
        var familyOnlyRole =
                Portals.available(AccountType.STAFF, Optional.of(1L), Optional.of(2L), Set.of(Role.FAMILY_MEMBER));
        var staffNoRoleNoFamily = Portals.available(AccountType.STAFF, Optional.of(1L), Optional.empty(), Set.of());
        var familyNoRoleNoStaff =
                Portals.available(AccountType.FAMILY_MEMBER, Optional.empty(), Optional.of(2L), Set.of());
        var none = Portals.available(AccountType.STAFF, Optional.empty(), Optional.empty(), Set.of());

        assertThat(both).containsExactly(AccountType.STAFF, AccountType.FAMILY_MEMBER);
        assertThat(staffOnlyRole).containsExactly(AccountType.STAFF);
        assertThat(familyOnlyRole).containsExactly(AccountType.FAMILY_MEMBER);
        assertThat(staffNoRoleNoFamily).containsExactly(AccountType.STAFF);
        assertThat(familyNoRoleNoStaff).containsExactly(AccountType.FAMILY_MEMBER);
        assertThat(none).isEmpty();
    }

    @Test
    void current_theOnlyPortalIsUsedElseTheChosenOneThatIsStillAvailable() {
        var two = List.of(AccountType.STAFF, AccountType.FAMILY_MEMBER);

        assertThat(Portals.current(List.of(AccountType.STAFF), Optional.empty()))
                .contains(AccountType.STAFF);
        assertThat(Portals.current(two, Optional.of(AccountType.FAMILY_MEMBER))).contains(AccountType.FAMILY_MEMBER);
        assertThat(Portals.current(two, Optional.of(AccountType.RESIDENT))).isEmpty();
        assertThat(Portals.current(two, Optional.empty())).isEmpty();
        assertThat(Portals.current(List.of(), Optional.empty())).isEmpty();
    }

    @Test
    void roles_areFilteredByThePortalAndEmptyWhenNoPortalIsChosen() {
        var roles = Set.of(Role.CAREGIVER, Role.FAMILY_MEMBER);

        assertThat(Portals.roles(Optional.empty(), roles)).isEmpty();
        assertThat(Portals.roles(Optional.of(AccountType.STAFF), roles)).containsExactly(Role.CAREGIVER);
        assertThat(Portals.roles(Optional.of(AccountType.FAMILY_MEMBER), roles)).containsExactly(Role.FAMILY_MEMBER);
        assertThat(Portals.roles(Optional.of(AccountType.RESIDENT), roles)).containsExactlyInAnyOrderElementsOf(roles);
        assertThat(Portals.roles(Optional.of(AccountType.STAFF), Set.of())).isEmpty();
    }

    @Test
    void channel_aWebChannelIsKeptAndAnAppChannelFollowsThePortal() {
        assertThat(Portals.channel(AccessChannel.WEB, AccountType.FAMILY_MEMBER))
                .isEqualTo(AccessChannel.WEB);
        assertThat(Portals.channel(AccessChannel.STAFF_APP, AccountType.FAMILY_MEMBER))
                .isEqualTo(AccessChannel.FAMILY_APP);
        assertThat(Portals.channel(AccessChannel.FAMILY_APP, AccountType.STAFF)).isEqualTo(AccessChannel.STAFF_APP);
    }

    @Test
    void session_linksOnlyTheProfileOfTheChosenPortal() {
        var roles = Set.of(Role.CAREGIVER, Role.FAMILY_MEMBER);
        var staff = Portals.session(
                1L,
                AccountType.STAFF,
                Optional.of(10L),
                Optional.of(20L),
                Optional.empty(),
                roles,
                Optional.of(AccountType.STAFF),
                "d",
                AccessChannel.WEB);
        var family = Portals.session(
                1L,
                AccountType.STAFF,
                Optional.of(10L),
                Optional.of(20L),
                Optional.empty(),
                roles,
                Optional.of(AccountType.FAMILY_MEMBER),
                "d",
                AccessChannel.WEB);
        var none = Portals.session(
                1L,
                AccountType.STAFF,
                Optional.of(10L),
                Optional.of(20L),
                Optional.empty(),
                roles,
                Optional.empty(),
                "d",
                AccessChannel.WEB);

        assertThat(staff.staffId()).contains(10L);
        assertThat(staff.familyMemberId()).isEmpty();
        assertThat(staff.type()).isEqualTo(AccountType.STAFF);
        assertThat(family.staffId()).isEmpty();
        assertThat(family.familyMemberId()).contains(20L);
        assertThat(family.type()).isEqualTo(AccountType.FAMILY_MEMBER);
        assertThat(none.staffId()).isEmpty();
        assertThat(none.familyMemberId()).isEmpty();
        assertThat(none.roles()).isEmpty();
    }

    // ---- QrCode
    // ---------------------------------------------------------------------------------------------------------

    @Test
    void usableAt_requiresNotUsedNotRevokedAndNotExpired() {
        var later = NOW.plusSeconds(60);

        assertThat(new QrCode(1, 1, later, false, false).usableAt(NOW)).isTrue();
        assertThat(new QrCode(1, 1, later, true, false).usableAt(NOW)).isFalse();
        assertThat(new QrCode(1, 1, later, false, true).usableAt(NOW)).isFalse();
        assertThat(new QrCode(1, 1, NOW, false, false).usableAt(NOW)).isFalse();
    }

    // ---- FootnoteRules
    // ---------------------------------------------------------------------------------------------------

    @Test
    void blockedAtRoleLayer_dutiesAlwaysBlockAndConditionsBlockUnlessRegistered() {
        assertThat(FootnoteRules.blockedAtRoleLayer(Set.of("15"), Set.of())).isTrue();
        assertThat(FootnoteRules.blockedAtRoleLayer(Set.of("1"), Set.of())).isTrue();
        assertThat(FootnoteRules.blockedAtRoleLayer(Set.of("1"), Set.of("1"))).isFalse();
        assertThat(FootnoteRules.blockedAtRoleLayer(Set.of("5"), Set.of())).isFalse();
        assertThat(FootnoteRules.blockedAtRoleLayer(Set.of(), Set.of())).isFalse();
    }

    // ---- RoleGrants
    // ---------------------------------------------------------------------------------------------------------

    @Test
    void lower_facilityBecomesAssignedAndOtherScopesStay() {
        var facility = new RoleGrant(PermissionScope.FACILITY, Set.of("1"), GrantSource.ROLE);
        var self = new RoleGrant(PermissionScope.SELF, Set.of(), GrantSource.ROLE);

        var lowered = RoleGrants.lower(Set.of(facility, self));

        assertThat(lowered)
                .containsExactlyInAnyOrder(
                        new RoleGrant(PermissionScope.ASSIGNED, Set.of("1"), GrantSource.ROLE), self);
        assertThat(RoleGrants.lower(Set.of())).isEmpty();
    }

    // ---- PermissionDataErrorContent
    // ----------------------------------------------------------------------------------------

    @Test
    void openKey_aMissingRecordIdIsLeftBlank() {
        assertThat(PermissionDataErrorContent.openKey("S", 5L, "K")).isEqualTo("M15.PDE:S|5|K");
        assertThat(PermissionDataErrorContent.openKey("S", null, "K")).isEqualTo("M15.PDE:S||K");
    }

    // ---- ParameterValidator
    // ------------------------------------------------------------------------------------------------

    private final ParameterValidator validator = new ParameterValidator();

    @Test
    void validate_aTableValueMustBeAnObjectOrArray() {
        var table = def("T", ParameterKind.TABLE, null, null);

        assertThatCode(() -> validator.validate(table, json("{\"a\":1}"), List.of()))
                .doesNotThrowAnyException();
        assertThatCode(() -> validator.validate(table, json("[1]"), List.of())).doesNotThrowAnyException();
        assertThatThrownBy(() -> validator.validate(table, json("5"), List.of()))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void validate_greaterThanIsCheckedWhenTheOtherParameterHasNoCurrentValueOrNullValue() {
        var target = def("B", ParameterKind.DURATION, "{\"greaterThan\":\"A\"}", null);
        var noValue = def("A", ParameterKind.DURATION, null, null);
        var nullValue = def("A", ParameterKind.DURATION, null, "null");

        assertThatCode(() -> validator.validate(target, json("{\"value\":5,\"unit\":\"HOUR\"}"), List.of(noValue)))
                .doesNotThrowAnyException();
        assertThatCode(() -> validator.validate(target, json("{\"value\":5,\"unit\":\"HOUR\"}"), List.of(nullValue)))
                .doesNotThrowAnyException();
    }

    @Test
    void validate_greaterThanCompareAgainstAConstraintlessParameterAndAnUnrelatedOne() {
        var target = def("B", ParameterKind.DURATION, "{\"greaterThan\":\"A\"}", null);
        var smaller = def("A", ParameterKind.DURATION, null, "{\"value\":2,\"unit\":\"HOUR\"}");
        var unrelated = def("Z", ParameterKind.DURATION, "{\"min\":1}", "{\"value\":9,\"unit\":\"HOUR\"}");
        var other = def("C", ParameterKind.DURATION, "{\"greaterThan\":\"X\"}", "{\"value\":9,\"unit\":\"HOUR\"}");

        assertThatCode(() -> validator.validate(
                        target, json("{\"value\":5,\"unit\":\"HOUR\"}"), List.of(smaller, unrelated, other)))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> validator.validate(target, json("{\"value\":2,\"unit\":\"HOUR\"}"), List.of(smaller)))
                .isInstanceOf(InvalidValueException.class)
                .hasMessageContaining("lớn hơn");
    }

    @Test
    void validate_theReferencingParameterMustStayBelowTheTarget() {
        var target = def("A", ParameterKind.DURATION, null, "{\"value\":1,\"unit\":\"HOUR\"}");
        var referencing =
                def("B", ParameterKind.DURATION, "{\"greaterThan\":\"A\"}", "{\"value\":5,\"unit\":\"HOUR\"}");

        assertThatCode(() -> validator.validate(target, json("{\"value\":4,\"unit\":\"HOUR\"}"), List.of(referencing)))
                .doesNotThrowAnyException();
        assertThatThrownBy(
                        () -> validator.validate(target, json("{\"value\":5,\"unit\":\"HOUR\"}"), List.of(referencing)))
                .hasMessageContaining("nhỏ hơn");
    }

    @Test
    void validate_greaterThanBetweenDifferentUnitsIsAnInternalError() {
        var target = def("B", ParameterKind.DURATION, "{\"greaterThan\":\"A\"}", null);
        var other = def("A", ParameterKind.DURATION, null, "{\"value\":2,\"unit\":\"DAY\"}");

        assertThatThrownBy(() -> validator.validate(target, json("{\"value\":5,\"unit\":\"HOUR\"}"), List.of(other)))
                .isInstanceOf(IllegalStateException.class);
    }
}
