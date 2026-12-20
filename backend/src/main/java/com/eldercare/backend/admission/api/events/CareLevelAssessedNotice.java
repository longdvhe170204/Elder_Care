package com.eldercare.backend.admission.api.events;

import com.eldercare.backend.common.notification.HasNotificationRequests;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.SourceRecord;
import com.eldercare.backend.resident.api.dto.CareLevel;
import java.time.Instant;
import java.util.List;

/**
 * Bác sĩ xác nhận lần đánh giá lại (Q-564, D chốt 2026-12-19): báo người đại diện và Hành chính, mức Nhẹ. {@code
 * REQUEST_MATCHED}: trùng mức gia đình đề nghị, Hành chính hoàn thiện. {@code REQUEST_DIFFERENT}: khác mức đề nghị, gia
 * đình chọn tiếp tục hoặc hủy (Bác sĩ trao đổi với gia đình ngoài hệ thống). {@code CONTRACT_DIFFERENT}: không có đề nghị
 * nào, mức đánh giá khác mức hợp đồng; muốn đổi thì gia đình gửi đề nghị hoặc Hành chính lập tại viện.
 */
public record CareLevelAssessedNotice(
        Long requestId,
        long residentId,
        long assessmentId,
        Kind kind,
        CareLevel assessed,
        CareLevel compared,
        Instant at)
        implements HasNotificationRequests {

    public enum Kind {
        REQUEST_MATCHED,
        REQUEST_DIFFERENT,
        CONTRACT_DIFFERENT
    }

    @Override
    public List<NotificationRequest> notificationRequests() {
        String text = switch (kind) {
            case REQUEST_MATCHED ->
                "Bác sĩ đã đánh giá lại: mức " + assessed.label()
                        + ", đúng mức gia đình đề nghị. Hành chính hoàn thiện yêu cầu rồi gửi duyệt.";
            case REQUEST_DIFFERENT ->
                "Bác sĩ đã đánh giá lại: mức " + assessed.label() + ", khác mức gia đình đề nghị (" + compared.label()
                        + "). Gia đình chọn tiếp tục với mức đã đề nghị hoặc hủy yêu cầu.";
            case CONTRACT_DIFFERENT ->
                "Bác sĩ đánh giá lại: mức " + assessed.label() + ", khác mức trong hợp đồng (" + compared.label()
                        + "). Muốn đổi mức, gia đình gửi đề nghị hoặc liên hệ Hành chính.";
        };
        String title = "Kết quả Bác sĩ đánh giá mức chăm sóc";
        SourceRecord source = requestId != null
                ? new SourceRecord("M02.RESIDENCY_CHANGE", String.valueOf(requestId))
                : new SourceRecord("M01.ASSESSMENT", String.valueOf(assessmentId));
        String key = "CARE_LEVEL_ASSESSED:" + assessmentId + ":" + (requestId == null ? "" : requestId) + ":";
        return List.of(
                RepresentativeNotices.of("CARE_LEVEL_ASSESSED", source, key + "FAMILY", residentId, title, text, at),
                Notices.of(
                        "CARE_LEVEL_ASSESSED",
                        source,
                        key + "OFFICE",
                        NotificationLevel.LOW,
                        residentId,
                        Notices.OFFICE,
                        title,
                        text,
                        at));
    }
}
