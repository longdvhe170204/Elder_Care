package com.eldercare.backend.billing.internal.period.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.billing.internal.period.domain.AwaitingPeriod;
import com.eldercare.backend.billing.internal.period.persistence.CostStatementStore;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** Kiểm thử 2026-12-15 (BF-09 bước 7): bảng đã gửi chốt vào việc của Quản lý viện, mỗi kỳ một việc. */
class CostStatementWorkItemsTest {

    @SuppressWarnings("unchecked")
    private static ObjectProvider<CurrentUser> provider(CurrentUser user) {
        ObjectProvider<CurrentUser> p = mock(ObjectProvider.class);
        when(p.getObject()).thenReturn(user);
        return p;
    }

    @Test
    void BF09_managerSeesOneItemPerPeriod_officeDoesNot() {
        var statements = mock(CostStatementStore.class);
        when(statements.awaitingFinalization())
                .thenReturn(List.of(
                        new AwaitingPeriod(1, YearMonth.of(2026, 12), 23, Instant.parse("2026-12-31T09:00:00Z"))));
        var permissions = mock(PermissionApi.class);
        when(permissions.permissions(any()))
                .thenReturn(Set.of(new PermissionKey(Function.PERIOD_CLOSING, Operation.FINALIZE)));

        assertThat(new CostStatementWorkItems(
                                statements, permissions, provider(FakePermissions.user(1, Role.NURSING_HOME_MANAGER)))
                        .items())
                .singleElement()
                .satisfies(i -> {
                    assertThat(i.subject().id()).isEqualTo(1);
                    assertThat(i.title()).isEqualTo("Tháng 12/2026: 23 bảng chi phí chờ chốt");
                    assertThat(i.steps()).containsExactly(WorkStep.FINALIZE_STATEMENTS);
                });
        assertThat(new CostStatementWorkItems(
                                statements, permissions, provider(FakePermissions.user(2, Role.OFFICE_STAFF)))
                        .items())
                .isEmpty();
    }
}
