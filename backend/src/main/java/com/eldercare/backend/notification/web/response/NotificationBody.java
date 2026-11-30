package com.eldercare.backend.notification.web.response;

import com.eldercare.backend.common.notification.InformationType;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.notification.api.dto.AcknowledgementMethod;
import com.eldercare.backend.notification.api.dto.NotificationStatus;
import com.eldercare.backend.notification.internal.inbox.service.InboxService.Opened;
import java.time.Instant;
import java.util.List;

/**
 * Thông báo trong hộp theo schema {@code Notification} của contracts/api-009.yaml: nội dung theo quyền hiện hành, phần bị
 * bỏ liệt kê ở {@code hiddenParts} (FR-034). {@code sourceRecord.canOpen} theo module nguồn ({@code SourceRecordAccess});
 * "Xác nhận và tiếp nhận" làm ở US1.
 */
public record NotificationBody(
        long id,
        NotificationLevel level,
        String eventType,
        String title,
        List<Part> content,
        List<String> hiddenParts,
        boolean identityOnly,
        NotificationStatus status,
        Instant sentAt,
        Instant viewedAt,
        Instant acknowledgedAt,
        AcknowledgementMethod acknowledgementMethod,
        Source sourceRecord,
        boolean canAcknowledgeAndTakeCharge,
        Instant handledAt) {

    public record Part(InformationType informationType, String content) {}

    public record Source(String type, String id, boolean canOpen) {}

    public static NotificationBody of(Opened o, boolean canAcknowledgeAndTakeCharge, boolean canOpenSource) {
        var r = o.row();
        return new NotificationBody(
                r.id(),
                r.level(),
                r.eventType(),
                r.title(),
                o.content().stream().map(p -> new Part(p.type(), p.content())).toList(),
                o.hiddenParts().stream().map(Enum::name).toList(),
                r.identityOnly(),
                r.status(),
                r.sentAt(),
                r.viewedAt(),
                r.acknowledgedAt(),
                r.acknowledgementMethod(),
                new Source(r.sourceRecordType(), r.sourceRecordId(), canOpenSource),
                canAcknowledgeAndTakeCharge,
                r.handledAt());
    }
}
