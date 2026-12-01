package com.eldercare.backend.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.incident.internal.alert.domain.AlertNoticeRequested;
import com.eldercare.backend.roombedallocation.api.LocationStructureApi;
import com.eldercare.backend.roombedallocation.api.dto.FloorView;
import com.jayway.jsonpath.JsonPath;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * Cụ báo đang ở tầng khác tầng của giường (FR-047f): người chịu trách nhiệm vẫn là tầng giường (cảnh báo không chuyển tầng);
 * tầng cụ chọn được báo thêm và xem được cảnh báo để tới giúp, tầng giường cũng được báo để cùng đi tìm. Chọn lại đúng tầng
 * giường thì bỏ phần báo thêm.
 */
class BR_47_SosFloorMoveIT extends SosTestBase {

    @MockitoSpyBean
    LocationStructureApi structure;

    private long alertFloor(long alertId) {
        return jdbc.queryForObject("SELECT floor_area_id FROM alert WHERE id = ?", Long.class, alertId);
    }

    private Long extraFloor(long alertId) {
        return jdbc.queryForObject("SELECT extra_floor_area_id FROM alert WHERE id = ?", Long.class, alertId);
    }

    @Test
    void BR_47_otherFloor_addsExtraFloor_bedFloorStaysResponsible() throws Exception {
        long other = floor + 1_000;
        doReturn(Optional.of(new FloorView(other, 1L, "T1", "Tầng 1", "Nhà A", true)))
                .when(structure)
                .floor(other);
        String body = press("m1")
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long alertId = ((Number) JsonPath.read(body, "$.alertId")).longValue();
        long pressId = ((Number) JsonPath.read(body, "$.pressId")).longValue();
        assertThat(alertFloor(alertId)).isEqualTo(floor);

        placeWithFloor(pressId, "CORRIDOR", other).andExpect(status().isNoContent());

        assertThat(alertFloor(alertId)).as("tầng giường vẫn chịu trách nhiệm").isEqualTo(floor);
        assertThat(extraFloor(alertId)).as("tầng cụ chọn được báo thêm").isEqualTo(other);
        var requests = events.stream(AlertNoticeRequested.class)
                .filter(e -> e.alertId() == alertId)
                .flatMap(e -> e.notificationRequests().stream())
                .filter(r -> r.eventType().startsWith("SOS_ALERT_FLOOR_"))
                .toList();
        assertThat(requests)
                .as("một thông báo cho tầng cụ chọn, một cho tầng giường")
                .hasSize(2);
        assertThat(requests)
                .anySatisfy(r -> assertThat(r.eventType()).isEqualTo("SOS_ALERT_FLOOR_CHOSEN"))
                .anySatisfy(r -> assertThat(r.eventType()).isEqualTo("SOS_ALERT_FLOOR_NOTICE"));
        assertThat(requests)
                .anySatisfy(r -> assertThat(r.content().get(0).content()).contains("Tầng 1, Nhà A"))
                .anySatisfy(r -> assertThat(r.content().get(0).content()).contains("vẫn là người chịu trách nhiệm"));
    }

    @Test
    void BR_47_sameFloorAsBed_noExtraFloorNoNotice() throws Exception {
        doReturn(Optional.of(new FloorView(floor, 1L, "T2", "Tầng 2", "Nhà B", true)))
                .when(structure)
                .floor(floor);
        String body = press("m2")
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long alertId = ((Number) JsonPath.read(body, "$.alertId")).longValue();
        long pressId = ((Number) JsonPath.read(body, "$.pressId")).longValue();

        placeWithFloor(pressId, "CORRIDOR", floor).andExpect(status().isNoContent());

        assertThat(alertFloor(alertId)).isEqualTo(floor);
        assertThat(extraFloor(alertId))
                .as("chọn đúng tầng giường thì không có tầng báo thêm")
                .isNull();
        assertThat(events.stream(AlertNoticeRequested.class)
                        .filter(e -> e.alertId() == alertId)
                        .flatMap(e -> e.notificationRequests().stream())
                        .filter(r -> r.eventType().startsWith("SOS_ALERT_FLOOR_")))
                .isEmpty();
    }

    private long repeatedNotices(long alertId) {
        return events.stream(AlertNoticeRequested.class)
                .filter(e -> e.alertId() == alertId)
                .flatMap(e -> e.notificationRequests().stream())
                .filter(r -> "SOS_ALERT_REPEATED".equals(r.eventType()))
                .count();
    }

    /** Bấm lại khi cảnh báo cũ còn mở, chưa ai tiếp nhận: báo lại nhóm nhận; bấm lần đầu hoặc cùng khóa thì không. */
    @Test
    void BR_47_repeatPress_whileOpenAndNotReceived_notifiesAgain() throws Exception {
        String first = press("r1")
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long alertId = ((Number) JsonPath.read(first, "$.alertId")).longValue();
        assertThat(repeatedNotices(alertId))
                .as("lần đầu đã có thông báo tạo cảnh báo, không có báo lại")
                .isZero();

        press("r1").andExpect(status().is2xxSuccessful());
        assertThat(repeatedNotices(alertId))
                .as("cùng Idempotency-Key là cùng lần bấm")
                .isZero();

        press("r2").andExpect(status().isCreated());
        assertThat(repeatedNotices(alertId)).as("bấm lại thì báo lại").isEqualTo(1);

        jdbc.update("UPDATE alert SET status = 'RECEIVED' WHERE id = ?", alertId);
        press("r3").andExpect(status().isCreated());
        assertThat(repeatedNotices(alertId))
                .as("đã có người tiếp nhận thì không báo lại")
                .isEqualTo(1);
    }

    private long placeRows(long pressId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM record_event WHERE unique_key LIKE ?", Long.class, "SOS_PLACE:" + pressId + "%");
    }

    /** Cụ chọn nhầm thì chọn lại được; lần mới nhất là nơi hiện hành, cảnh báo theo tầng mới; có người tới rồi thì không đổi. */
    @Test
    void BR_47_residentCanChooseAgain_untilStaffArrives() throws Exception {
        long other = floor + 1_000;
        doReturn(Optional.of(new FloorView(other, 1L, "T1", "Tầng 1", "Nhà A", true)))
                .when(structure)
                .floor(other);
        doReturn(Optional.of(new FloorView(floor, 1L, "T2", "Tầng 2", "Nhà B", true)))
                .when(structure)
                .floor(floor);
        String body = press("m3")
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long alertId = ((Number) JsonPath.read(body, "$.alertId")).longValue();
        long pressId = ((Number) JsonPath.read(body, "$.pressId")).longValue();

        placeWithFloor(pressId, "CORRIDOR", other).andExpect(status().isNoContent());
        assertThat(extraFloor(alertId)).isEqualTo(other);

        placeWithFloor(pressId, "RESTROOM", floor).andExpect(status().isNoContent());
        assertThat(extraFloor(alertId))
                .as("chọn lại đúng tầng giường thì bỏ tầng báo thêm")
                .isNull();
        assertThat(alertFloor(alertId)).isEqualTo(floor);
        assertThat(placeRows(pressId)).as("dòng cũ giữ lại để truy vết").isEqualTo(2);

        jdbc.update("UPDATE alert SET arrived_at = ? WHERE id = ?", java.sql.Timestamp.from(time.now()), alertId);
        placeWithFloor(pressId, "CORRIDOR", other).andExpect(status().isConflict());
        assertThat(extraFloor(alertId)).isNull();
    }

    @Test
    void BR_47_chooseAgain_limitedToFiveTimes() throws Exception {
        doReturn(Optional.of(new FloorView(floor, 1L, "T2", "Tầng 2", "Nhà B", true)))
                .when(structure)
                .floor(floor);
        String body = press("m4")
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long pressId = ((Number) JsonPath.read(body, "$.pressId")).longValue();

        for (int i = 0; i < 5; i++) placeWithFloor(pressId, "OTHER", floor).andExpect(status().isNoContent());
        placeWithFloor(pressId, "OTHER", floor).andExpect(status().isConflict());
        assertThat(placeRows(pressId)).isEqualTo(5);
    }
}
