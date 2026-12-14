package com.eldercare.backend.resident.api.events;

import com.eldercare.backend.common.notification.HasNotificationRequests;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.SourceRecord;
import com.eldercare.backend.resident.api.dto.CareLevel;
import java.time.Instant;
import java.util.List;

/** Nhắc lập yêu cầu đổi mức; báo Hành chính mức Nhẹ. Khóa sự kiện (residentId, assessmentId, reminderNumber). */
public record CareLevelChangeRequestReminder(
        long residentId, long assessmentId, CareLevel newLevel, int reminderNumber, Instant at)
        implements HasNotificationRequests {

    @Override
    public List<NotificationRequest> notificationRequests() {
        return List.of(Notices.of(
                "CARE_LEVEL_CHANGE_REQUEST_REMINDER",
                NotificationLevel.LOW,
                new SourceRecord("M01.ASSESSMENT", String.valueOf(assessmentId)),
                "CARE_LEVEL_CHANGE_REQUEST_REMINDER:" + residentId + ":" + assessmentId + ":" + reminderNumber,
                residentId,
                null,
                List.of(Notices.OFFICE),
                Notices.general("Nhắc lần " + reminderNumber + ": còn thiếu yêu cầu đổi mức chăm sóc ("
                        + newLevel.label() + ")."),
                "Nhắc lập yêu cầu đổi mức chăm sóc",
                "Nhắc lập yêu cầu đổi mức chăm sóc cho người cao tuổi.",
                at));
    }
}
