package com.eldercare.backend.admission.api.events;

import com.eldercare.backend.common.notification.HasNotificationRequests;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.SourceRecord;
import java.time.Instant;
import java.util.List;

/**
 * Gia đình đề nghị đổi mức chăm sóc, tăng hay hạ (Q-561, Q-564): Bác sĩ đánh giá lại trước; mức khác đề nghị thì Bác sĩ
 * ghi quyết định của gia đình (Q-565); sau đó Hành chính hoàn thiện, gửi duyệt. Mức Nhẹ.
 */
public record CareLevelReassessmentRequested(long requestId, long residentId, Instant at)
        implements HasNotificationRequests {

    @Override
    public List<NotificationRequest> notificationRequests() {
        return List.of(Notices.of(
                "CARE_LEVEL_REASSESSMENT_REQUESTED",
                new SourceRecord("M02.RESIDENCY_CHANGE", String.valueOf(requestId)),
                "CARE_LEVEL_REASSESSMENT_REQUESTED:" + requestId,
                NotificationLevel.LOW,
                residentId,
                Notices.DOCTOR,
                "Người đại diện đề nghị đổi mức chăm sóc",
                "Người đại diện đề nghị đổi mức chăm sóc, Bác sĩ đánh giá lại mức chăm sóc của người cao tuổi.",
                at));
    }
}
