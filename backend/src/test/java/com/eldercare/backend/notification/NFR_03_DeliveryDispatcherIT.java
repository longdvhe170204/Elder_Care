package com.eldercare.backend.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.notification.api.dto.RecipientType;
import com.eldercare.backend.notification.internal.delivery.persistence.DeliveryStore;
import com.eldercare.backend.notification.internal.delivery.service.DeliveryDispatcher;
import com.eldercare.backend.notification.internal.domain.NewNotification;
import com.eldercare.backend.notification.internal.persistence.NotificationStore;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

/**
 * FR-017, FR-018, NFR-03, research B-03, B-05 (009 T008): lần gửi chạy song song sau commit; mỗi kết quả một dòng;
 * kênh trong ứng dụng là đã gửi khi thông báo vào hộp, đồng thời đẩy FCM tới mọi thiết bị còn hiệu lực; token lỗi bị vô
 * hiệu; Khẩn cấp có hàng riêng, không chờ sau thông báo thường đang dồn.
 */
@Import(NFR_03_DeliveryDispatcherIT.PushConfig.class)
class NFR_03_DeliveryDispatcherIT extends M13IntegrationTestBase {

    @TestConfiguration
    static class PushConfig {
        @Bean
        @Primary
        FakePushGateway fakePushGateway() {
            return new FakePushGateway();
        }
    }

    private static final AtomicLong ACCOUNTS = new AtomicLong(900_000 + System.nanoTime() % 1000 * 100);

    @Autowired
    FakePushGateway push;

    @Autowired
    DeliveryDispatcher dispatcher;

    @Autowired
    NotificationStore notifications;

    @Autowired
    DeliveryStore deliveries;

    @AfterEach
    void reset() {
        push.release.countDown();
        push.reset();
    }

    private long requestId(NotificationLevel level) {
        String key = UUID.randomUUID().toString();
        jdbc.update(
                "INSERT INTO notification_request (source_module, event_type, source_record_type, source_record_id,"
                        + " event_key, level, title, received_at, intake_result, contents, recipient_groups) VALUES ('M05',"
                        + " 'TEST', 'M05.INCIDENT',"
                        + " ?, ?, ?, 'Sự cố mới', UTC_TIMESTAMP(6), 'VALID', JSON_ARRAY(), JSON_ARRAY())",
                key,
                key,
                level.name());
        return jdbc.queryForObject("SELECT id FROM notification_request WHERE event_key = ?", Long.class, key);
    }

    /** Thông báo trong ứng dụng cho một tài khoản có các token đã cho; trả id lần gửi. */
    private long inAppNotification(NotificationLevel level, String... tokens) {
        long account = ACCOUNTS.incrementAndGet();
        for (String token : tokens) {
            jdbc.update(
                    "INSERT INTO simple_record (kind, module, entity_type, entity_id, status, content, created_at, created_by)"
                            + " VALUES ('M13.PUSH_DEVICE', 'M13', 'M15.ACCOUNT', ?, 'ACTIVE',"
                            + " JSON_OBJECT('deviceId', ?, 'app', 'STAFF_APP', 'fcmToken', ?), UTC_TIMESTAMP(6), ?)",
                    account,
                    UUID.randomUUID().toString(),
                    token,
                    account);
        }
        long[] attempt = new long[1];
        tx.executeWithoutResult(s -> {
            long id = notifications.insert(new NewNotification(
                    requestId(level),
                    RecipientType.STAFF,
                    account,
                    account,
                    List.of("TEST"),
                    Set.of(),
                    false,
                    level,
                    Instant.now(),
                    null));
            notifications.markSent(id, Instant.now());
            attempt[0] = notifications.planAttempt(id, "IN_APP", null, Instant.now());
        });
        return attempt[0];
    }

    private String result(long attemptId) {
        List<String> r = jdbc.queryForList(
                "SELECT m13_result FROM record_event WHERE kind = 'M13.DELIVERY_RESULT' AND entity_id = ?",
                String.class,
                attemptId);
        return r.isEmpty() ? null : r.getFirst();
    }

    private String status(long attemptId) {
        return jdbc.queryForObject(
                "SELECT n.status FROM notification n JOIN record_event a ON a.entity_id = n.id WHERE a.id = ?"
                        + " AND a.kind = 'M13.DELIVERY_ATTEMPT'",
                String.class,
                attemptId);
    }

    @Test
    void FR_018_inApp_isSent_andPushedToEveryValidDevice_invalidTokenIsDisabled() {
        String good = "tok-" + UUID.randomUUID();
        String bad = "tok-" + UUID.randomUUID();
        push.invalid.add(bad);
        long attempt = inAppNotification(NotificationLevel.MEDIUM, good, bad);

        dispatcher.dispatch(List.of(attempt));

        await().atMost(Duration.ofSeconds(10)).until(() -> result(attempt) != null);
        assertThat(result(attempt)).isEqualTo("SENT");
        assertThat(status(attempt)).isEqualTo("SENT");
        assertThat(push.pushesTo(good)).hasSize(1);
        assertThat(push.pushesTo(good).getFirst().message().title()).isEqualTo("Sự cố mới");
        await().atMost(Duration.ofSeconds(5))
                .until(() -> jdbc.queryForObject(
                                "SELECT COUNT(*) FROM simple_record WHERE kind = 'M13.PUSH_DEVICE'"
                                        + " AND content->>'$.fcmToken' = ? AND status = 'INVALIDATED'",
                                Integer.class,
                                bad)
                        == 1);
    }

    /** Máy đổi tài khoản (FR-014a): token đăng ký cho tài khoản mới thì tài khoản trước trên máy đó không còn nhận đẩy. */
    @Test
    void FR_016_tokenRegisteredForAnotherAccount_isNoLongerPushedToPreviousAccount() {
        long previous = ACCOUNTS.incrementAndGet();
        long next = ACCOUNTS.incrementAndGet();
        String token = "tok-" + UUID.randomUUID();
        String device = UUID.randomUUID().toString();

        deliveries.registerToken(previous, device, "STAFF_APP", token, Instant.now());
        deliveries.registerToken(next, device, "RESIDENT_APP", token, Instant.now());

        assertThat(deliveries.activeTokens(previous)).isEmpty();
        assertThat(deliveries.activeTokens(next)).containsExactly(token);
    }
}
