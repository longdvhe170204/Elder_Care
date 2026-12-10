package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Q-464: danh mục không tạo dịch vụ tiêm, phụ phí chăm sóc tính theo tháng; phí chăm sóc theo mức và phụ phí chăm sóc của
 * hợp đồng thật đi kèm nguồn ngày lưu trú của 010 (đơn vị {@code DAY:<dịch vụ>}), chia theo ngày với nội trú ngắn ngày.
 */
@AutoConfigureMockMvc
@WithMockUser
class Q_464_CareFeesIT extends ChangeTestBase {

    private int createService(String type, String period) throws Exception {
        user.set(manager.user());
        return mvc.perform(post("/api/v1/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"type\":\"%s\",\"name\":\"Q-464 %s %d\",\"unit\":\"tháng\",\"billingPeriod\":\"%s\"}"
                                        .formatted(type, type, System.nanoTime(), period)))
                .andReturn()
                .getResponse()
                .getStatus();
    }

    @Test
    void Q_464_catalog_noInjection_careSupplementMonthly() throws Exception {
        assertThat(createService("INJECTION", "OCCURRENCE")).isEqualTo(422);
        assertThat(createService("CARE_SUPPLEMENT", "DAY")).isEqualTo(422);
        assertThat(createService("CARE_SUPPLEMENT", "MONTH")).isEqualTo(201);
    }

    private List<JsonNode> sources(long residentId, LocalDate day) throws Exception {
        user.set(office.user());
        var body = JSON.readTree(mvc.perform(get("/api/v1/costs/billing-sources")
                        .param("residentId", String.valueOf(residentId))
                        .param("type", "RESIDENCY_DAY")
                        .param("from", day.toString())
                        .param("to", day.toString()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
        var result = new ArrayList<JsonNode>();
        body.forEach(result::add);
        return result;
    }

    @Test
    void Q_464_shortTermContract_careAndSupplement_billedPerDayWithResidencyDay() throws Exception {
        // Q-509: phụ phí chăm sóc chỉ đi với mức Chăm sóc đặc biệt
        long residentId = residentWithRepresentative(com.eldercare.backend.resident.api.dto.CareLevel.SPECIAL);
        long specialCare = service("CARE", "Chăm sóc đặc biệt", "SPECIAL", 5_000_000);
        long sonde = service("CARE_SUPPLEMENT", "Nuôi ăn qua sonde", null, 1_000_000);
        LocalDate start = today().minusDays(3);
        ObjectNode body = body(residentId);
        body.put("careLevel", "SPECIAL");
        ((ArrayNode) body.get("services")).set(0, line(specialCare));
        body.put("residenceType", "SHORT_TERM_RESIDENTIAL");
        body.put("startDate", start.toString());
        body.put("endDate", start.plusDays(20).toString());
        ObjectNode sondeLine = line(sonde);
        sondeLine.put("inPackage", false);
        ((ArrayNode) body.get("services")).add(sondeLine);
        activeContract(residentId, body);

        // Ngày cuối tháng nhận phần dư làm tròn (ResidencyDayFee): chọn ngày không phải cuối tháng
        LocalDate day =
                start.plusDays(1).getDayOfMonth() == start.plusDays(1).lengthOfMonth() ? start : start.plusDays(1);
        var units = sources(residentId, day).stream()
                .map(s -> s.get("billingUnit").asString())
                .toList();
        assertThat(units).contains("DAY:" + specialCare, "DAY:" + sonde);
        assertThat(sources(residentId, day).stream()
                        .filter(s -> s.get("billingUnit").asString().equals("DAY:" + sonde))
                        .findFirst()
                        .orElseThrow()
                        .get("description")
                        .asString())
                .startsWith("Phụ phí chăm sóc: Nuôi ăn qua sonde");

        // Lập khoản cho phí chăm sóc của ngày đó: giá tháng chia số ngày của tháng; dấu "thuộc gói" của dòng không làm
        // 0
        user.set(office.user());
        var created = JSON.readTree(mvc.perform(post("/api/v1/costs/items/from-events")
                        .header("Idempotency-Key", java.util.UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"residentId\":%d,\"sourceType\":\"RESIDENCY_DAY\",\"sourceUnits\":[{\"sourceId\":\"%d:%s\",\"billingUnit\":\"DAY:%d\"}]}"
                                        .formatted(residentId, residentId, day, specialCare)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
        assertThat(created.get("succeededIds")).hasSize(1);
        BigDecimal amount = jdbc.queryForObject(
                "SELECT amount FROM cost_item WHERE id = ?",
                BigDecimal.class,
                created.get("succeededIds").get(0).asLong());
        assertThat(amount)
                .isEqualByComparingTo(BigDecimal.valueOf(5_000_000)
                        .divide(BigDecimal.valueOf(day.lengthOfMonth()), 0, java.math.RoundingMode.HALF_UP));
    }

    /** Q-509: hợp đồng nháp mức khác Chăm sóc đặc biệt không đăng ký được phụ phí chăm sóc. */
    @Test
    void Q_509_supplementOnBasicContract_rejected() throws Exception {
        long residentId = residentWithRepresentative();
        long sonde = service("CARE_SUPPLEMENT", "Nuôi ăn qua sonde", null, 1_000_000);
        ObjectNode body = body(residentId);
        ((ArrayNode) body.get("services")).add(line(sonde));
        user.set(office.user());
        assertThat(createRaw(body)
                        .andExpect(status().is(422))
                        .andReturn()
                        .getResponse()
                        .getContentAsString())
                .contains("CARE_SUPPLEMENT_REQUIRES_SPECIAL");
    }

    @org.springframework.beans.factory.annotation.Autowired
    private com.eldercare.backend.support.fake.admission.FakeDayCareAttendance attendance;

    private List<JsonNode> sources(long residentId, String type, LocalDate from, LocalDate to) throws Exception {
        user.set(office.user());
        var body = JSON.readTree(mvc.perform(get("/api/v1/costs/billing-sources")
                        .param("residentId", String.valueOf(residentId))
                        .param("type", type)
                        .param("from", from.toString())
                        .param("to", to.toString()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
        var result = new ArrayList<JsonNode>();
        body.forEach(result::add);
        return result;
    }

    private BigDecimal billOne(long residentId, String sourceType, String sourceId, String billingUnit)
            throws Exception {
        user.set(office.user());
        var created = JSON.readTree(mvc.perform(post("/api/v1/costs/items/from-events")
                        .header("Idempotency-Key", java.util.UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"residentId\":%d,\"sourceType\":\"%s\",\"sourceUnits\":[{\"sourceId\":\"%s\",\"billingUnit\":\"%s\"}]}"
                                        .formatted(residentId, sourceType, sourceId, billingUnit)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
        assertThat(created.get("succeededIds")).as(created.toString()).hasSize(1);
        return jdbc.queryForObject(
                "SELECT amount FROM cost_item WHERE id = ?",
                BigDecimal.class,
                created.get("succeededIds").get(0).asLong());
    }

    /** Q-464 (3), Q-459: nội trú dài hạn giá tháng, dòng chăm sóc có hiệu lực cả tháng thu một khoản trọn giá tháng. */
    @Test
    void Q_464_longTermContract_careBilledWholeMonth() throws Exception {
        long residentId = residentWithRepresentative();
        LocalDate start = today();
        activeContract(residentId, body(residentId));
        // Khoản cả tháng mang ngày tính phí đầu tiên; ngày đó phải qua rồi mới lập được (không lập trước kỳ cuối)
        noonOf(start.plusDays(1));

        var month = java.time.YearMonth.from(start);
        String monthId = residentId + ":" + month;
        var units = sources(residentId, "RESIDENCY_DAY", start, start).stream()
                .filter(s -> s.get("sourceId").asString().equals(monthId))
                .map(s -> s.get("billingUnit").asString())
                .toList();
        assertThat(units).contains("MONTH:" + basicCare).doesNotContain("DAY:" + basicCare);

        assertThat(billOne(residentId, "RESIDENCY_DAY", monthId, "MONTH:" + basicCare))
                .isEqualByComparingTo(BigDecimal.valueOf(5_000_000));
    }

    /**
     * Q-464 (3), BR-M11-09: bán trú giá tháng, phí chăm sóc theo mức chia theo số buổi có lịch của tháng (bỏ ngày khu nghỉ),
     * kèm hệ số có mặt; đơn vị {@code SESSION:<dịch vụ>}.
     */
    @Test
    void Q_464_dayCareMonthlyContract_careSplitByScheduledSessions() throws Exception {
        long residentId = residentWithRepresentative();
        String name = "Buổi bán trú tháng " + System.nanoTime();
        jdbc.update(
                M02Sql.INSERT_SERVICE, name, M02Sql.attributes("DAY_CARE_SESSION", "tháng", "MONTH", null, null, null));
        long dayCare = jdbc.queryForObject(M02Sql.SERVICE_ID, Long.class, name);
        jdbc.update(
                "INSERT INTO price_version (service_id, unit_price, effective_from) VALUES (?, 3500000, '2020-01-01')",
                dayCare);
        // Ngày đầu tháng: buổi đầu tiên có lịch, không phải buổi cuối tháng (buổi cuối nhận phần dư làm tròn).
        // Hôm nay là ngày 1 thì buổi chưa kết thúc, chưa có nguồn phí: lấy ngày đầu tháng trước.
        LocalDate start = today().minusDays(1).withDayOfMonth(1);
        ObjectNode body = body(residentId);
        body.put("residenceType", "DAY_CARE");
        body.remove("roomTypeId");
        body.put("startDate", start.toString());
        ((ArrayNode) body.get("services")).add(line(dayCare));
        ObjectNode schedule = body.putArray("arrivalSchedule").addObject();
        schedule.put("dayOfWeek", start.getDayOfWeek().getValue());
        schedule.put("arrivalTime", "08:00");
        schedule.put("departureTime", "16:00");
        activeContract(residentId, body);
        attendance.reset().attendance(residentId, start, 1, com.eldercare.backend.admission.api.dto.Attendance.PRESENT);

        String sessionId = residentId + ":" + start + ":1";
        var units = sources(residentId, "DAY_CARE_SESSION", start, start).stream()
                .filter(s -> s.get("sourceId").asString().equals(sessionId))
                .map(s -> s.get("billingUnit").asString())
                .toList();
        assertThat(units).contains("SESSION:" + basicCare);

        int scheduled = 0;
        for (var d = start; d.getMonth() == start.getMonth(); d = d.plusWeeks(1))
            if (jdbc.queryForObject(
                            "SELECT COUNT(*) FROM absence WHERE active_date = ?",
                            Integer.class,
                            java.sql.Date.valueOf(d))
                    == 0) scheduled++;
        assertThat(billOne(residentId, "DAY_CARE_SESSION", sessionId, "SESSION:" + basicCare))
                .isEqualByComparingTo(BigDecimal.valueOf(5_000_000)
                        .divide(BigDecimal.valueOf(scheduled), 0, java.math.RoundingMode.HALF_UP));
        attendance.reset();
    }
}
