package com.eldercare.backend.admission.api.events;

import com.eldercare.backend.common.notification.HasNotificationRequests;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.SourceRecord;
import java.time.Instant;
import java.util.List;

/**
 * Người đại diện đề nghị hạ mức chăm sóc xuống dưới mức Bác sĩ đánh giá gần nhất (Q-561, D chốt 2026-12-18): Bác sĩ đánh
 * giá lại trước; ra mức đề nghị thì Hành chính hoàn thiện, gửi duyệt; giữ mức thì Hành chính hủy yêu cầu kèm lý do. Mức Nhẹ.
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
                "Gia đình đề nghị hạ mức chăm sóc",
                "Người đại diện đề nghị hạ mức chăm sóc, Bác sĩ đánh giá lại mức chăm sóc của người cao tuổi.",
                at));
    }
}
