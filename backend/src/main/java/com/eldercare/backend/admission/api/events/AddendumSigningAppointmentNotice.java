package com.eldercare.backend.admission.api.events;

import com.eldercare.backend.common.notification.HasNotificationRequests;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.SourceRecord;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Hành chính hẹn ngày ký phụ lục (Q-559, FR-043m): báo mọi người đại diện hiện tại đến viện ký vào ngày hẹn. Mức Nhẹ;
 * nguồn là yêu cầu thay đổi lưu trú để app người thân mở lịch sử đề nghị. Đổi ngày thì báo lại (khóa chống trùng theo
 * ngày).
 */
public record AddendumSigningAppointmentNotice(
        long requestId, long addendumId, long residentId, int addendumNo, LocalDate date, Instant at)
        implements HasNotificationRequests {

    @Override
    public List<NotificationRequest> notificationRequests() {
        String text =
                "Mời người đại diện đến viện ký phụ lục số %02d của hợp đồng vào ngày %s. Phụ lục có hiệu lực sau khi ký."
                        .formatted(addendumNo, RepresentativeNotices.day(date));
        return List.of(RepresentativeNotices.of(
                "ADDENDUM_SIGNING_APPOINTMENT",
                new SourceRecord("M02.RESIDENCY_CHANGE", String.valueOf(requestId)),
                "ADDENDUM_SIGNING_APPOINTMENT:" + addendumId + ":" + date,
                residentId,
                "Hẹn ngày ký phụ lục hợp đồng",
                text,
                at));
    }
}
