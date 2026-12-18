package com.eldercare.backend.notification.scheduling;

import com.eldercare.backend.common.scheduling.ScheduledJob;
import com.eldercare.backend.notification.internal.delivery.service.NotificationStreams;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Nhịp giữ kết nối của luồng thông báo SSE (009 research B-05): 25 giây một lần gửi dòng chú thích tới mọi luồng đang mở
 * để phát hiện luồng trình duyệt đã đóng và để nginx ({@code proxy_read_timeout} mặc định 60 giây) không cắt luồng im
 * lặng. Chu kỳ là thông số vận hành, không phải CFG. Luồng nằm trong bộ nhớ của từng máy chủ nên job chạy trên mọi
 * máy, không dùng khóa ShedLock; không giữ transaction hay kết nối DB. Profile test tắt lịch, test gọi
 * {@link #runNow()}.
 */
@Component
public class NotificationStreamHeartbeatJob implements ScheduledJob {

    static final String NAME = "NOTIFICATION_STREAM_HEARTBEAT";

    private final NotificationStreams streams;

    public NotificationStreamHeartbeatJob(NotificationStreams streams) {
        this.streams = streams;
    }

    @Scheduled(
            fixedDelayString = "${eldercare.jobs.notification-stream-heartbeat.delay-ms:25000}",
            initialDelayString = "${eldercare.jobs.notification-stream-heartbeat.delay-ms:25000}")
    public void scheduled() {
        streams.heartbeat();
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void runNow() {
        streams.heartbeat();
    }
}
