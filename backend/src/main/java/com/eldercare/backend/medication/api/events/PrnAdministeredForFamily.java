package com.eldercare.backend.medication.api.events;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Báo người thân sau mỗi lần dùng thuốc khi cần theo hướng dẫn của gia đình (Q-512): mức Nhẹ, gồm thuốc, giờ, lý do và
 * chỉ số đo; gửi người liên hệ chính và người đại diện như thông báo thuốc gửi sắp hết.
 */
public record PrnAdministeredForFamily(
        long prnAdministrationId,
        long residentId,
        String medicationName,
        String reason,
        String measurements,
        long recordedBy,
        Instant administeredAt)
        implements HasNotificationRequests {

    @Override
    public List<NotificationRequest> notificationRequests() {
        List<ContentPart> content = new ArrayList<>();
        content.add(new ContentPart(
                InformationType.GENERAL, "Viện đã cho dùng thuốc khi cần theo hướng dẫn của gia đình."));
        content.add(new ContentPart(
                InformationType.HEALTH,
                "Thuốc: " + medicationName + ". Lý do: " + reason
                        + (measurements == null || measurements.isBlank() ? "" : ". Chỉ số: " + measurements)));
        return List.of(new NotificationRequest(
                "M07",
                "PRN_ADMINISTERED",
                SourceGroup.MEDICATION,
                new SourceRecord("M07.PRN_ADMINISTRATION", String.valueOf(prnAdministrationId)),
                "PRN_ADMINISTERED:" + prnAdministrationId,
                Optional.of(NotificationLevel.LOW),
                Optional.of(residentId),
                Optional.empty(),
                List.of(new RecipientGroup.PrimaryContact(residentId), new RecipientGroup.Representative(residentId)),
                content,
                Optional.empty(),
                Optional.of("Đã dùng thuốc khi cần"),
                Optional.of(recordedBy),
                false,
                administeredAt,
                Map.of("prnAdministrationId", prnAdministrationId),
                false,
                Optional.of(InformationSubject.ABOUT_RESIDENT),
                Optional.empty()));
    }
}
