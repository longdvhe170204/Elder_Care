package com.eldercare.backend.nutrition;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.nutrition.api.events.MenuPublicationReminder;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 011 FR-027, Q-521: chưa gửi thực đơn thì chỉ nhắc Bếp; đang chờ duyệt thì báo thêm Bác sĩ. */
class BR_34_MenuReminderRecipientTest {

    @Test
    void FR_027_notSubmitted_remindsKitchenOnly() {
        assertThat(recipients(false)).containsExactly(new RecipientGroup.FacilityRole(Role.KITCHEN_STAFF));
    }

    @Test
    void FR_027_awaitingPublication_alsoNotifiesDoctor() {
        assertThat(recipients(true))
                .containsExactly(
                        new RecipientGroup.FacilityRole(Role.KITCHEN_STAFF),
                        new RecipientGroup.FacilityRole(Role.DOCTOR));
    }

    private static List<RecipientGroup> recipients(boolean awaitingPublication) {
        return new MenuPublicationReminder(LocalDate.of(2026, 12, 21), awaitingPublication, Instant.EPOCH)
                .notificationRequests().stream()
                        .flatMap(r -> r.recipientGroups().stream())
                        .toList();
    }
}
