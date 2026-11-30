package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.time.BusinessTime;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import tools.jackson.databind.JsonNode;

/**
 * 004 FR-034 (bổ sung 2026-11-29, màn Dịch vụ, đơn giá): danh mục dịch vụ trả thêm đơn giá hiện hành (phiên bản đơn giá
 * hiệu lực hôm nay) và ngày bắt đầu áp dụng; dịch vụ chưa có phiên bản hiệu lực hôm nay thì không có hai trường này.
 */
@AutoConfigureMockMvc
@WithMockUser
class FR_034_ServiceCurrentPriceIT extends ContractTestBase {

    @Autowired
    BusinessTime time;

    private long service(String label) {
        String name = label + " " + UUID.randomUUID();
        jdbc.update(M02Sql.INSERT_SERVICE, name, M02Sql.attributes("MEDICAL_ESCORT", "lần", "OCCURRENCE", null));
        return jdbc.queryForObject(M02Sql.SERVICE_ID, Long.class, name);
    }

    private void version(long serviceId, int price, LocalDate from, LocalDate to) {
        jdbc.update(
                "INSERT INTO price_version (service_id, unit_price, effective_from, effective_to, referenced)"
                        + " VALUES (?, ?, ?, ?, FALSE)",
                serviceId,
                price,
                from,
                to);
    }

    private JsonNode listed(long id) throws Exception {
        JsonNode all = JSON.readTree(mvc.perform(get("/api/v1/services"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
        for (JsonNode item : all) if (item.get("id").asLong() == id) return item;
        throw new AssertionError("Không thấy dịch vụ " + id + " trong danh mục");
    }

    @Test
    void currentPrice_isTheVersionEffectiveToday_withItsStartDate() throws Exception {
        LocalDate today = time.today();
        long id = service("Đưa đi khám");
        version(id, 280_000, today.minusDays(100), today.minusDays(1));
        version(id, 300_000, today, null);
        user.set(manager.user());

        JsonNode service = listed(id);

        assertThat(service.get("currentUnitPrice").asLong()).isEqualTo(300_000);
        assertThat(service.get("currentPriceFrom").asText()).isEqualTo(today.toString());
    }

    @Test
    void currentPrice_isAbsent_whenOnlyAFutureVersionExists() throws Exception {
        LocalDate today = time.today();
        long future = service("Chỉ có giá tương lai");
        version(future, 320_000, today.plusDays(10), null);
        long none = service("Chưa có giá");
        user.set(manager.user());

        assertThat(listed(future).has("currentUnitPrice")).isFalse();
        assertThat(listed(none).has("currentUnitPrice")).isFalse();
        assertThat(listed(none).has("currentPriceFrom")).isFalse();
    }
}
