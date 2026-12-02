package com.eldercare.backend.staffing.api.events;

import com.eldercare.backend.common.notification.HasNotificationRequests;
import com.eldercare.backend.common.notification.NotificationRequest;
import java.time.Instant;
import java.util.List;

/** Q-467: gói bàn giao việc còn lại được giao, hủy hoặc nhận; Modulith chuyển thông báo sau commit. */
public record PersonalHandoverChanged(
        String key, String action, Instant occurredAt, List<NotificationRequest> notificationRequests)
        implements HasNotificationRequests {
    public PersonalHandoverChanged {
        notificationRequests = List.copyOf(notificationRequests);
    }

    public String eventKey() {
        return "PERSONAL_HANDOVER_" + action + ":" + key;
    }
}
