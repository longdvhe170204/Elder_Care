package com.eldercare.backend.administration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.ScopeApi;
import com.eldercare.backend.administration.account.api.dto.AccountStatus;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.internal.auth.domain.LoginRules;
import com.eldercare.backend.administration.account.internal.auth.domain.PasswordResetRules;
import com.eldercare.backend.administration.account.internal.permission.domain.GrantSource;
import com.eldercare.backend.administration.account.internal.permission.domain.PermissionScope;
import com.eldercare.backend.administration.account.internal.permission.domain.RoleGrant;
import com.eldercare.backend.administration.account.internal.permission.domain.RoleGrants;
import com.eldercare.backend.administration.correction.api.dto.CreationMethod;
import com.eldercare.backend.administration.correction.internal.domain.CorrectionMethodSelector;
import com.eldercare.backend.administration.correction.internal.domain.CorrectionMethodSelector.Facts;
import com.eldercare.backend.administration.parameter.api.dto.ParameterKind;
import com.eldercare.backend.administration.parameter.internal.domain.ParameterValidator;
import com.eldercare.backend.administration.parameter.internal.domain.ParameterValidator.Definition;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.MissingNode;

/** 000, 002: bổ sung nhánh và điều kiện còn thiếu của các hàm thuần quản trị. */
class AdministrationDomainBranchTest {

    private static final Instant NOW = Instant.parse("2026-12-06T03:00:00Z");
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final ParameterValidator validator = new ParameterValidator();

    private static JsonNode json(String value) {
        return value == null ? null : JSON.readTree(value);
    }

    private static Definition def(String code, ParameterKind kind, String unit, String constraints, String current) {
        return new Definition(code, kind, unit, json(constraints), json(current));
    }

    private void valid(Definition target, String value, Definition... others) {
        assertThatCode(() -> validator.validate(target, json(value), List.of(others)))
                .doesNotThrowAnyException();
    }

    private void invalid(Definition target, String value, Definition... others) {
        assertThatThrownBy(() -> validator.validate(target, json(value), List.of(others)))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void FR_015_missingValueIsRejected() {
        var count = def("CFG-A", ParameterKind.INTEGER, null, null, "1");

        assertThatThrownBy(() -> validator.validate(count, null, List.of())).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> validator.validate(count, MissingNode.getInstance(), List.of()))
                .isInstanceOf(InvalidValueException.class);
        valid(count, "999999");
    }

    @Test
    void FR_015_durationNeedsBothValueAndUnit() {
        var duration = def("CFG-D", ParameterKind.DURATION, "HOURS", null, null);

        invalid(duration, "{\"unit\":\"HOURS\"}");
        invalid(duration, "{\"value\":1}");
        valid(duration, "{\"value\":1,\"unit\":\"HOURS\"}");
    }

    @Test
    void FR_015_timeOfDayMustBeRealHourAndMinute() {
        var time = def("CFG-T", ParameterKind.TIME_OF_DAY, null, null, null);

        valid(time, "\"07:30\"");
        invalid(time, "730");
        invalid(time, "\"7:30\"");
        invalid(time, "\"25:00\"");
    }

    @Test
    void FR_015_tableMustBeObjectOrList() {
        var table = def("CFG-B", ParameterKind.TABLE, null, null, null);

        valid(table, "{}");
        valid(table, "[]");
        invalid(table, "\"x\"");
    }

    @Test
    void FR_015_greaterThanIsCheckedFromBothSides() {
        var smaller = def("CFG-S", ParameterKind.DURATION, "HOURS", null, "{\"value\":48,\"unit\":\"HOURS\"}");
        var larger = def(
                "CFG-L",
                ParameterKind.DURATION,
                "HOURS",
                "{\"greaterThan\":\"CFG-S\"}",
                "{\"value\":96,\"unit\":\"HOURS\"}");
        var unset = def("CFG-S", ParameterKind.DURATION, "HOURS", null, "null");

        invalid(larger, "{\"value\":48,\"unit\":\"HOURS\"}", smaller);
        invalid(smaller, "{\"value\":96,\"unit\":\"HOURS\"}", larger);
        valid(larger, "{\"value\":97,\"unit\":\"HOURS\"}", smaller);
        valid(larger, "{\"value\":1,\"unit\":\"HOURS\"}", unset);
    }

    @Test
    void FR_015_greaterThanBetweenDifferentUnitsIsAConfigurationError() {
        var minutes = def("CFG-S", ParameterKind.DURATION, "MINUTES", null, "{\"value\":1,\"unit\":\"MINUTES\"}");
        var hours = def("CFG-L", ParameterKind.DURATION, "HOURS", "{\"greaterThan\":\"CFG-S\"}", null);

        assertThatThrownBy(() -> validator.validate(hours, json("{\"value\":2,\"unit\":\"HOURS\"}"), List.of(minutes)))
                .isInstanceOf(IllegalStateException.class);
    }

    private static final long FLOOR = 2;
    private static final CurrentUser NURSE = FakePermissions.user(11, Role.NURSING_STAFF);

    private final ScopeApi scope = mock(ScopeApi.class);
    private final AccountApi accounts = mock(AccountApi.class);

    private Optional<CreationMethod> select(boolean canRecord, Long floor) {
        return new CorrectionMethodSelector(scope, accounts)
                .select(NURSE, new Facts(10, Optional.ofNullable(floor), canRecord, NOW));
    }

    private void sameRoleAsRecorder(boolean value) {
        when(accounts.hasRole(anyLong(), any(Role[].class))).thenReturn(value);
    }

    @Test
    void FR_026_withoutFloorOnlySameRoleWithPermissionMayCorrect() {
        sameRoleAsRecorder(true);

        assertThat(select(true, null)).contains(CreationMethod.C);
        assertThat(select(false, null)).isEmpty();

        sameRoleAsRecorder(false);
        assertThat(select(true, null)).isEmpty();
    }

    @Test
    void FR_026_originalRecorderWithoutPermissionDoesNotGetMethodA() {
        var selected = new CorrectionMethodSelector(scope, accounts)
                .select(NURSE, new Facts(11, Optional.empty(), false, NOW));

        assertThat(selected).isEmpty();
    }

    @Test
    void FR_026_responsibleUserOutOfScopeCannotCorrect() {
        when(scope.shiftLead(FLOOR, NOW)).thenReturn(Optional.of(11L));
        when(scope.assignedFloorManager(FLOOR)).thenReturn(Optional.empty());
        when(scope.inScope(any(), any())).thenReturn(false);
        sameRoleAsRecorder(true);

        assertThat(select(true, FLOOR)).isEmpty();
    }

    @Test
    void FR_026_sameRoleUsesMethodCOnlyWhenFloorHasNoResponsiblePerson() {
        when(scope.shiftLead(FLOOR, NOW)).thenReturn(Optional.empty());
        when(scope.assignedFloorManager(FLOOR)).thenReturn(Optional.empty());
        sameRoleAsRecorder(true);
        assertThat(select(true, FLOOR)).contains(CreationMethod.C);

        when(scope.assignedFloorManager(FLOOR)).thenReturn(Optional.of(99L));
        assertThat(select(true, FLOOR)).isEmpty();

        when(scope.assignedFloorManager(FLOOR)).thenReturn(Optional.empty());
        sameRoleAsRecorder(false);
        assertThat(select(true, FLOOR)).isEmpty();
    }

    @Test
    void FR_passwordReset_onlyUsableNonResidentAccountsWithPhone() {
        var phone = Optional.of("0900000000");

        assertThat(PasswordResetRules.eligible(AccountType.STAFF, AccountStatus.TEMPORARILY_LOCKED, phone))
                .isTrue();
        assertThat(PasswordResetRules.eligible(AccountType.RESIDENT, AccountStatus.ACTIVE, phone))
                .isFalse();
        assertThat(PasswordResetRules.eligible(AccountType.STAFF, AccountStatus.INACTIVE, phone))
                .isFalse();
        assertThat(PasswordResetRules.eligible(AccountType.STAFF, AccountStatus.LOCKED, phone))
                .isFalse();
        assertThat(PasswordResetRules.eligible(AccountType.STAFF, AccountStatus.ACTIVE, Optional.of(" ")))
                .isFalse();
    }

    @Test
    void FR_login_decisionForEveryAccountState() {
        var later = NOW.plusSeconds(60);

        assertThat(LoginRules.decide(AccountStatus.ACTIVE, null, false, NOW).countsFailure())
                .isTrue();
        assertThat(LoginRules.decide(AccountStatus.LOCKED, null, false, NOW).countsFailure())
                .isFalse();
        assertThat(LoginRules.decide(null, null, true, NOW).errorCode()).isEqualTo(LoginRules.LOGIN_FAILED);
        assertThat(LoginRules.decide(AccountStatus.TEMPORARILY_LOCKED, later, true, NOW)
                        .unlocksAt())
                .isEqualTo(later);
        assertThat(LoginRules.decide(AccountStatus.TEMPORARILY_LOCKED, null, true, NOW)
                        .allowed())
                .isFalse();
        assertThat(LoginRules.decide(AccountStatus.TEMPORARILY_LOCKED, NOW, true, NOW)
                        .allowed())
                .isTrue();
        assertThat(LoginRules.decide(AccountStatus.INACTIVE, null, true, NOW).errorCode())
                .isEqualTo("ACCOUNT_CONTACT_FACILITY");
        assertThat(LoginRules.decide(AccountStatus.LOCKED, null, true, NOW).errorCode())
                .isEqualTo("ACCOUNT_CONTACT_FACILITY");
    }

    private static RoleGrant grant(PermissionScope scope, String... footnotes) {
        return new RoleGrant(scope, Set.of(footnotes), GrantSource.ROLE);
    }

    @Test
    void FR_permission_broaderGrantReplacesNarrowerOnlyWhenItHasNoExtraCondition() {
        var assigned = grant(PermissionScope.ASSIGNED);
        var facility = grant(PermissionScope.FACILITY);
        var conditional = grant(PermissionScope.FACILITY, "1");

        assertThat(RoleGrants.add(Set.of(facility), assigned)).containsExactly(facility);
        assertThat(RoleGrants.add(Set.of(assigned), facility)).containsExactly(facility);
        assertThat(RoleGrants.add(Set.of(assigned), conditional)).containsExactlyInAnyOrder(assigned, conditional);
        assertThat(RoleGrants.add(Set.of(grant(PermissionScope.SELF)), facility))
                .hasSize(2);
    }

    @Test
    void FR_015_smallerValueBelowTheLargerParameterIsAccepted() {
        var smaller = def("CFG-S", ParameterKind.DURATION, "HOURS", null, null);
        var larger = def(
                "CFG-L",
                ParameterKind.DURATION,
                "HOURS",
                "{\"greaterThan\":\"CFG-S\"}",
                "{\"value\":96,\"unit\":\"HOURS\"}");

        valid(smaller, "{\"value\":1,\"unit\":\"HOURS\"}", larger);
    }
}
