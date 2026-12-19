package com.eldercare.backend.administration.account.internal.permission.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountStatus;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.internal.domain.Account;
import com.eldercare.backend.administration.account.internal.permission.domain.Delegation;
import com.eldercare.backend.administration.account.internal.permission.domain.GrantSource;
import com.eldercare.backend.administration.account.internal.permission.domain.PermissionScope;
import com.eldercare.backend.administration.account.internal.permission.domain.PermissionViews.AccountPermissions;
import com.eldercare.backend.administration.account.internal.permission.domain.RoleGrant;
import com.eldercare.backend.administration.account.internal.permission.persistence.PermissionChanges;
import com.eldercare.backend.administration.account.internal.persistence.AccountStore;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.VersionMismatchException;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.ObjectProvider;

class DelegationTest {
    private final AccountStore accounts = mock();
    private final PermissionChanges changes = mock();
    private final RolePermissionCalculator calculator = mock();
    private final CurrentUser actor = mock();
    private final AuditLogApi audit = mock();
    private final PermissionChangeService service;
    private final Reason reason = Reason.of("Phụ trách danh mục");

    @SuppressWarnings("unchecked")
    DelegationTest() {
        ObjectProvider<CurrentUser> provider = mock();
        when(provider.getObject()).thenReturn(actor);
        when(actor.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));
        when(actor.accountId()).thenReturn(1L);
        var target =
                new Account(2L, "nv", AccountType.STAFF, 3L, null, null, AccountStatus.ACTIVE, null, null, null, 1, 4);
        when(accounts.lock(2L)).thenReturn(Optional.of(target));
        when(accounts.find(2L)).thenReturn(Optional.of(target));
        AccountPermissionsQuery query = mock();
        when(query.of(eq(2L), anyString(), anyList())).thenReturn(mock(AccountPermissions.class));
        service = new PermissionChangeService(changes, mock(), accounts, query, calculator, provider, audit, mock());
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"FLOOR_MANAGER", "NURSING_STAFF"})
    void FR_024_grantAndRevoke(Role role) {
        when(accounts.roles(2L)).thenReturn(Set.of(role));
        var item = Delegation.CARE_CREATE;
        when(calculator.current(actor))
                .thenReturn(Map.of(
                        item.key(), Set.of(new RoleGrant(PermissionScope.FACILITY, Set.of(), GrantSource.ROLE))));
        service.delegate(2L, "4", Set.of(item), reason);
        verify(changes).replaceDelegations(2L, 1L, Set.of(item));
        service.delegate(2L, "4", Set.of(), reason);
        verify(changes).replaceDelegations(2L, 1L, Set.of());
        verify(accounts, times(2)).bumpPermissionVersion(2L);
        verify(audit, times(2)).write(any());
    }

    @Test
    void FR_024_rejectInvalidRoleMissingAuthorityStaleVersionAndOnwardDelegation() {
        when(accounts.roles(2L)).thenReturn(Set.of(Role.DOCTOR));
        assertThatThrownBy(() -> service.delegate(2L, "4", Set.of(), reason))
                .isInstanceOf(ConditionNotMetException.class);
        when(accounts.roles(2L)).thenReturn(Set.of(Role.NURSING_STAFF));
        assertThatThrownBy(() -> service.delegate(2L, "4", Set.of(Delegation.CARE_UPDATE), reason))
                .isInstanceOf(ConditionNotMetException.class);
        assertThatThrownBy(() -> service.delegate(2L, "3", Set.of(), reason))
                .isInstanceOf(VersionMismatchException.class);
        when(actor.roles()).thenReturn(Set.of(Role.FLOOR_MANAGER));
        assertThatThrownBy(() -> service.delegate(2L, "4", Set.of(), reason))
                .isInstanceOf(PermissionDeniedException.class);
        verifyNoInteractions(changes, audit);
    }
}
