package com.eldercare.backend.incident.internal.emergency.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.RecipientGroup;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Chuyển viện (BR-M05-14): Quản lý viện được báo để ký giấy chuyển cơ sở khám bệnh, chữa bệnh; ca Khẩn cấp báo mức Khẩn cấp. */
class BR_M05_14_TransferNoticeTest {
    private static final Instant AT = Instant.parse("2026-11-30T03:00:00Z");

    @Test
    void managerIsNotified_withUnitAndCompanion() {
        var notice = TransferNotices.managerToSign(7L, 100L, 9L, "Bệnh viện X", "Gia đình", false, AT);

        assertThat(notice.recipientGroups())
                .containsExactly(new RecipientGroup.FacilityRole(Role.NURSING_HOME_MANAGER));
        assertThat(notice.level()).contains(NotificationLevel.MEDIUM);
        assertThat(notice.content().get(0).content())
                .contains("Bệnh viện X")
                .contains("Gia đình")
                .contains("ký giấy chuyển")
                .doesNotContain("ký bổ sung");
    }

    @Test
    void criticalIncident_urgentAndSignedAfterwards() {
        var notice = TransferNotices.managerToSign(7L, 100L, null, "Bệnh viện X", "Điều dưỡng A", true, AT);

        assertThat(notice.level()).contains(NotificationLevel.URGENT);
        assertThat(notice.content().get(0).content()).contains("ký bổ sung");
    }
}
