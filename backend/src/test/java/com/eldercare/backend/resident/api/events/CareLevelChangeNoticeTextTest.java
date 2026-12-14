package com.eldercare.backend.resident.api.events;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.resident.api.dto.CareLevel;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Kiểm thử 2026-12-17: thông báo cần lập yêu cầu đổi mức ghi tên mức tiếng Việt, không ghi mã (SPECIAL). */
class CareLevelChangeNoticeTextTest {

    private static final Instant AT = Instant.parse("2026-12-17T01:00:00Z");

    @Test
    void neededNotice_namesTheLevelInVietnamese() {
        String text = new CareLevelChangeRequestNeeded(7, 9, CareLevel.SPECIAL, AT)
                .notificationRequests()
                .toString();
        assertThat(text).contains("(Đặc biệt)").doesNotContain("SPECIAL");
    }

    @Test
    void reminderNotice_namesTheLevelInVietnamese() {
        String text = new CareLevelChangeRequestReminder(7, 9, CareLevel.REGULAR, 2, AT)
                .notificationRequests()
                .toString();
        assertThat(text).contains("(Thường xuyên)").doesNotContain("REGULAR)");
    }
}
