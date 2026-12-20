package com.eldercare.backend.family;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.family.api.events.ResidentVisitReminder;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class ResidentVisitReminderTest {
    @Test
    void FR_069_registrationAndDayReminderAreDistinct() {
        var registration = new ResidentVisitReminder(
                        96,
                        9101,
                        LocalTime.of(9, 0),
                        LocalTime.of(11, 0),
                        List.of("An"),
                        Instant.EPOCH,
                        LocalDate.of(2026, 12, 22))
                .notificationRequests()
                .getFirst();
        var reminder = new ResidentVisitReminder(
                        96, 9101, LocalTime.of(9, 0), LocalTime.of(11, 0), List.of("An"), Instant.EPOCH, null)
                .notificationRequests()
                .getFirst();
        assertThat(registration.eventKey()).isNotEqualTo(reminder.eventKey());
        assertThat(registration.shortContent().orElseThrow()).contains("22/12/2026", "An", "09:00");
        assertThat(reminder.title().orElseThrow()).contains("Hôm nay");
    }
}
