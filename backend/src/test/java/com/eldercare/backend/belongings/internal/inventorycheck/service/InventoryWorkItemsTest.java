package com.eldercare.backend.belongings.internal.inventorycheck.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.shared.api.SimpleRecordApi;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.belongings.internal.inventorycheck.domain.InventoryCheck;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.work.WorkPriority;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** 000 FR-075b (BF-14 bước 7): phiếu Chờ kiểm kê chỉ vào việc của Hành chính. */
class InventoryWorkItemsTest {

    @SuppressWarnings("unchecked")
    private static List<?> itemsFor(CurrentUser user) {
        var check = mock(InventoryCheck.class);
        when(check.periodCode()).thenReturn("2026-11");
        when(check.dueDate()).thenReturn(LocalDate.of(2026, 11, 30));
        SimpleRecord<InventoryCheck> row = mock(SimpleRecord.class);
        when(row.id()).thenReturn(3L);
        when(row.content()).thenReturn(check);
        when(row.createdAt()).thenReturn(Instant.parse("2026-11-20T02:00:00Z"));
        var records = mock(SimpleRecordApi.class);
        when(records.listByStatus(InventoryCheck.KIND, Set.of(InventoryCheck.WAITING)))
                .thenReturn(List.of(row));
        ObjectProvider<CurrentUser> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(user);
        var time = mock(BusinessTime.class);
        when(time.today()).thenReturn(LocalDate.of(2026, 12, 1));
        return new InventoryWorkItems(records, provider, time).items();
    }

    @Test
    void FR_075b_officeSeesWaitingCheck_nurseDoesNot() {
        assertThat(itemsFor(FakePermissions.user(1, Role.OFFICE_STAFF)))
                .singleElement()
                .satisfies(i -> {
                    var item = (com.eldercare.backend.common.work.WorkItem) i;
                    assertThat(item.steps()).containsExactly(WorkStep.COUNT_INVENTORY);
                    assertThat(item.priority()).isEqualTo(WorkPriority.HIGH);
                    assertThat(item.title()).isEqualTo("Phiếu kiểm kê kỳ 2026-11, hạn 30/11/2026");
                });
        assertThat(itemsFor(FakePermissions.user(2, Role.NURSING_STAFF))).isEmpty();
    }
}
