package com.eldercare.backend.incident.internal.alert.domain;

import com.eldercare.backend.common.notification.HasNotificationRequests;
import com.eldercare.backend.common.notification.NotificationRequest;
import java.util.List;

/**
 * Người cao tuổi bấm SOS khi không ở viện (tạm vắng, nằm bệnh viện): không có cảnh báo, chỉ báo người liên hệ chính và
 * báo để biết cho bác sĩ, trưởng tầng. 009 nhận qua {@link HasNotificationRequests}.
 */
public record SosOutsideNoticeRequested(long residentId, List<NotificationRequest> notificationRequests)
        implements HasNotificationRequests {
    public SosOutsideNoticeRequested {
        notificationRequests = List.copyOf(notificationRequests);
    }
}
