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
        long residentId = residentWithRepresentative();
        long sonde = service("CARE_SUPPLEMENT", "Nuôi ăn qua sonde", null, 1_000_000);
        LocalDate start = today().minusDays(3);
        ObjectNode body = body(residentId);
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
        assertThat(units).contains("DAY:" + basicCare, "DAY:" + sonde);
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
                                        .formatted(residentId, residentId, day, basicCare)))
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
}
