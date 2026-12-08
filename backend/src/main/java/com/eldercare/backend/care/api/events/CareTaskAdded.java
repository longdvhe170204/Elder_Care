package com.eldercare.backend.care.api.events;

import com.eldercare.backend.care.api.dto.*;
import com.eldercare.backend.common.notification.*;
import java.util.*;

/**
 * Chủ dự án 2026-12-08: việc chăm sóc mới được thêm vào ca đã gửi khi Quản lý viện thêm mốc sinh hoạt; báo người phụ
 * trách. Tiêu đề chỉ có tên mốc và giờ, không có thông tin sức khỏe (009 FR-034).
 */
public record CareTaskAdded(long taskId, long floorAreaId, String title, CareEventContext context)
        implements CareNotice {
    @Override
    public NotificationLevel level() {
        return NotificationLevel.MEDIUM;
    }

    @Override
    public List<NotificationRequest> notificationRequests() {
        return List.of(CareEventNotifications.titled(this, level(), context.recipients(), eventKey(), title));
    }
}
