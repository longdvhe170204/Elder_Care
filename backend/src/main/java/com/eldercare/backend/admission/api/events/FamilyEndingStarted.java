package com.eldercare.backend.admission.api.events;

import com.eldercare.backend.common.notification.ContentPart;
import com.eldercare.backend.common.notification.HasNotificationRequests;
import com.eldercare.backend.common.notification.InformationSubject;
import com.eldercare.backend.common.notification.InformationType;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.common.notification.SourceGroup;
import com.eldercare.backend.common.notification.SourceRecord;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Báo người đại diện khi viện lập hồ sơ kết thúc lưu trú (Đang chuẩn bị), mức Trung bình. Nguồn {@code M02.RESIDENCY_ENDING}.
 * Demo 2026-12-09 (E làm, chờ B duyệt): theo yêu cầu gọn, chỉ báo là việc đang được thực hiện.
 */
public record FamilyEndingStarted(long residencyEndingId, long residentId, String text, Instant at)
        implements HasNotificationRequests {

    @Override
    public List<NotificationRequest> notificationRequests() {
        return List.of(new NotificationRequest(
                "M02",
                "M02_FAMILY_ENDING_STARTED",
                SourceGroup.OTHER,
                new SourceRecord("M02.RESIDENCY_ENDING", String.valueOf(residencyEndingId)),
                "M02_FAMILY_ENDING_STARTED:" + residencyEndingId,
                Optional.of(NotificationLevel.MEDIUM),
                Optional.of(residentId),
                Optional.empty(),
                List.of(new RecipientGroup.Representative(residentId)),
                List.of(new ContentPart(InformationType.GENERAL, text)),
                Optional.of(text),
                Optional.of("Kết thúc lưu trú"),
                Optional.empty(),
                false,
                at,
                Map.of(),
                false,
                Optional.of(InformationSubject.ABOUT_FAMILY_MATTER),
                Optional.empty()));
    }
}
