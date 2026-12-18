package com.eldercare.backend.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.ContentPart;
import com.eldercare.backend.common.notification.InformationSubject;
import com.eldercare.backend.common.notification.InformationType;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.common.notification.SourceGroup;
import com.eldercare.backend.common.notification.SourceRecord;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.notification.api.events.NotificationViewed;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.TestUsers.TestUser;
import com.eldercare.backend.support.fake.administration.FakeAssignments;
import com.eldercare.backend.support.fake.administration.FakeM15Config;
import com.eldercare.backend.support.fake.notification.FakeFamilyNotifications;
import com.eldercare.backend.support.fake.notification.FakeSourceRecordAccess;
import com.eldercare.backend.support.fake.resident.FakeConsentApi;
import jakarta.servlet.AsyncEvent;
import jakarta.servlet.AsyncListener;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockAsyncContext;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 009 US5 (T032, T033, T034): hộp thông báo của tôi (FR-033), mở thông báo ghi xem lần đầu một lần và hiển thị theo quyền
 * hiện hành (FR-034, Q-99), ẩn (FR-036), đăng ký thiết bị đẩy, luồng SSE.
 */
@AutoConfigureMockMvc
@RecordApplicationEvents
@Import({FakeM15Config.class, FakeConsentApi.Config.class, FakeSourceRecordAccess.Config.class})
class InboxIT extends M13IntegrationTestBase {

    private static final String INBOX = "/api/v1/me/notifications";
    private static final String STREAM = "/api/v1/notifications/stream";

    @Autowired
    MockMvc mvc;

    @Autowired
    BusinessTime time;

    @Autowired
    JsonMapper json;

    @Autowired
    FakeAssignments assignments;

    @Autowired
    FakeFamilyNotifications family;

    @Autowired
    FakeConsentApi consents;

    @Autowired
    ApplicationEvents events;

    @Autowired
    FakeSourceRecordAccess sourceAccess;

    TestUsers users;
    long resident;

    @BeforeEach
    void setUp() {
        users = new TestUsers(jdbc, time);
        resident = TestUsers.nextId();
    }

    @AfterEach
    void resetFamily() {
        family.reset();
        consents.reset();
        sourceAccess.reset();
    }

    private NotificationRequest notice(
            String key,
            NotificationLevel level,
            RecipientGroup group,
            Optional<InformationSubject> subject,
            InformationType... parts) {
        return new NotificationRequest(
                "M05",
                "TEST_EVENT",
                SourceGroup.OTHER,
                new SourceRecord("M05.TEST", key),
                key,
                Optional.of(level),
                Optional.of(resident),
                Optional.empty(),
                List.of(group),
                List.of(parts).stream()
                        .map(t -> new ContentPart(t, "Phần " + t))
                        .toList(),
                Optional.of("Rút gọn"),
                Optional.of("Tiêu đề " + key),
                Optional.empty(),
                false,
                time.now(),
                Map.of(),
                false,
                subject,
                Optional.empty());
    }

    private String send(NotificationRequest r) {
        sourceCommand("009", new SampleSourceEvent(List.of(r)));
        awaitRequests(r.eventKey(), 1);
        return r.eventKey();
    }

    private long notificationId(String key, long accountId) {
        return jdbc.queryForObject(
                "SELECT n.id FROM notification n JOIN notification_request r ON r.id = n.request_id"
                        + " WHERE r.event_key = ? AND n.account_id = ?",
                Long.class,
                key,
                accountId);
    }

    private JsonNode getJson(String url, String token) throws Exception {
        String body = mvc.perform(get(url).header("Authorization", TestUsers.bearer(token)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return json.readTree(body);
    }

    private RecipientGroup staff(TestUser u) {
        return new RecipientGroup.Staff(u.staffId(), "TEST");
    }

    /**
     * Góp ý demo BF-10 (2026-11-27, chủ dự án duyệt): module nguồn báo việc đã xử lý thì thông báo cùng nguồn, đúng loại sự
     * kiện mang thời điểm đã xử lý, không tính vào số chưa xem, không còn trong lọc chưa xem và lọc cần xử lý; vẫn còn
     * trong hộp. Loại sự kiện khác của cùng nguồn giữ nguyên.
     */
    @Test
    void sourceHandled_marksMatchingNotifications_excludedFromUnreadAndOpen() throws Exception {
        TestUser office = users.staff(Role.OFFICE_STAFF);
        String token = users.session(office.accountId());
        String key = send(notice(
                "handled-" + resident,
                NotificationLevel.LOW,
                staff(office),
                Optional.empty(),
                InformationType.GENERAL));
        int before = getJson(INBOX, token).get("unreadCount").asInt();

        tx.executeWithoutResult(
                s -> super.events.publishEvent(new com.eldercare.backend.common.notification.NotificationSourceHandled(
                        "M05.TEST", key, java.util.Set.of("OTHER_EVENT"), time.now())));
        assertThat(getJson(INBOX, token).get("unreadCount").asInt()).isEqualTo(before);

        tx.executeWithoutResult(
                s -> super.events.publishEvent(new com.eldercare.backend.common.notification.NotificationSourceHandled(
                        "M05.TEST", key, java.util.Set.of("TEST_EVENT"), time.now())));

        assertThat(getJson(INBOX, token).get("unreadCount").asInt()).isEqualTo(before - 1);
        JsonNode item = null;
        for (JsonNode n : getJson(INBOX, token).get("items")) {
            if (key.equals(n.get("sourceRecord").get("id").asString())) item = n;
        }
        assertThat(item).isNotNull();
        assertThat(item.get("handledAt").asString()).isNotBlank();
        for (String filter : List.of("?unread=true", "?open=true")) {
            for (JsonNode n : getJson(INBOX + filter, token).get("items")) {
                assertThat(n.get("sourceRecord").get("id").asString()).isNotEqualTo(key);
            }
        }
    }

    @Test
    void FR_034_open_recordsFirstViewOnce_andPublishesViewedOnce() throws Exception {
        TestUser office = users.staff(Role.OFFICE_STAFF);
        String token = users.session(office.accountId());
        String key = send(notice(
                "fr034a-" + resident, NotificationLevel.LOW, staff(office), Optional.empty(), InformationType.GENERAL));
        long id = notificationId(key, office.accountId());

        JsonNode first = getJson(INBOX + "/" + id, token);
        JsonNode second = getJson(INBOX + "/" + id, token);

        assertThat(first.get("viewedAt").asString()).isNotBlank();
        assertThat(second.get("viewedAt").asString())
                .isEqualTo(first.get("viewedAt").asString());
        assertThat(first.get("status").asString()).isEqualTo("VIEWED");
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM record_event e WHERE e.kind = 'M13.NOTIFICATION_EVENT' AND e.entity_type = 'M13.NOTIFICATION' AND e.entity_id = ? AND e.content->>'$.type' = 'VIEW'",
                        Integer.class,
                        id))
                .isEqualTo(1);
        assertThat(events.stream(NotificationViewed.class).filter(e -> e.notificationId() == id))
                .hasSize(1);
        assertThat(getJson(INBOX, token).get("unreadCount").asInt()).isZero();
    }

    /**
     * BF-14 test web 2026-11-23 (chủ dự án chọn port chung): {@code sourceRecord.canOpen} theo câu trả lời của module nguồn
     * qua {@code SourceRecordAccessPort}; không có port cho loại đó hoặc port lỗi thì {@code false}.
     */
    @Test
    void sourceRecordCanOpen_followsSourceModulePort() throws Exception {
        TestUser office = users.staff(Role.OFFICE_STAFF);
        String token = users.session(office.accountId());
        String allowed = send(notice(
                "open-yes-" + resident,
                NotificationLevel.LOW,
                staff(office),
                Optional.empty(),
                InformationType.GENERAL));
        String denied = send(notice(
                "open-no-" + resident,
                NotificationLevel.LOW,
                staff(office),
                Optional.empty(),
                InformationType.GENERAL));
        sourceAccess.allow(allowed);

        JsonNode opened = getJson(INBOX + "/" + notificationId(allowed, office.accountId()), token);
        JsonNode closed = getJson(INBOX + "/" + notificationId(denied, office.accountId()), token);
        JsonNode list = getJson(INBOX, token);

        assertThat(opened.get("sourceRecord").get("canOpen").asBoolean()).isTrue();
        assertThat(closed.get("sourceRecord").get("canOpen").asBoolean()).isFalse();
        boolean listedOpen = false;
        for (JsonNode n : list.get("items")) {
            if (allowed.equals(n.get("sourceRecord").get("id").asString())) {
                listedOpen = n.get("sourceRecord").get("canOpen").asBoolean();
            }
        }
        assertThat(listedOpen).isTrue();
    }

    /**
     * FR-034 (chủ dự án chốt 2026-11-21, F14 BF-01 bước 15a): nhân viên có phạm vi Toàn viện ở Hồ sơ người cao tuổi
     * (Phụ lục 27, Hành chính) thấy Phần chung của thông báo về người cao tuổi dù không có phân công; nhân viên theo
     * phân công mà không được phân công thì chỉ thấy tiêu đề.
     */
    @Test
    void FR_034_facilityWideStaff_seesGeneralPart_withoutAssignment() throws Exception {
        TestUser office = users.staff(Role.OFFICE_STAFF);
        TestUser caregiver = users.staff(Role.CAREGIVER);
        String key = send(new NotificationRequest(
                "M05",
                "TEST_EVENT",
                SourceGroup.OTHER,
                new SourceRecord("M05.TEST", "fr034fw-" + resident),
                "fr034fw-" + resident,
                Optional.of(NotificationLevel.LOW),
                Optional.of(resident),
                Optional.empty(),
                List.of(staff(office), staff(caregiver)),
                List.of(new ContentPart(InformationType.GENERAL, "Phần GENERAL")),
                Optional.of("Rút gọn"),
                Optional.of("Tiêu đề"),
                Optional.empty(),
                false,
                time.now(),
                Map.of(),
                false,
                Optional.empty(),
                Optional.empty()));

        JsonNode toOffice =
                getJson(INBOX + "/" + notificationId(key, office.accountId()), users.session(office.accountId()));
        JsonNode toCaregiver =
                getJson(INBOX + "/" + notificationId(key, caregiver.accountId()), users.session(caregiver.accountId()));

        assertThat(toOffice.get("content")).hasSize(1);
        assertThat(toOffice.get("hiddenParts")).isEmpty();
        assertThat(toCaregiver.get("content")).isEmpty();
        assertThat(toCaregiver.get("hiddenParts").get(0).asString()).isEqualTo("GENERAL");
    }

    /** Luồng SSE (research B-05): yêu cầu chưa đăng nhập vẫn bị từ chối ở lượt REQUEST dù lượt ASYNC được cho qua. */
    @Test
    void stream_withoutSession_isUnauthorized() throws Exception {
        mvc.perform(get(STREAM)).andExpect(status().isUnauthorized());
    }

    /**
     * Luồng SSE hết hạn thì Tomcat dispatch ASYNC: không đi qua kiểm quyền lần nữa (yêu cầu gốc đã được kiểm ở lượt
     * REQUEST); trước đây bị AuthorizationDeniedException, ghi hai khối stack trace mỗi luồng.
     */
    @Test
    void stream_asyncDispatchAfterTimeout_isNotRejected() throws Exception {
        String token = users.session(users.staff(Role.OFFICE_STAFF).accountId());
        MvcResult started = mvc.perform(get(STREAM).header("Authorization", TestUsers.bearer(token)))
                .andExpect(request().asyncStarted())
                .andReturn();

        MockAsyncContext context = (MockAsyncContext) started.getRequest().getAsyncContext();
        AsyncEvent expired = new AsyncEvent(context, started.getRequest(), started.getResponse());
        for (AsyncListener listener : context.getListeners()) {
            listener.onTimeout(expired);
        }

        mvc.perform(asyncDispatch(started)).andExpect(status().isOk());
    }
}
