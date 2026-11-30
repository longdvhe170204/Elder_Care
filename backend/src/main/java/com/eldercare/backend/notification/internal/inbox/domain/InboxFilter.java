package com.eldercare.backend.notification.internal.inbox.domain;

import com.eldercare.backend.common.notification.NotificationLevel;

/** Bộ lọc của {@code GET /me/notifications}. */
/** {@code open}: chỉ thông báo chưa được nguồn báo đã xử lý (góp ý demo BF-10). */
public record InboxFilter(NotificationLevel level, Boolean unread, String eventType, Long residentId, Boolean open) {}
