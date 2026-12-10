package com.eldercare.backend.staffing.api.events;

import com.eldercare.backend.common.notification.HasNotificationRequests;
import com.eldercare.backend.common.notification.NotificationRequest;
import java.time.Instant;
import java.util.List;

/**
 * Q-513: lịch đã công bố của tháng chưa bắt đầu được sửa bằng import file; mỗi nhân viên bị đổi ca nhận một thông báo.
 * Dịch vụ nguồn phát trong transaction, Modulith chuyển sau commit.
 */
public record ScheduleImported(
        long scheduleId, List<Long> staffIds, Instant occurredAt, List<NotificationRequest> notificationRequests)
        implements HasNotificationRequests {
    public ScheduleImported {
        staffIds = List.copyOf(staffIds);
        notificationRequests = List.copyOf(notificationRequests);
    }

    public String eventKey() {
        return "SCHEDULE_IMPORTED:" + scheduleId + ":" + occurredAt;
    }
}
