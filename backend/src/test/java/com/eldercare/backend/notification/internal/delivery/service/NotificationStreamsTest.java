package com.eldercare.backend.notification.internal.delivery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.eldercare.backend.notification.scheduling.NotificationStreamHeartbeatJob;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter.SseEventBuilder;

/** Nhịp giữ kết nối của luồng SSE (research B-05): luồng gửi lỗi bị bỏ khỏi bộ nhớ, luồng còn sống được giữ. */
class NotificationStreamsTest {

    @Test
    void heartbeat_dropsEmitterWhoseSendFails_andKeepsHealthyOne() throws Exception {
        NotificationStreams streams = new NotificationStreams();
        try (MockedConstruction<SseEmitter> emitters = mockConstruction(SseEmitter.class, (mock, context) -> {
            // Lần gửi đầu là dòng "open" lúc mở; luồng đầu hỏng ở nhịp giữ kết nối, luồng sau thì không
            if (context.getCount() == 1) {
                doNothing().doThrow(new IOException("Broken pipe")).when(mock).send(any(SseEventBuilder.class));
            } else {
                doNothing().when(mock).send(any(SseEventBuilder.class));
            }
        })) {
            streams.open(1L);
            streams.open(2L);
            assertThat(streams.openCount()).isEqualTo(2);

            streams.heartbeat();
            assertThat(streams.openCount()).as("luồng gửi lỗi bị bỏ").isEqualTo(1);

            streams.heartbeat();
            assertThat(streams.openCount()).isEqualTo(1);
            verify(emitters.constructed().get(1), times(3)).send(any(SseEventBuilder.class));
        }
    }

    @Test
    void heartbeat_dropsEmitterThatIsAlreadyCompleted() throws Exception {
        NotificationStreams streams = new NotificationStreams();
        try (MockedConstruction<SseEmitter> emitters = mockConstruction(SseEmitter.class, (mock, context) -> {
            doNothing()
                    .doThrow(new IllegalStateException("ResponseBodyEmitter has already completed"))
                    .when(mock)
                    .send(any(SseEventBuilder.class));
        })) {
            streams.open(1L);

            streams.heartbeat();

            assertThat(streams.openCount()).isZero();
        }
    }

    @Test
    void heartbeatJob_runNow_sendsHeartbeat() throws Exception {
        NotificationStreams streams = new NotificationStreams();
        try (MockedConstruction<SseEmitter> emitters = mockConstruction(
                SseEmitter.class, (mock, context) -> doNothing().when(mock).send(any(SseEventBuilder.class)))) {
            streams.open(1L);

            new NotificationStreamHeartbeatJob(streams).runNow();

            verify(emitters.constructed().get(0), times(2)).send(any(SseEventBuilder.class));
        }
    }
}
