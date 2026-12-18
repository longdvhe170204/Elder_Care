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
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Thuốc gia đình gửi có mục kiểm tra tiếp nhận Không đạt (BF-07 bước 2; Q-553, D chốt 2026-12-18): lô không dùng được
 * (chỉ giữ hộ, hoàn trả hoặc hủy), báo người liên hệ chính và người đại diện mức Trung bình để gia đình gửi thuốc khác.
 * Phần "chung" là việc cần làm, phần "sức khỏe" là tên thuốc (như {@link FamilyMedicationRunningLow}).
 */
public record FamilyMedicationIntakeFailed(
        long batchId, long residentId, String medicationName, long receivedBy, Instant receivedAt)
        implements HasNotificationRequests {

    @Override
    public List<NotificationRequest> notificationRequests() {
        return List.of(new NotificationRequest(
                "M07",
                "FAMILY_MEDICATION_INTAKE_FAILED",
                SourceGroup.MEDICATION,
                new SourceRecord("M07.FAMILY_MEDICATION_BATCH", String.valueOf(batchId)),
                "FAMILY_MEDICATION_INTAKE_FAILED:" + batchId,
                Optional.of(NotificationLevel.MEDIUM),
                Optional.of(residentId),
                Optional.empty(),
                List.of(new RecipientGroup.PrimaryContact(residentId), new RecipientGroup.Representative(residentId)),
                List.of(
                        new ContentPart(
                                InformationType.GENERAL,
                                "Thuốc gia đình gửi không đạt kiểm tra tiếp nhận nên viện chưa dùng được, đề nghị gia"
                                        + " đình liên hệ viện để gửi thuốc khác."),
                        new ContentPart(InformationType.HEALTH, "Thuốc: " + medicationName)),
                Optional.empty(),
                Optional.of("Thuốc gia đình gửi không đạt kiểm tra"),
                Optional.of(receivedBy),
                false,
                receivedAt,
                Map.of("batchId", batchId),
                false,
                Optional.of(InformationSubject.ABOUT_FAMILY_MATTER),
                Optional.empty()));
    }
}
