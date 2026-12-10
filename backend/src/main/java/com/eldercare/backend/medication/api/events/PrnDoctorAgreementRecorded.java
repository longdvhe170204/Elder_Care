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
 * Điều dưỡng ghi lần dùng thuốc khi cần có Bác sĩ đồng ý (Q-512): báo Bác sĩ đó xác nhận lại trên hệ thống rằng lần dùng
 * phù hợp hướng dẫn của gia đình, không thấy chống chỉ định. Không áp khi chính Bác sĩ ghi.
 */
public record PrnDoctorAgreementRecorded(
        long prnAdministrationId,
        long residentId,
        long doctorStaffId,
        String medicationName,
        String reason,
        long recordedBy,
        Instant recordedAt)
        implements HasNotificationRequests {

    @Override
    public List<NotificationRequest> notificationRequests() {
        return List.of(new NotificationRequest(
                "M07",
                "PRN_DOCTOR_AGREEMENT",
                SourceGroup.MEDICATION,
                new SourceRecord("M07.PRN_ADMINISTRATION", String.valueOf(prnAdministrationId)),
                "PRN_DOCTOR_AGREEMENT:" + prnAdministrationId,
                Optional.of(NotificationLevel.MEDIUM),
                Optional.of(residentId),
                Optional.empty(),
                List.of(new RecipientGroup.Staff(doctorStaffId, "PRN_DOCTOR_AGREEMENT")),
                List.of(new ContentPart(
                        InformationType.HEALTH,
                        "Đã cho dùng " + medicationName + " theo đồng ý của Bác sĩ. Lý do: " + reason
                                + ". Đề nghị Bác sĩ xác nhận lại trên hệ thống.")),
                Optional.empty(),
                Optional.of("Xác nhận lần dùng thuốc khi cần"),
                Optional.of(recordedBy),
                false,
                recordedAt,
                Map.of("prnAdministrationId", prnAdministrationId),
                false,
                Optional.of(InformationSubject.ABOUT_RESIDENT),
                Optional.empty()));
    }
}
