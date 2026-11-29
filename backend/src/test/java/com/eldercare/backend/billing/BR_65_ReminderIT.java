package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.HasNotificationRequests;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.common.scheduling.ScheduledJob;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 019 BR-M11-20 (Q-465): yêu cầu tự ứng Chờ thanh toán cho người mua quá CFG-M11-09 (mặc định 7 ngày) thì nhắc Kế toán một
 * lần; chạy lại không nhắc trùng.
 */
class BR_65_ReminderIT extends UrgentTestBase {
    @Autowired
    List<ScheduledJob> jobs;

    ScheduledJob job() {
        return jobs.stream()
                .filter(j -> j.name().equals("REMIND_PROCUREMENT_REQUESTS"))
                .findFirst()
                .orElseThrow();
    }

    List<RecipientGroup> reminders(long id, String event) {
        return events.stream(HasNotificationRequests.class)
                .flatMap(e -> e.notificationRequests().stream())
                .filter(n ->
                        n.eventType().equals(event) && n.sourceRecord().id().equals(Long.toString(id)))
                .flatMap(n -> n.recipientGroups().stream())
                .toList();
    }

    long awaitingPayment() throws Exception {
        long id = selfAdvanced(1_800_000, 1_800_000);
        as(accountant);
        command(id, "confirm-match").andExpect(status().isOk());
        return id;
    }

    @Test
    void Q465_awaitingPaymentPastSevenDaysRemindsAccountantOnce() throws Exception {
        long due = awaitingPayment();
        long early = awaitingPayment();
        jdbc.update(
                "UPDATE procurement_request SET awaiting_reimbursement_at = ? WHERE id = ?",
                java.time.LocalDateTime.ofInstant(time.now(), com.eldercare.backend.common.time.BusinessTime.ZONE)
                        .minusDays(7),
                due);
        jdbc.update(
                "UPDATE procurement_request SET awaiting_reimbursement_at = ? WHERE id = ?",
                java.time.LocalDateTime.ofInstant(time.now(), com.eldercare.backend.common.time.BusinessTime.ZONE)
                        .minusDays(6),
                early);
        job().runNow();
        job().runNow();
        assertThat(reminders(due, "PROCUREMENT_REIMBURSEMENT_OVERDUE"))
                .containsExactly(new RecipientGroup.FacilityRole(Role.ACCOUNTANT));
        assertThat(reminders(early, "PROCUREMENT_REIMBURSEMENT_OVERDUE")).isEmpty();
    }
}
