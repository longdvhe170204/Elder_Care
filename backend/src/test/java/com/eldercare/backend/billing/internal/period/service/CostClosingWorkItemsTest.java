package com.eldercare.backend.billing.internal.period.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.billing.internal.period.domain.AwaitingStatement;
import com.eldercare.backend.billing.internal.period.persistence.CostStatementStore;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/**
 * 000 FR-075b (BF-09, BF-10; Q-542): bảng chi phí Chờ chốt vào "Việc của tôi" của Quản lý viện. Bảng kỳ cuối, bảng bổ sung
 * (kết thúc lưu trú, qua đời) mỗi bảng một việc mở thẳng bảng đó; bảng tháng thường gộp một việc cho mỗi tháng.
 */
class CostClosingWorkItemsTest {

    private static final Instant T1 = Instant.parse("2026-12-15T04:46:00Z");
    private static final Instant T2 = Instant.parse("2026-12-15T05:00:00Z");
    private static final YearMonth DEC = YearMonth.of(2026, 12);
    private static final PermissionKey FINALIZE = new PermissionKey(Function.PERIOD_CLOSING, Operation.FINALIZE);

    @SuppressWarnings("unchecked")
    private static List<WorkItem> itemsFor(CurrentUser user, Set<PermissionKey> granted) {
        var store = mock(CostStatementStore.class);
        when(store.awaitingFinalization())
                .thenReturn(List.of(
                        new AwaitingStatement(14, 1, 9041, DEC, "REGULAR", true, T1),
                        new AwaitingStatement(15, 1, 9001, DEC, "REGULAR", false, T1),
                        new AwaitingStatement(16, 1, 9003, DEC, "REGULAR", false, T2),
                        new AwaitingStatement(17, 1, 9033, DEC, "SUPPLEMENTARY", false, T2)));
        var residents = mock(ResidentApi.class);
        when(residents.identity(any(Long.class))).thenAnswer(a -> {
            long id = a.getArgument(0);
            return new IdentityView(id, "NCT-2026-00" + id, "Người " + id, Optional.empty());
        });
        var permissions = mock(PermissionApi.class);
        when(permissions.permissions(any())).thenReturn(granted);
        ObjectProvider<CurrentUser> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(user);
        return new CostClosingWorkItems(store, residents, permissions, provider).items();
    }

    @Test
    void FR_075b_managerSeesFinalAndSupplementaryPerStatement_regularGroupedByMonth() {
        var items = itemsFor(FakePermissions.user(1, Role.NURSING_HOME_MANAGER), Set.of(FINALIZE));

        assertThat(items).hasSize(3);
        assertThat(items).allSatisfy(i -> {
            assertThat(i.flow()).isEqualTo(WorkFlow.COST_CLOSING);
            assertThat(i.steps()).containsExactly(WorkStep.FINALIZE_STATEMENT);
        });
        assertThat(items.get(0).subject()).isEqualTo(new WorkSubject(WorkSubjectType.COST_STATEMENT, 14));
        assertThat(items.get(0).residentId()).isEqualTo(9041L);
        assertThat(items.get(0).title()).isEqualTo("Người 9041 · NCT-2026-009041 · Bảng kỳ cuối tháng 12/2026");
        assertThat(items.get(0).since()).isEqualTo(T1);
        assertThat(items.get(1).subject()).isEqualTo(new WorkSubject(WorkSubjectType.COST_STATEMENT, 17));
        assertThat(items.get(1).title()).isEqualTo("Người 9033 · NCT-2026-009033 · Bảng bổ sung tháng 12/2026");
        assertThat(items.get(2).subject()).isEqualTo(new WorkSubject(WorkSubjectType.COST_PERIOD, 1));
        assertThat(items.get(2).residentId()).isNull();
        assertThat(items.get(2).title()).isEqualTo("Bảng chi phí tháng 12/2026 · 2 bảng");
        assertThat(items.get(2).since()).isEqualTo(T1);
    }

    @Test
    void FR_075b_othersWithoutFinalizePermission_seeNothing() {
        assertThat(itemsFor(FakePermissions.user(2, Role.OFFICE_STAFF), Set.of()))
                .isEmpty();
        assertThat(itemsFor(FakePermissions.user(3, Role.ACCOUNTANT), Set.of())).isEmpty();
    }
}
