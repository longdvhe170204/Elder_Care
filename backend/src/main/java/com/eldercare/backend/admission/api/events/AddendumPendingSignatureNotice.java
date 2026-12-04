package com.eldercare.backend.admission.api.events;

import com.eldercare.backend.common.notification.HasNotificationRequests;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.SourceRecord;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Quản lý viện duyệt yêu cầu thay đổi lưu trú, phụ lục ở Chờ ký (BF-08 bước 3, 3a; Q-420, Q-422): báo mọi người đại diện
 * hiện tại rằng yêu cầu đã duyệt và phụ lục cần chữ ký mới có hiệu lực, Hành chính sẽ liên hệ hẹn ký. Mức Nhẹ, không kèm
 * giá. Nguồn là yêu cầu thay đổi lưu trú để app người thân mở lịch sử đề nghị (004 M3).
 */
public record AddendumPendingSignatureNotice(
        long requestId, long addendumId, long residentId, Set<String> changeTypes, LocalDate effectiveDate, Instant at)
        implements HasNotificationRequests {

    @Override
    public List<NotificationRequest> notificationRequests() {
        String text = "Yêu cầu thay đổi " + RepresentativeNotices.changes(changeTypes)
                + " đã được viện duyệt, dự kiến hiệu lực từ " + RepresentativeNotices.day(effectiveDate)
                + ". Phụ lục hợp đồng cần chữ ký của người đại diện mới có hiệu lực; Hành chính sẽ liên hệ hẹn ngày ký.";
        return List.of(RepresentativeNotices.of(
                "ADDENDUM_PENDING_SIGNATURE",
                new SourceRecord("M02.RESIDENCY_CHANGE", String.valueOf(requestId)),
                "ADDENDUM_PENDING_SIGNATURE:" + addendumId,
                residentId,
                "Yêu cầu điều chỉnh hợp đồng đã được duyệt",
                text,
                at));
    }
}
