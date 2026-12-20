package com.eldercare.backend.administration.approval.api.events;

import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.HasNotificationRequests;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.RecipientGroup;
import java.time.Instant;
import java.util.List;

/**
 * Báo Hành chính: yêu cầu Đã duyệt gặp lỗi kỹ thuật khi áp dụng nhiều lần liên tiếp (D chốt 2026-12-20, Q-569). Yêu cầu giữ
 * Đã duyệt và được thử lại; người dùng không tự sửa được nên cần báo kỹ thuật kèm mã yêu cầu.
 */
public record RequestApplyErrorReported(ApprovalRequestView request, int attempts, Instant at)
        implements HasNotificationRequests {

    @Override
    public List<NotificationRequest> notificationRequests() {
        return List.of(Notices.of(
                request,
                "REQUEST_APPLY_ERROR",
                List.of(new RecipientGroup.FacilityRole(Role.OFFICE_STAFF)),
                "Yêu cầu " + request.displayCode() + " đã duyệt nhưng áp dụng lỗi " + attempts
                        + " lần liên tiếp. Hệ thống vẫn thử lại; hãy báo bộ phận kỹ thuật kèm mã yêu cầu.",
                at));
    }
}
