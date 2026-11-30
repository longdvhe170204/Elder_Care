package com.eldercare.backend.resident.internal.wish.service;

import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.events.MissingEndOfLifeWishReminder;
import com.eldercare.backend.resident.internal.domain.DueReminder;
import com.eldercare.backend.resident.internal.persistence.PeriodicReminderStore;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Nhắc thiếu phiếu nguyện vọng cuối đời (001 T069; research H-12; FR-023d): mỗi CFG-M01-06 kể từ lúc Hoàn tất tiếp nhận
 * thiếu phiếu, cho tới khi có phiếu Hiệu lực hoặc hồ sơ sang trạng thái cuối (FR-023f). Chỉ phát sự kiện và ghi bảng kỹ
 * thuật {@code reminder_marker}, không tạo bản ghi nghiệp vụ (000 FR-010a). Q-468 (2026-11-30) bỏ nhắc xem lại nhận định
 * và bỏ việc coi bản Nháp tự khai là đã có phiếu. Phiếu nguyện vọng khi điều trị không có nhắc (FR-023l).
 */
@Service
public class WishReminderService {

    static final String MISSING = "MISSING_END_OF_LIFE_WISH";

    private final PeriodicReminderStore reminders;
    private final ParameterApi parameters;
    private final ApplicationEventPublisher events;
    private final BusinessTime time;

    WishReminderService(
            PeriodicReminderStore reminders,
            ParameterApi parameters,
            ApplicationEventPublisher events,
            BusinessTime time) {
        this.reminders = reminders;
        this.parameters = parameters;
        this.events = events;
        this.time = time;
    }

    /** Bắt đầu nhắc thiếu phiếu cho hồ sơ; gọi lại không thêm dòng (khóa chính chống lặp). */
    @Transactional
    public void startReminding(long residentId) {
        reminders.start(MISSING, residentId, 0);
    }

    /** Số lần nhắc thiếu phiếu phát trong lần chạy này. */
    @Transactional
    public int runMissing() {
        Duration period = parameters.read(ParameterCode.CFG_M01_06).asDuration();
        Instant now = time.now();
        List<DueReminder> due = reminders.dueWithoutActive(
                MISSING, "(SELECT resident_id, status FROM wish WHERE kind = 'END_OF_LIFE')", now.minus(period));
        for (DueReminder row : due) {
            int number = row.reminderCount() + 1;
            reminders.markReminded(MISSING, row.residentId(), 0, number);
            events.publishEvent(new MissingEndOfLifeWishReminder(row.residentId(), number, now));
        }
        return due.size();
    }
}
