package com.eldercare.backend.administration.account.internal.permission.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.ScopeApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.spi.FootnoteCondition;
import com.eldercare.backend.administration.account.internal.legal.service.LegalConditionService;
import com.eldercare.backend.administration.account.internal.permission.domain.GrantSource;
import com.eldercare.backend.administration.account.internal.permission.domain.PermissionScope;
import com.eldercare.backend.administration.account.internal.permission.domain.RoleGrant;
import com.eldercare.backend.administration.account.internal.permission.persistence.PermissionChanges;
import com.eldercare.backend.administration.account.internal.scope.service.PermissionDataErrors;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Góp ý demo BF-10 (2026-12-01): danh sách người cao tuổi mất ~4 giây vì mỗi lệnh của mỗi hồ sơ đọc lại quyền vai trò. Kết
 * quả {@code allowedCommands} giữ nguyên, quyền vai trò chỉ đọc một lần cho cả nhóm lệnh của một đối tượng.
 */
class AllowedCommandsReadsPermissionsOnceTest {

    private static final PermissionKey VIEW = new PermissionKey(Function.RESIDENT_PROFILE, Operation.VIEW);
    private static final PermissionKey UPDATE = new PermissionKey(Function.RESIDENT_PROFILE, Operation.UPDATE);
    private static final PermissionKey CREATE = new PermissionKey(Function.RESIDENT_PROFILE, Operation.CREATE);

    @SuppressWarnings("unchecked")
    @Test
    void allowedCommandsReadsRolePermissionsOnceAndKeepsResult() {
        RolePermissionCalculator roles = mock(RolePermissionCalculator.class);
        ObjectProvider<FootnoteCondition> conditions = mock(ObjectProvider.class);
        when(conditions.orderedStream()).thenReturn(Stream.empty(), Stream.empty(), Stream.empty());
        DutyPermissions duties = mock(DutyPermissions.class);
        when(duties.grant(any(), any(), any(), any())).thenReturn(Optional.empty());
        LegalConditionService legal = mock(LegalConditionService.class);
        when(legal.denial(any(), any(), any())).thenReturn(Optional.empty());
        BusinessTime time = mock(BusinessTime.class);
        when(time.now()).thenReturn(Instant.parse("2026-12-01T02:00:00Z"));
        CurrentUser user = mock(CurrentUser.class);
        when(roles.current(user))
                .thenReturn(Map.of(
                        VIEW, Set.of(new RoleGrant(PermissionScope.FACILITY, Set.of(), GrantSource.ROLE)),
                        UPDATE, Set.of(new RoleGrant(PermissionScope.FACILITY, Set.of(), GrantSource.ROLE))));
        PermissionService service = new PermissionService(
                roles,
                mock(ScopeApi.class),
                conditions,
                mock(PermissionDataErrors.class),
                duties,
                legal,
                time,
                mock(ObjectProvider.class),
                mock(PermissionChanges.class),
                mock(FamilyRights.class));
        Map<String, PermissionKey> commands = new LinkedHashMap<>();
        commands.put("VIEW_PROFILE", VIEW);
        commands.put("UPDATE_PERSONAL_INFO", UPDATE);
        commands.put("CREATE_PROFILE", CREATE);

        Set<String> allowed = service.allowedCommands(user, new Target("M01.RESIDENT", "7", 7L, null), commands);

        assertThat(allowed).containsExactly("VIEW_PROFILE", "UPDATE_PERSONAL_INFO");
        verify(roles, times(1)).current(user);
    }
}
