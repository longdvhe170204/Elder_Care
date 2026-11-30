package com.eldercare.backend.medication.api.events;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.ContentPart;
import com.eldercare.backend.common.notification.HasNotificationRequests;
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
 * Thuốc gia đình gửi vừa tiếp nhận (trạng thái {@code Chờ đối chiếu}, mục 11.4): báo Bác sĩ xem xét đơn nguồn gia
 * đình gửi, xác nhận sử dụng hoặc giữ hộ.
 */
public record FamilyMedicationBatchReceived(
        long batchId,
        long residentId,
        String medicationName,
        String concentration,
        boolean hasPrescription,
        long receivedBy,
        Instant receivedAt)
        implements HasNotificationRequests {

    @Override
    public List<NotificationRequest> notificationRequests() {
        String drug = concentration != null && !concentration.isBlank()
                ? medicationName + " " + concentration
                : medicationName;
        String detail = hasPrescription
                ? "Thuốc gia đình gửi mới tiếp nhận (có toa/đơn kèm theo); cần bác sĩ xem xét kê đơn hoặc xác nhận sử dụng."
                : "Thuốc gia đình gửi mới tiếp nhận; cần bác sĩ xem xét giữ hộ hoặc xác nhận sử dụng.";
        return List.of(new NotificationRequest(
                "M07",
                "FAMILY_MEDICATION_RECEIVED",
                SourceGroup.MEDICATION,
                new SourceRecord("M07.FAMILY_MEDICATION_BATCH", String.valueOf(batchId)),
                "FAMILY_MEDICATION_RECEIVED:" + batchId,
                Optional.of(NotificationLevel.MEDIUM),
                Optional.of(residentId),
                Optional.empty(),
                List.of(new RecipientGroup.FacilityRole(Role.DOCTOR)),
                List.of(
                        new ContentPart(InformationType.GENERAL, detail),
                        new ContentPart(InformationType.HEALTH, "Thuốc: " + drug)),
                Optional.of("Thuốc gia đình gửi chờ đối chiếu"),
                Optional.of("Thuốc gia đình gửi chờ đối chiếu"),
                Optional.of(receivedBy),
                false,
                receivedAt,
                Map.of("batchId", batchId, "hasPrescription", hasPrescription),
                false,
                Optional.empty(),
                Optional.empty()));
    }
}
