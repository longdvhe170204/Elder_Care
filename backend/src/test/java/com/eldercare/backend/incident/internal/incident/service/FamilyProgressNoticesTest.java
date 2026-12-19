package com.eldercare.backend.incident.internal.incident.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Tin chuyển theo dõi và đóng sự cố gửi người liên hệ chính: chỉ mức Khẩn cấp, Trung bình; chữ không nêu sức khỏe. */
class FamilyProgressNoticesTest {
    private static final Instant NOW = Instant.parse("2026-12-18T10:00:00Z");

    @Test
    void criticalMonitoringGoesOnlyToPrimaryContact() {
        var requests = IncidentNotices.familyProgress(7L, 9109L, 3L, IncidentLevel.CRITICAL, false, 16L, NOW);

        assertThat(requests).hasSize(1);
        var request = requests.get(0);
        assertThat(request.recipientGroups()).containsExactly(new RecipientGroup.PrimaryContact(9109L));
        assertThat(request.eventKey()).endsWith(":MONITORING:PRIMARY_CONTACT");
        assertThat(request.content().get(0).content()).contains("theo dõi thêm");
    }

    @Test
    void mediumClosedHasItsOwnKeyAndSaysFinished() {
        var request = IncidentNotices.familyProgress(7L, 9109L, 3L, IncidentLevel.MEDIUM, true, 16L, NOW)
                .get(0);

        assertThat(request.eventKey()).endsWith(":CLOSED:PRIMARY_CONTACT");
        assertThat(request.content().get(0).content()).contains("xử lý xong");
    }

    @Test
    void lowLevelOrNoResidentSendsNothing() {
        assertThat(IncidentNotices.familyProgress(7L, 9109L, 3L, IncidentLevel.LOW, true, 16L, NOW))
                .isEmpty();
        assertThat(IncidentNotices.familyProgress(7L, null, 3L, IncidentLevel.CRITICAL, true, 16L, NOW))
                .isEmpty();
    }
}
