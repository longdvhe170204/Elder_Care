package com.eldercare.backend.staffing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.time.TestClockControl;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.RealCareFixture;
import com.eldercare.backend.support.SwitchableUser;
import com.eldercare.backend.support.SwitchableUserConfig;
import com.eldercare.backend.support.TestUsers.TestUser;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 000 FR-075b, BF-02 bước 1 (lỗi thấy khi kiểm thử 2026-12-07): hoàn tất tiếp nhận người cao tuổi mới mà ca sắp tới của
 * tầng chưa có người chăm sóc cho người đó thì "Việc của tôi" của Trưởng tầng được giao có việc phân công ca. Mỗi tháng
 * một việc (sửa 2026-12-08 theo yêu cầu chủ dự án: mỗi ca một việc thì quá nhiều), đếm số người cao tuổi còn thiếu ở các ca
 * chưa kết thúc của tháng này và tháng sau; ca đã phân đủ, ca của tầng khác không tính.
 */
@AutoConfigureMockMvc
@WithMockUser
@Import(SwitchableUserConfig.class)
class BF02_ShiftAssignmentWorkItemsIT extends MySqlIntegrationTestBase {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    TestClockControl clock;

    @Autowired
    SwitchableUser user;

    @AfterEach
    void restore() {
        clock.reset();
    }

    private List<JsonNode> shiftItems(TestUser who) throws Exception {
        user.set(who.user());
        var body = JSON.readTree(mvc.perform(get("/api/v1/me/work-items"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
        var result = new ArrayList<JsonNode>();
        for (var item : body.get("items"))
            if ("SHIFT_ASSIGNMENT".equals(item.get("flow").asString())) result.add(item);
        return result;
    }

    private static List<Long> shiftIds(List<JsonNode> items) {
        return items.stream().map(i -> i.get("subject").get("id").asLong()).toList();
    }

    /** Thêm ca cùng lịch tháng với {@code like} (mỗi tầng một lịch một tháng). */
    private long sameSchedule(long like, Instant start, int hours) {
        jdbc.update(
                "INSERT INTO work_shift(schedule_id,template_id,scope_type,scope_id,starts_at,ends_at,requires_handover,status)"
                        + " SELECT schedule_id,template_id,scope_type,scope_id,?,?,FALSE,'PUBLISHED' FROM work_shift WHERE id=?",
                LocalDateTime.ofInstant(start, ZoneOffset.UTC),
                LocalDateTime.ofInstant(start.plus(Duration.ofHours(hours)), ZoneOffset.UTC),
                like);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private static JsonNode month(List<JsonNode> items, Instant at) {
        String label =
                "Tháng " + DateTimeFormatter.ofPattern("MM/yyyy").format(YearMonth.from(at.atZone(BusinessTime.ZONE)));
        return items.stream()
                .filter(i -> i.get("title").asString().startsWith(label))
                .findFirst()
                .orElse(null);
    }

    @Test
    void BF02_newResidentWithoutCaregiverInUpcomingShift_isOneFloorManagerWorkPerMonth() throws Exception {
        clock.setTo(time.today()
                .plusMonths(1)
                .withDayOfMonth(10)
                .atTime(9, 0)
                .atZone(BusinessTime.ZONE)
                .toInstant());
        Instant now = time.now();
        var fixture = new RealCareFixture(jdbc, time);
        var place = fixture.place();
        long resident = fixture.residentInBed(place, now.minus(Duration.ofDays(1)));
        TestUser caregiver = fixture.staff(Role.CAREGIVER);
        TestUser manager = fixture.staff(Role.FLOOR_MANAGER);
        fixture.floorManager(manager.staffId(), place.floor(), now.minus(Duration.ofDays(30)));

        // Ca ngày 07:00–18:00 đã phân; ca đêm 18:00–07:00, ca ngày kia, ca tháng sau chưa phân
        long day = fixture.shift(place.floor(), now.minus(Duration.ofHours(2)), 11);
        long night = sameSchedule(day, now.plus(Duration.ofHours(9)), 13);
        long later = sameSchedule(day, now.plus(Duration.ofHours(48)), 11);
        Instant nextMonthStart = now.plus(Duration.ofDays(31));
        long nextMonth = fixture.shift(place.floor(), nextMonthStart, 11);
        for (long shift : List.of(day, night, later)) fixture.member(shift, caregiver.staffId());
        fixture.assignResident(
                day,
                caregiver.staffId(),
                Role.CAREGIVER,
                resident,
                now.minus(Duration.ofHours(2)),
                now.plus(Duration.ofHours(9)));

        // Một việc cho tháng này (một người dù thiếu ở hai ca), mở ở ca thiếu sớm nhất; một việc cho tháng sau
        var items = shiftItems(manager);
        assertThat(items).hasSize(2);
        var item = month(items, now);
        assertThat(item).isNotNull();
        assertThat(item.get("subject").get("type").asString()).isEqualTo("SHIFT");
        assertThat(item.get("subject").get("id").asLong()).isEqualTo(night);
        assertThat(item.get("residentId").asLong()).isEqualTo(resident);
        assertThat(item.get("steps").get(0).asString()).isEqualTo("ASSIGN_CARE");
        assertThat(item.get("title").asString()).contains("1 người cao tuổi chưa được phân công người chăm sóc");
        assertThat(month(items, nextMonthStart).get("subject").get("id").asLong())
                .isEqualTo(nextMonth);

        // Phân xong thì việc tự hết
        fixture.assignResident(
                night,
                caregiver.staffId(),
                Role.CAREGIVER,
                resident,
                now.plus(Duration.ofHours(9)),
                now.plus(Duration.ofHours(22)));
        assertThat(month(shiftItems(manager), now).get("subject").get("id").asLong())
                .isEqualTo(later);
        fixture.assignResident(
                later,
                caregiver.staffId(),
                Role.CAREGIVER,
                resident,
                now.plus(Duration.ofHours(48)),
                now.plus(Duration.ofHours(59)));
        assertThat(month(shiftItems(manager), now)).isNull();
    }

    /**
     * Lỗi thấy khi kiểm thử 2026-12-15: Trưởng tầng nhận tầng giữa ca thì không xem được ca đang diễn ra theo phạm vi lúc
     * ca bắt đầu; lỗi đó làm cả nguồn việc phân công ca bị bỏ qua, mất luôn việc của các ca sắp tới.
     */
    @Test
    void BF02_managerAssignedDuringTheShift_stillSeesMissingResidents() throws Exception {
        clock.setTo(time.today()
                .plusMonths(1)
                .withDayOfMonth(10)
                .atTime(9, 0)
                .atZone(BusinessTime.ZONE)
                .toInstant());
        Instant now = time.now();
        var fixture = new RealCareFixture(jdbc, time);
        var place = fixture.place();
        long resident = fixture.residentInBed(place, now.minus(Duration.ofDays(1)));
        TestUser manager = fixture.staff(Role.FLOOR_MANAGER);
        fixture.floorManager(manager.staffId(), place.floor(), now.minus(Duration.ofMinutes(30)));
        long day = fixture.shift(place.floor(), now.minus(Duration.ofHours(2)), 11);
        sameSchedule(day, now.plus(Duration.ofHours(9)), 13);

        var item = month(shiftItems(manager), now);

        assertThat(item).isNotNull();
        assertThat(item.get("subject").get("id").asLong()).isEqualTo(day);
        assertThat(item.get("residentId").asLong()).isEqualTo(resident);
    }

    @Test
    void BF02_otherFloorManager_doesNotSeeTheShift() throws Exception {
        clock.setTo(time.today().atTime(9, 0).atZone(BusinessTime.ZONE).toInstant());
        Instant now = time.now();
        var fixture = new RealCareFixture(jdbc, time);
        var place = fixture.place();
        fixture.residentInBed(place, now.minus(Duration.ofDays(1)));
        TestUser other = fixture.staff(Role.FLOOR_MANAGER);
        fixture.floorManager(other.staffId(), fixture.place().floor(), now.minus(Duration.ofDays(30)));
        long night = fixture.shift(place.floor(), now.plus(Duration.ofHours(9)), 13);

        assertThat(shiftIds(shiftItems(other))).doesNotContain(night);
    }
}
