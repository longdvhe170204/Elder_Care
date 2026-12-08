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
import com.eldercare.backend.common.notification.Substitution;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Q-504: (RECORDED) viện vừa ghi hướng dẫn dùng thuốc khi cần theo lời gia đình, báo người đại diện mở cổng để xác nhận
 * hoặc báo sai; (DISPUTED) người đại diện báo hướng dẫn ghi sai, báo Điều dưỡng phụ trách và Bác sĩ trực xem lại đơn.
 */
public record PrnGuidanceNotice(
        long prescriptionId, long residentId, String medicationName, String kind, String note, Instant occurredAt)
        implements HasNotificationRequests {

    @Override
    public List<NotificationRequest> notificationRequests() {
        boolean disputed = "DISPUTED".equals(kind);
        List<RecipientGroup> recipients = disputed
                ? List.of(
                        new RecipientGroup.AssignedNurse(residentId, new Substitution.Default()),
                        new RecipientGroup.OnDutyDoctor(new Substitution.Default()))
                : List.of(new RecipientGroup.Representative(residentId));
        String text = disputed
                ? "Người đại diện báo hướng dẫn dùng " + medicationName + " ghi chưa đúng"
                        + (note == null || note.isBlank() ? "" : ": " + note) + ". Đề nghị xem lại đơn."
                : "Viện đã ghi hướng dẫn dùng " + medicationName
                        + " khi cần theo lời gia đình. Đề nghị xác nhận hoặc báo sai trên cổng người thân.";
        return List.of(new NotificationRequest(
                "M07",
                disputed ? "PRN_GUIDANCE_DISPUTED" : "PRN_GUIDANCE_RECORDED",
                SourceGroup.MEDICATION,
                new SourceRecord("M07.PRESCRIPTION", String.valueOf(prescriptionId)),
                "PRN_GUIDANCE_" + kind + ":" + prescriptionId,
                Optional.of(disputed ? NotificationLevel.MEDIUM : NotificationLevel.LOW),
                Optional.of(residentId),
                Optional.empty(),
                recipients,
                List.of(new ContentPart(InformationType.HEALTH, text)),
                Optional.empty(),
                Optional.of(disputed ? "Hướng dẫn thuốc khi cần bị báo sai" : "Xác nhận hướng dẫn dùng thuốc"),
                Optional.empty(),
                false,
                occurredAt,
                Map.of("prescriptionId", prescriptionId),
                false,
                Optional.of(disputed ? InformationSubject.ABOUT_RESIDENT : InformationSubject.ABOUT_FAMILY_MATTER),
                Optional.empty()));
    }
}
