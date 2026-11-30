package com.eldercare.backend.common.notification;

import java.time.Instant;
import java.util.Set;

/**
 * Module nguồn báo việc của một bản ghi nguồn đã xử lý xong (góp ý demo BF-10, 2026-11-27, chủ dự án duyệt): 009 đánh dấu
 * "đã xử lý" các thông báo cùng nguồn thuộc {@code eventTypes}, không tính chúng vào số chưa xem và bỏ khỏi lọc cần xử lý.
 * Thông báo vẫn còn trong hộp (không thu hồi, FR-036). Phát trong transaction của lệnh làm xong việc.
 *
 * @param eventTypes loại sự kiện thông báo cần đánh dấu (thông báo kết quả cùng nguồn không thuộc nhóm này)
 */
public record NotificationSourceHandled(String sourceType, String sourceId, Set<String> eventTypes, Instant at) {

    public NotificationSourceHandled {
        eventTypes = Set.copyOf(eventTypes);
    }
}
