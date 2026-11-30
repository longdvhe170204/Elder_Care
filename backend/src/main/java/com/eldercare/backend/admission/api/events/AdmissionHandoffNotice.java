package com.eldercare.backend.admission.api.events;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.HasNotificationRequests;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.common.notification.SourceRecord;
import com.eldercare.backend.common.notification.Substitution;
import java.time.Instant;
import java.util.List;

/**
 * Q-466 (chủ dự án chốt 2026-11-29; 004 FR-004c): thông báo tới lượt của BF-01, mức Thông thường, một lần, không leo thang,
 * không nhắc lại (việc còn nằm ở "Việc của tôi", 000 FR-073). Nội dung chỉ thông tin chung: không sức khỏe, không số tiền.
 */
public record AdmissionHandoffNotice(Kind kind, long residentId, long subjectId, String residentTitle, Instant at)
        implements HasNotificationRequests {

    public enum Kind {
        /** Lập lượt đăng ký: Bác sĩ trực đánh giá đầu vào; nguồn là hồ sơ người cao tuổi. */
        ASSESSMENT_NEEDED,
        /**
         * Hợp đồng Hiệu lực (Q-482) có yêu cầu cọc: Kế toán thu tiền ban đầu; nguồn là sổ số dư của người cao tuổi vì Kế
         * toán không xem lượt đăng ký (Q-485).
         */
        DEPOSIT_NEEDED,
        /** Đánh giá đầu vào được xác nhận: Hành chính tiếp tục; nguồn là lượt đăng ký. */
        ASSESSMENT_CONFIRMED,
        /** Cọc của hợp đồng đạt: Hành chính tiếp tục; nguồn là lượt đăng ký. */
        DEPOSIT_SATISFIED
    }

    @Override
    public List<NotificationRequest> notificationRequests() {
        String eventType = "ADMISSION_" + kind.name();
        RecipientGroup to = switch (kind) {
            case ASSESSMENT_NEEDED -> new RecipientGroup.OnDutyDoctor(new Substitution.Default());
            case DEPOSIT_NEEDED -> new RecipientGroup.FacilityRole(Role.ACCOUNTANT);
            case ASSESSMENT_CONFIRMED, DEPOSIT_SATISFIED -> Notices.OFFICE;
        };
        SourceRecord source = switch (kind) {
            case ASSESSMENT_NEEDED -> new SourceRecord("M01.RESIDENT", String.valueOf(residentId));
            case DEPOSIT_NEEDED -> new SourceRecord("M11.BALANCE", String.valueOf(residentId));
            case ASSESSMENT_CONFIRMED, DEPOSIT_SATISFIED ->
                new SourceRecord("M02.ADMISSION_APPLICATION", String.valueOf(subjectId));
        };
        String title = switch (kind) {
            case ASSESSMENT_NEEDED -> "Hồ sơ mới cần đánh giá đầu vào";
            case DEPOSIT_NEEDED -> "Hợp đồng chờ thu tiền ban đầu";
            case ASSESSMENT_CONFIRMED -> "Đã có đánh giá đầu vào";
            case DEPOSIT_SATISFIED -> "Đã đủ tiền cọc";
        };
        String text = switch (kind) {
            case ASSESSMENT_NEEDED -> residentTitle + " vừa lập lượt đăng ký tiếp nhận, cần đánh giá đầu vào.";
            case DEPOSIT_NEEDED ->
                "Hợp đồng của " + residentTitle + " đã hoàn tất, cần thu tiền cọc và ứng trước tháng đầu.";
            case ASSESSMENT_CONFIRMED ->
                residentTitle + " đã được xác nhận đánh giá đầu vào; tiếp tục hồ sơ tiếp nhận.";
            case DEPOSIT_SATISFIED -> residentTitle + " đã đủ tiền cọc; tiếp tục hồ sơ tiếp nhận.";
        };
        return List.of(Notices.of(
                eventType,
                source,
                eventType + ":" + subjectId,
                NotificationLevel.LOW,
                residentId,
                to,
                title,
                text,
                at));
    }
}
