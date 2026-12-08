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
 * Lần dùng thuốc khi cần ngoài hướng dẫn mà không ghi Bác sĩ đồng ý (Q-506): đơn có dấu "Cần Bác sĩ đồng ý" hoặc chỉ số
 * không đạt điều kiện gia đình đã ghi. Không chặn lần dùng; báo Bác sĩ trực xem lại.
 */
public record PrnOutsideGuidance(
        long prnAdministrationId,
        long residentId,
        String medicationName,
        String reason, // ORDER_REQUIRES | CONDITION_NOT_MET | BOTH
        String measurements,
        Instant occurredAt)
        implements HasNotificationRequests {

    @Override
    public List<NotificationRequest> notificationRequests() {
        String why = "ORDER_REQUIRES".equals(reason)
                ? "Đơn ghi cần Bác sĩ đồng ý trước mỗi lần dùng."
                : "Chỉ số không đạt điều kiện dùng gia đình đã ghi"
                        + (measurements == null ? "." : " (" + measurements + ").");
        return List.of(new NotificationRequest(
                "M07",
                "PRN_OUTSIDE_GUIDANCE",
                SourceGroup.MEDICATION,
                new SourceRecord("M07.PRN_ADMINISTRATION", String.valueOf(prnAdministrationId)),
                "PRN_OUTSIDE_GUIDANCE:" + prnAdministrationId,
                Optional.of(NotificationLevel.MEDIUM),
                Optional.of(residentId),
                Optional.empty(),
                List.of(new RecipientGroup.OnDutyDoctor(new Substitution.Default())),
                List.of(new ContentPart(
                        InformationType.HEALTH,
                        "Đã dùng " + medicationName + " khi chưa ghi Bác sĩ đồng ý. " + why
                                + " Đề nghị Bác sĩ xem lại.")),
                Optional.empty(),
                Optional.of("Thuốc dùng khi cần: cần Bác sĩ xem lại"),
                Optional.empty(),
                false,
                occurredAt,
                Map.of("prnAdministrationId", prnAdministrationId),
                false,
                Optional.of(InformationSubject.ABOUT_RESIDENT),
                Optional.empty()));
    }
}
