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
 * REQUEST_MATCHED}: trùng mức người đại diện đề nghị, Hành chính hoàn thiện. {@code REQUEST_DIFFERENT}: khác mức đề nghị,
 * Bác sĩ trao đổi với người đại diện và ghi quyết định (giữ mức đề nghị, theo mức Bác sĩ hoặc rút đề nghị). {@code
 * CONTRACT_DIFFERENT}: không có đề nghị nào, mức đánh giá khác mức hợp đồng; muốn đổi thì người đại diện gửi đề nghị hoặc
 * Hành chính lập tại viện. Câu gửi người đại diện viết ngôi "bạn", câu gửi Hành chính ghi việc của viện.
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
                        + ", đúng mức người đại diện đề nghị. Hành chính hoàn thiện yêu cầu rồi gửi duyệt.";
            case REQUEST_DIFFERENT ->
                "Bác sĩ đã đánh giá lại: mức " + assessed.label() + ", khác mức người đại diện đề nghị ("
                        + compared.label()
                        + "). Bác sĩ trao đổi với người đại diện và ghi lại quyết định; Hành chính làm tiếp theo quyết định đó.";
            case CONTRACT_DIFFERENT ->
                "Bác sĩ đánh giá lại: mức " + assessed.label() + ", khác mức trong hợp đồng (" + compared.label()
                        + "). Muốn đổi mức, người đại diện gửi đề nghị hoặc liên hệ Hành chính.";
        };
        String familyText = switch (kind) {
            case REQUEST_MATCHED ->
                "Bác sĩ đã đánh giá lại: mức " + assessed.label()
                        + ", đúng mức bạn đề nghị. Viện sẽ hoàn thiện yêu cầu và gửi duyệt.";
            case REQUEST_DIFFERENT ->
                "Bác sĩ đã đánh giá lại: mức " + assessed.label() + ", khác mức bạn đề nghị (" + compared.label()
                        + "). Bác sĩ sẽ trao đổi với bạn để chốt mức.";
            case CONTRACT_DIFFERENT ->
                "Bác sĩ đã đánh giá lại: mức " + assessed.label() + ", khác mức trong hợp đồng (" + compared.label()
                        + "). Muốn đổi mức, bạn gửi đề nghị trên app hoặc liên hệ Hành chính.";
        };
        String title = "Kết quả Bác sĩ đánh giá mức chăm sóc";
        SourceRecord source = requestId != null
                ? new SourceRecord("M02.RESIDENCY_CHANGE", String.valueOf(requestId))
                : new SourceRecord("M01.ASSESSMENT", String.valueOf(assessmentId));
        String key = "CARE_LEVEL_ASSESSED:" + assessmentId + ":" + (requestId == null ? "" : requestId) + ":";
        return List.of(
                RepresentativeNotices.of(
                        "CARE_LEVEL_ASSESSED", source, key + "FAMILY", residentId, title, familyText, at),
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
