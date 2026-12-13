package com.eldercare.backend.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.roombedallocation.api.LocationStructureApi;
import com.eldercare.backend.roombedallocation.api.dto.FloorView;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Nút khẩn cấp cố định tại chỗ (đề xuất 2026-12-07): bấm không cần đăng nhập, xác định bằng khóa nút; cảnh báo Khẩn cấp
 * chưa gắn người cao tuổi ở tầng của nút; gửi lại không tạo thêm; sai khóa bị từ chối.
 */
class BR_47_FixedButtonIT extends AssistTestBase {
    private static final String MANAGE = "/api/v1/alert-buttons";

    private String key;

    @MockitoSpyBean
    LocationStructureApi structure;

    @BeforeEach
    void installButton() throws Exception {
        key = UUID.randomUUID().toString();
        var hash = HexFormat.of()
                .formatHex(MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8)));
        try (var connection = adminConnection();
                var insert = connection.prepareStatement(
                        "INSERT INTO fixed_button (key_hash, floor_area_id, location_label) VALUES (?, ?, ?)")) {
            insert.setString(1, hash);
            insert.setLong(2, floor);
            insert.setString(3, "Nhà vệ sinh tầng thử");
            insert.executeUpdate();
        }
    }

    private ResultActions pressButton(String buttonKey, String idempotencyKey) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/api/v1/fixed-buttons/press")
                .header("X-Button-Key", buttonKey)
                .header("Idempotency-Key", idempotencyKey));
    }

    private long alertOfButton() {
        return jdbc.queryForObject("SELECT id FROM alert WHERE floor_area_id = ?", Long.class, floor);
    }

    @Test
    void BR_47_pressWithoutSessionCreatesCriticalAlertOnButtonFloor() throws Exception {
        var idempotencyKey = UUID.randomUUID().toString();
        pressButton(key, idempotencyKey).andExpect(status().isCreated());
        pressButton(key, idempotencyKey).andExpect(status().isCreated());

        var alert = jdbc.queryForMap(
                "SELECT resident_id, level, type, occurrence_count FROM alert WHERE id = ?", alertOfButton());
        assertThat(alert.get("resident_id")).isNull();
        assertThat(alert.get("level")).isEqualTo("CRITICAL");
        assertThat(alert.get("type")).isEqualTo("STAFF_ASSIST_REQUEST");
        assertThat(((Number) alert.get("occurrence_count")).intValue()).isEqualTo(1);
        mvc.perform(get("/api/v1/fixed-buttons/current").header("X-Button-Key", key))
                .andExpect(status().isOk());
        mvc.perform(as(floorManager, get("/api/v1/alerts/{id}", alertOfButton())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.origin").value("ASSIST_BUTTON"));
        mvc.perform(as(floorManager, get("/api/v1/alerts/{id}/resident", alertOfButton())))
                .andExpect(status().isNotFound());
    }

    @Test
    void BR_47_managerAddsButtonThatWorksUntilDisabled() throws Exception {
        var manager = users.staff(Role.NURSING_HOME_MANAGER);
        doReturn(List.of(new FloorView(floor, 1, "T", "Tầng thử", "Nhà thử", true)))
                .when(structure)
                .activeFloors();
        var added = mvc.perform(as(
                        manager,
                        MockMvcRequestBuilders.post(MANAGE)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"floorAreaId\":" + floor + ",\"locationLabel\":\" Hành lang \"}")))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String newKey = JsonPath.read(added, "$.key");
        int id = JsonPath.read(added, "$.id");

        mvc.perform(as(manager, get(MANAGE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.buttons[?(@.id == " + id + ")].locationLabel")
                        .value("Hành lang"))
                .andExpect(jsonPath("$.buttons[?(@.id == " + id + ")].key").doesNotExist())
                .andExpect(jsonPath("$.floors[0].name").value("Tầng thử, Nhà thử"));
        pressButton(newKey, UUID.randomUUID().toString()).andExpect(status().isCreated());

        mvc.perform(as(
                        manager,
                        MockMvcRequestBuilders.put(MANAGE + "/{id}", id)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"active\":false}")))
                .andExpect(status().isNoContent());
        pressButton(newKey, UUID.randomUUID().toString()).andExpect(status().isUnauthorized());
    }

    @Test
    void BR_47_managerChangesRoomOfExistingButtonWithoutNewKey() throws Exception {
        var manager = users.staff(Role.NURSING_HOME_MANAGER);
        doReturn(List.of(new FloorView(floor, 1, "T", "Tầng thử", "Nhà thử", true)))
                .when(structure)
                .activeFloors();
        var added = mvc.perform(as(
                        manager,
                        MockMvcRequestBuilders.post(MANAGE)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"floorAreaId\":" + floor + ",\"locationLabel\":\"Cửa chính\"}")))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String newKey = JsonPath.read(added, "$.key");
        int id = JsonPath.read(added, "$.id");
        // Phòng không thuộc tầng của nút: từ chối, nhãn cũ giữ nguyên
        mvc.perform(as(
                        manager,
                        MockMvcRequestBuilders.put(MANAGE + "/{id}/room", id)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"roomId\":99999999}")))
                .andExpect(status().isBadRequest());
        // Không chọn phòng thì phải có vị trí
        mvc.perform(as(
                        manager,
                        MockMvcRequestBuilders.put(MANAGE + "/{id}/room", id)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")))
                .andExpect(status().isBadRequest());
        mvc.perform(as(
                        manager,
                        MockMvcRequestBuilders.put(MANAGE + "/{id}/room", id)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"locationLabel\":\" Hành lang mới \"}")))
                .andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("SELECT location_label FROM fixed_button WHERE id = ?", String.class, id))
                .isEqualTo("Hành lang mới");
        // Khóa nút vẫn dùng được sau khi đổi
        pressButton(newKey, UUID.randomUUID().toString()).andExpect(status().isCreated());
        mvc.perform(as(
                        floorManager,
                        MockMvcRequestBuilders.put(MANAGE + "/{id}/room", id)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"locationLabel\":\"X\"}")))
                .andExpect(status().isForbidden());
    }

    @Test
    void BR_47_onlyFacilityManagerManagesButtons() throws Exception {
        mvc.perform(as(floorManager, get(MANAGE))).andExpect(status().isForbidden());
        mvc.perform(as(
                        presser,
                        MockMvcRequestBuilders.post(MANAGE)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"floorAreaId\":" + floor + ",\"locationLabel\":\"X\"}")))
                .andExpect(status().isForbidden());
    }

    @Test
    void BR_47_convertWithoutLocationTakesPlaceOfTheButton() throws Exception {
        pressButton(key, UUID.randomUUID().toString()).andExpect(status().isCreated());
        long alert = alertOfButton();
        post(doctor, "/api/v1/alerts/{id}/receive", alert, "{}").andExpect(status().isOk());
        post(doctor, "/api/v1/alerts/{id}/start-handling", alert, "{}").andExpect(status().isOk());

        post(
                        doctor,
                        "/api/v1/alerts/{id}/convert-to-incident",
                        alert,
                        "{\"incidentTypeId\":" + typeId("FALL") + ",\"residentId\":" + resident + "}")
                .andExpect(status().is2xxSuccessful());

        long incident = jdbc.queryForObject("SELECT incident_id FROM alert WHERE id = ?", Long.class, alert);
        assertThat(jdbc.queryForObject("SELECT location FROM incident WHERE id = ?", String.class, incident))
                .isEqualTo("Nhà vệ sinh tầng thử");
    }

    @Test
    void BR_47_wrongKeyIsRejected() throws Exception {
        pressButton("khoa-sai", UUID.randomUUID().toString()).andExpect(status().isUnauthorized());

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM alert WHERE floor_area_id = ?", Integer.class, floor))
                .isZero();
    }
}
