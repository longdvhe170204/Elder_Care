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
 * Cụ báo đang ở tầng khác tầng của giường (FR-047f): cảnh báo chuyển sang tầng đó để nhân viên ở đó xem được và tiếp nhận;
 * nhóm tầng mới được báo để tiếp nhận, nhóm tầng cũ được báo là cảnh báo đã chuyển. Cùng tầng với giường thì không đổi.
 */
class BR_47_SosFloorMoveIT extends SosTestBase {

    @MockitoSpyBean
    LocationStructureApi structure;

    private long alertFloor(long alertId) {
        return jdbc.queryForObject("SELECT floor_area_id FROM alert WHERE id = ?", Long.class, alertId);
    }

    @Test
    void BR_47_otherFloorMovesAlertAndNotifiesBothFloors() throws Exception {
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

        assertThat(alertFloor(alertId)).as("cảnh báo chuyển sang tầng cụ chọn").isEqualTo(other);
        var requests = events.stream(AlertNoticeRequested.class)
                .filter(e -> e.alertId() == alertId)
                .flatMap(e -> e.notificationRequests().stream())
                .filter(r -> "SOS_ALERT_FLOOR_CHOSEN".equals(r.eventType()))
                .toList();
        assertThat(requests).as("một thông báo cho tầng mới, một cho tầng cũ").hasSize(2);
        assertThat(requests)
                .anySatisfy(r -> assertThat(r.content().get(0).content()).contains("Tầng 1, Nhà A"))
                .anySatisfy(r -> assertThat(r.content().get(0).content()).contains("không còn trong danh sách"));
    }

    @Test
    void BR_47_sameFloorAsBed_noMoveNoNotice() throws Exception {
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
        assertThat(events.stream(AlertNoticeRequested.class)
                        .filter(e -> e.alertId() == alertId)
                        .flatMap(e -> e.notificationRequests().stream())
                        .filter(r -> "SOS_ALERT_FLOOR_CHOSEN".equals(r.eventType())))
                .isEmpty();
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
        assertThat(alertFloor(alertId)).isEqualTo(other);

        placeWithFloor(pressId, "RESTROOM", floor).andExpect(status().isNoContent());
        assertThat(alertFloor(alertId))
                .as("chọn lại thì cảnh báo về tầng mới chọn")
                .isEqualTo(floor);
        assertThat(placeRows(pressId)).as("dòng cũ giữ lại để truy vết").isEqualTo(2);

        jdbc.update("UPDATE alert SET arrived_at = ? WHERE id = ?", java.sql.Timestamp.from(time.now()), alertId);
        placeWithFloor(pressId, "CORRIDOR", other).andExpect(status().isConflict());
        assertThat(alertFloor(alertId)).isEqualTo(floor);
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
