package com.eldercare.backend.medication.api.events;

import com.eldercare.backend.common.notification.ContentPart;
import com.eldercare.backend.common.notification.HasNotificationRequests;
import com.eldercare.backend.common.notification.InformationType;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.common.notification.SourceGroup;
import com.eldercare.backend.common.notification.SourceRecord;
import com.eldercare.backend.common.notification.Substitution;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Lô thuốc gia đình gửi còn trong viện sắp tới ngày hạn dùng (Q-560, D chốt 2026-12-18): nhắc Điều dưỡng phụ trách một
 * lần, trước CFG-M07-04 ngày (như đơn sắp hết hạn, FR-017), để báo gia đình gửi thuốc mới hoặc hoàn trả, hủy khi qua hạn.
 */
public record FamilyMedicationBatchExpiring(
        long batchId, long residentId, String medicationName, LocalDate expiryDate, Instant occurredAt)
        implements HasNotificationRequests {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public List<NotificationRequest> notificationRequests() {
        return List.of(new NotificationRequest(
                "M07",
                "FAMILY_MEDICATION_BATCH_EXPIRING",
                SourceGroup.MEDICATION,
                new SourceRecord("M07.FAMILY_MEDICATION_BATCH", String.valueOf(batchId)),
                "FAMILY_MEDICATION_BATCH_EXPIRING:" + batchId,
                Optional.of(NotificationLevel.LOW),
                Optional.of(residentId),
                Optional.empty(),
                List.of(new RecipientGroup.AssignedNurse(residentId, new Substitution.Default())),
                List.of(new ContentPart(
                        InformationType.HEALTH,
                        "Thuốc gia đình gửi " + medicationName + " hết hạn dùng ngày " + DATE.format(expiryDate)
                                + ": báo gia đình gửi thuốc mới; qua hạn thì hoàn trả hoặc hủy.")),
                Optional.of("Thuốc gia đình gửi sắp hết hạn dùng"),
                Optional.of("Thuốc gia đình gửi sắp hết hạn dùng"),
                Optional.empty(),
                false,
                occurredAt,
                Map.of("batchId", batchId),
                false,
                Optional.empty(),
                Optional.empty()));
    }
}
