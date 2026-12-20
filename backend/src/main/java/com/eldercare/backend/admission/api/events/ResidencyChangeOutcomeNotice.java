package com.eldercare.backend.admission.api.events;

import com.eldercare.backend.common.notification.ContentPart;
import com.eldercare.backend.common.notification.HasNotificationRequests;
import com.eldercare.backend.common.notification.InformationType;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.common.notification.SourceGroup;
import com.eldercare.backend.common.notification.SourceRecord;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Kết quả yêu cầu thay đổi lưu trú liên quan tới gia đình (FR-043g, Q-422): Từ chối, Áp dụng không thành, Hủy. Báo mọi
 * người đại diện hiện tại, mức Nhẹ, nội dung loại thay đổi, không kèm giá. Từ chối, Hủy còn báo người lập (nhân viên) và
 * Hành chính, Từ chối kèm ý kiến của người duyệt (Q-568).
 */
public record ResidencyChangeOutcomeNotice(
        long requestId,
        long residentId,
        Outcome outcome,
        Set<String> changeTypes,
        Long requesterStaffId,
        String reason,
        Instant at)
        implements HasNotificationRequests {

    public enum Outcome {
        REJECTED,
        APPLY_FAILED,
        CANCELLED
    }

    @Override
    public List<NotificationRequest> notificationRequests() {
        String what = "Yêu cầu thay đổi " + RepresentativeNotices.changes(changeTypes);
        String text = switch (outcome) {
            case REJECTED -> what + " không được viện duyệt.";
            case APPLY_FAILED -> what + " không áp dụng được vì điều kiện không còn đáp ứng.";
            case CANCELLED -> what + " đã bị hủy.";
        };
        NotificationRequest representatives = RepresentativeNotices.of(
                "RESIDENCY_CHANGE_OUTCOME",
                new SourceRecord("M02.RESIDENCY_CHANGE", String.valueOf(requestId)),
                "RESIDENCY_CHANGE_OUTCOME:" + requestId + ":" + outcome,
                residentId,
                "Kết quả yêu cầu điều chỉnh hợp đồng",
                text,
                at);
        if (outcome == Outcome.APPLY_FAILED) {
            return List.of(representatives);
        }
        return List.of(representatives, staffNotice());
    }

    /** Q-568: người lập (nhân viên) và Hành chính biết yêu cầu bị từ chối hoặc bị hủy. */
    private NotificationRequest staffNotice() {
        List<RecipientGroup> recipients = new ArrayList<>(List.of(Notices.OFFICE));
        if (requesterStaffId != null) {
            recipients.add(new RecipientGroup.Staff(requesterStaffId, "REQUESTER"));
        }
        String title = outcome == Outcome.REJECTED
                ? "Yêu cầu điều chỉnh hợp đồng bị từ chối"
                : "Yêu cầu điều chỉnh hợp đồng đã bị hủy";
        String text = reason == null || reason.isBlank() ? title + "." : title + ": " + reason;
        return new NotificationRequest(
                "M02",
                "RESIDENCY_CHANGE_OUTCOME_STAFF",
                SourceGroup.OTHER,
                new SourceRecord("M02.RESIDENCY_CHANGE", String.valueOf(requestId)),
                "RESIDENCY_CHANGE_OUTCOME_STAFF:" + requestId + ":" + outcome,
                Optional.of(NotificationLevel.LOW),
                Optional.of(residentId),
                Optional.empty(),
                recipients,
                List.of(new ContentPart(InformationType.GENERAL, text)),
                Optional.of(text),
                Optional.of(title),
                Optional.empty(),
                false,
                at,
                Map.of(),
                false,
                Optional.empty(),
                Optional.empty());
    }
}
