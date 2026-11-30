package com.eldercare.backend.notification.internal.inbox.domain;

import com.eldercare.backend.common.notification.InformationType;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.notification.api.dto.AcknowledgementMethod;
import com.eldercare.backend.notification.api.dto.NotificationStatus;
import com.eldercare.backend.notification.api.dto.RecipientType;
import java.time.Instant;
import java.util.Set;

/** Một thông báo trong hộp, kèm dữ liệu của yêu cầu để hiển thị theo quyền hiện hành. */
public record InboxItem(
        long id,
        long requestId,
        RecipientType recipientType,
        long recipientId,
        NotificationLevel level,
        String eventType,
        String title,
        Set<InformationType> visibleParts,
        boolean identityOnly,
        NotificationStatus status,
        Instant sentAt,
        Instant viewedAt,
        Instant acknowledgedAt,
        AcknowledgementMethod acknowledgementMethod,
        boolean hidden,
        Long residentId,
        Long floorAreaId,
        String sourceRecordType,
        String sourceRecordId,
        Instant handledAt) {

    /** Khẩn cấp chưa xác nhận: đặt trên cùng (FR-033). */
    public boolean urgentUnacknowledged() {
        return level == NotificationLevel.URGENT && acknowledgedAt == null;
    }
}
