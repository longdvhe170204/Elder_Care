package com.eldercare.backend.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doReturn;

import com.eldercare.backend.common.notification.ContentPart;
import com.eldercare.backend.common.notification.FamilyRight;
import com.eldercare.backend.common.notification.InformationSubject;
import com.eldercare.backend.common.notification.InformationType;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.common.notification.SourceGroup;
import com.eldercare.backend.common.notification.SourceRecord;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.time.TestClockControl;
import com.eldercare.backend.notification.api.spi.NotifiableRelationshipView;
import com.eldercare.backend.notification.internal.quiethours.domain.QuietHours;
import com.eldercare.backend.notification.internal.quiethours.service.QuietHoursPolicy;
import com.eldercare.backend.notification.internal.quiethours.service.QuietHoursRelease;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.TestUsers.TestUser;
import com.eldercare.backend.support.fake.administration.FakeM15Config;
import com.eldercare.backend.support.fake.notification.FakeFamilyNotifications;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * 009 US4 (T029, tên logic {@code BR_M13_03_GioYenTinhIT}): thông báo Nhẹ, Trung bình cho người thân trong giờ yên tĩnh
 * CFG-M13-02 được giữ, không có lần gửi nào (FR-022); Khẩn cấp và nhân viên không giữ (FR-022, FR-023); hết giờ yên tĩnh
 * thì xét lại điều kiện rồi gửi theo thứ tự tiếp nhận, hoặc Không gửi kèm lý do (FR-025). Yêu cầu dùng
 * đối tượng thông tin "việc của người thân" để không phụ thuộc bản đồng ý; bản đồng ý, qua đời lúc giải phóng ở
 * {@link FR_014_015_ConsentAndDeathIT}.
 */
@Import(FakeM15Config.class)
class BR_75_QuietHoursIT extends M13IntegrationTestBase {

    @Autowired
    BusinessTime time;

    @Autowired
    TestClockControl clock;

    @Autowired
    FakeFamilyNotifications family;

    @Autowired
    QuietHoursRelease release;

    /** Mặc định không có giờ yên tĩnh (V099_37); test này đặt 21:00–07:00 để kiểm cơ chế giữ, giải phóng. */
    @MockitoSpyBean
    QuietHoursPolicy quietHours;

    TestUsers users;
    long resident;

    @BeforeEach
    void setUp() {
        doReturn(new QuietHours(LocalTime.of(21, 0), LocalTime.of(7, 0)))
                .when(quietHours)
                .current();
        users = new TestUsers(jdbc, time);
        resident = TestUsers.nextId();
    }

    @AfterEach
    void reset() {
        clock.reset();
        family.reset();
    }

    private static Instant at(String local) {
        return OffsetDateTime.parse(local + "+07:00").toInstant();
    }

    /** Người thân có tài khoản cổng Hoạt động. */
    private long familyWithPortal(boolean primary, Set<FamilyRight> rights) {
        long id = TestUsers.nextId();
        TestUser account = users.family(id);
        family.relate(
                resident,
                new NotifiableRelationshipView(
                        id, primary, false, rights, Optional.of(account.accountId()), true, Optional.empty()));
        return id;
    }

    private NotificationRequest request(String key, NotificationLevel level, RecipientGroup... groups) {
        return new NotificationRequest(
                "M11",
                "TEST_EVENT",
                SourceGroup.OTHER,
                new SourceRecord("M11.TEST", key),
                key,
                Optional.of(level),
                Optional.of(resident),
                Optional.empty(),
                List.of(groups),
                List.of(new ContentPart(InformationType.COSTS, "Bảng chi phí tháng đã chốt")),
                Optional.of("Bảng chi phí đã chốt"),
                Optional.of("Chi phí"),
                Optional.empty(),
                false,
                time.now(),
                Map.of(),
                false,
                Optional.of(InformationSubject.ABOUT_FAMILY_MATTER),
                Optional.empty());
    }

    private long send(NotificationRequest r) {
        sourceCommand("009", new SampleSourceEvent(List.of(r)));
        return ((Number) awaitRequests(r.eventKey(), 1).getFirst().get("id")).longValue();
    }

    private Map<String, Object> state(long requestId, long familyMemberId) {
        return jdbc.queryForMap(
                "SELECT n.id, n.status, n.scheduled_send_at, n.sent_at FROM notification n"
                        + " WHERE n.request_id = ? AND n.recipient_type = 'FAMILY_MEMBER' AND n.recipient_id = ?",
                requestId,
                familyMemberId);
    }

    private int attempts(long notificationId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM record_event a WHERE a.kind = 'M13.DELIVERY_ATTEMPT' AND a.entity_type = 'M13.NOTIFICATION' AND a.entity_id = ?",
                Integer.class,
                notificationId);
    }

    private String notSentReason(long notificationId) {
        return jdbc.queryForObject(
                "SELECT e.content->>'$.reason' FROM record_event e WHERE e.kind = 'M13.NOTIFICATION_EVENT' AND e.entity_type = 'M13.NOTIFICATION' AND e.entity_id = ?"
                        + " AND e.content->>'$.type' = 'NOT_SENT'",
                String.class,
                notificationId);
    }

    private static LocalDateTime utc(Instant at) {
        return LocalDateTime.ofInstant(at, ZoneOffset.UTC);
    }

    /** Đồng hồ giả lập vẫn chạy sau {@code setTo}, nên so thời điểm ghi với mốc trong vài giây. */
    private static void assertNear(Object actual, Instant expected) {
        assertThat((LocalDateTime) actual).isCloseTo(utc(expected), within(2, ChronoUnit.SECONDS));
    }

    @Test
    void BR_75_lowAndMediumForFamilyHeld_untilEndOfQuietHours_noAttempt() {
        long m = familyWithPortal(true, Set.of(FamilyRight.VIEW_COSTS));
        clock.setTo(at("2030-03-04T22:30:00"));

        long medium = send(request(
                "qh-medium-" + resident, NotificationLevel.MEDIUM, new RecipientGroup.PrimaryContact(resident)));
        long low =
                send(request("qh-low-" + resident, NotificationLevel.LOW, new RecipientGroup.PrimaryContact(resident)));

        for (long id : List.of(medium, low)) {
            Map<String, Object> s = state(id, m);
            assertThat(s.get("status")).isEqualTo("HELD_FOR_QUIET_HOURS");
            assertThat(s.get("scheduled_send_at")).isEqualTo(utc(at("2030-03-05T07:00:00")));
            assertThat(s.get("sent_at")).isNull();
            assertThat(attempts(((Number) s.get("id")).longValue())).isZero();
        }
    }

    /** Mặc định của hệ thống (chủ dự án 2026-12-19): không có giờ yên tĩnh, thông báo lúc đêm gửi ngay. */
    @Test
    void BR_75_defaultHasNoQuietHours_lowForFamilySentAtNight() {
        doCallRealMethod().when(quietHours).current();
        long m = familyWithPortal(true, Set.of(FamilyRight.VIEW_COSTS));
        clock.setTo(at("2030-03-04T22:30:00"));

        long low = send(
                request("qh-default-" + resident, NotificationLevel.LOW, new RecipientGroup.PrimaryContact(resident)));

        Map<String, Object> s = state(low, m);
        assertThat(s.get("status")).isNotEqualTo("HELD_FOR_QUIET_HOURS");
        assertNear(s.get("sent_at"), at("2030-03-04T22:30:00"));
        assertThat(attempts(((Number) s.get("id")).longValue())).isEqualTo(1);
    }
}
