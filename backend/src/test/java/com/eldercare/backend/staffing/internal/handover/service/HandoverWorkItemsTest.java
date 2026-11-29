package com.eldercare.backend.staffing.internal.handover.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.staffing.internal.handover.domain.HandoverRecord;
import com.eldercare.backend.staffing.internal.handover.persistence.HandoverStore;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** 000 FR-075b (BF-13 bước 14): bàn giao Đã lập vào việc của người được lệnh xác nhận. */
class HandoverWorkItemsTest {

    @Test
    @SuppressWarnings("unchecked")
    void FR_075b_onlyHandoversUserCanConfirm() {
        var a = new HandoverRecord(
                1,
                11,
                12L,
                5,
                5L,
                "PREPARED",
                Instant.parse("2026-11-29T00:00:00Z"),
                Instant.parse("2026-11-29T10:30:00Z"),
                null,
                2);
        var b = new HandoverRecord(
                2,
                21,
                22L,
                6,
                6L,
                "PREPARED",
                Instant.parse("2026-11-29T00:00:00Z"),
                Instant.parse("2026-11-29T10:40:00Z"),
                null,
                2);
        var store = mock(HandoverStore.class);
        when(store.prepared()).thenReturn(List.of(a, b));
        var service = mock(HandoverService.class);
        when(service.allowedCommands(1)).thenReturn(List.of("confirm", "comment"));
        when(service.allowedCommands(2)).thenReturn(List.of("addItem"));
        CurrentUser me = FakePermissions.user(7, Role.FLOOR_MANAGER);
        ObjectProvider<CurrentUser> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(me);

        var items = new HandoverWorkItems(store, service, provider).items();

        assertThat(items).singleElement().satisfies(i -> {
            assertThat(i.subject().id()).isEqualTo(1);
            assertThat(i.steps()).containsExactly(WorkStep.CONFIRM_HANDOVER);
            assertThat(i.since()).isEqualTo(Instant.parse("2026-11-29T10:30:00Z"));
        });
    }
}
