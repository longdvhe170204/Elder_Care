package com.eldercare.backend.notification.internal.urgent.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.notification.api.dto.RecipientType;
import com.eldercare.backend.notification.internal.urgent.domain.CallReminderHandoff;
import com.eldercare.backend.notification.internal.urgent.domain.CallReminderTarget.Tier;
import com.eldercare.backend.notification.internal.urgent.domain.Reminder;
import com.eldercare.backend.notification.internal.urgent.persistence.CallReminderStore;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** Kiểm thử 2026-12-15 (BR-75): lượt nhắc gọi đang nhắc mình chỉ có thông báo, "Việc của tôi" trống. */
class CallReminderWorkItemsTest {

    private static final Instant AT = Instant.parse("2026-12-15T09:00:00Z");

    private static Reminder reminder(long id, long staff) {
        return new Reminder(
                id,
                0,
                RecipientType.STAFF,
                1,
                null,
                null,
                null,
                null,
                "AWAITING_RESULT",
                null,
                null,
                AT,
                staff,
                Tier.MANAGERS);
    }

    @Test
    void BR_75_remindersOfMine_oneItem_othersNotCounted() {
        CurrentUser user = FakePermissions.user(1, Role.NURSING_HOME_MANAGER);
        long me = user.staffId().orElseThrow();
        @SuppressWarnings("unchecked")
        ObjectProvider<CurrentUser> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(user);
        var store = mock(CallReminderStore.class);
        when(store.awaiting()).thenReturn(List.of(reminder(3, me + 1), reminder(4, me), reminder(5, me)));
        when(store.handoffs(4))
                .thenReturn(List.of(new CallReminderHandoff(null, me, Tier.MANAGERS, "INITIAL", AT, AT)));

        assertThat(new CallReminderWorkItems(store, provider).items())
                .singleElement()
                .satisfies(i -> {
                    assertThat(i.subject().id()).isEqualTo(4);
                    assertThat(i.title()).isEqualTo("2 lượt nhắc gọi điện chờ ghi kết quả");
                    assertThat(i.steps()).containsExactly(WorkStep.RECORD_CALL);
                    assertThat(i.since()).isEqualTo(AT);
                });

        when(store.awaiting()).thenReturn(List.of(reminder(3, me + 1)));
        assertThat(new CallReminderWorkItems(store, provider).items()).isEmpty();
    }
}
