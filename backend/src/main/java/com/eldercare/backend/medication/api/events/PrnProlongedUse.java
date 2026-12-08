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
 * Thuốc dùng khi cần vượt hướng dẫn của gia đình (Q-504): dùng cùng một đơn liên tiếp từ CFG-M07-13 ngày, hoặc có lần ghi
 * vượt giới hạn (ghi theo báo lại). Viện không khám chữa bệnh nên báo Bác sĩ trực và người thân, đề nghị đưa đi khám ở cơ sở
 * bên ngoài. Mỗi đơn báo tối đa một lần mỗi ngày (khóa sự kiện theo ngày).
 */
public record PrnProlongedUse(
        long prescriptionId,
        long residentId,
        String medicationName,
        String cause, // CONSECUTIVE_DAYS | EXCEEDED_LIMIT
        long days,
        String dayKey,
        Instant occurredAt)
        implements HasNotificationRequests {

    @Override
    public List<NotificationRequest> notificationRequests() {
        String what = "EXCEEDED_LIMIT".equals(cause)
                ? "Có lần dùng " + medicationName + " vượt giới hạn gia đình đã hướng dẫn."
                : "Đã dùng " + medicationName + " liên tiếp " + days + " ngày.";
        return List.of(new NotificationRequest(
                "M07",
                "PRN_PROLONGED_USE",
                SourceGroup.MEDICATION,
                new SourceRecord("M07.PRESCRIPTION", String.valueOf(prescriptionId)),
                "PRN_PROLONGED_USE:" + prescriptionId + ":" + cause + ":" + dayKey,
                Optional.of(NotificationLevel.MEDIUM),
                Optional.of(residentId),
                Optional.empty(),
                List.of(
                        new RecipientGroup.OnDutyDoctor(new Substitution.Default()),
                        new RecipientGroup.PrimaryContact(residentId),
                        new RecipientGroup.Representative(residentId)),
                List.of(new ContentPart(
                        InformationType.HEALTH, what + " Đề nghị đưa người cao tuổi đi khám ở cơ sở y tế bên ngoài.")),
                Optional.empty(),
                Optional.of("Thuốc dùng khi cần: đề nghị đi khám"),
                Optional.empty(),
                false,
                occurredAt,
                Map.of("prescriptionId", prescriptionId),
                false,
                Optional.of(InformationSubject.ABOUT_RESIDENT),
                Optional.empty()));
    }
}
