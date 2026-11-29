package com.eldercare.backend.billing;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.support.TestUsers;
import java.time.LocalDate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;

/**
 * 019 BF-18 (BR-M11-24, BR-M11-25; Q-464, Q-465): nền chung cho bảng Hàng được phép mua gấp, mua gấp theo bảng, đưa tiền
 * và tự ứng. Bảng do Quản lý viện lập; Phụ trách bộ phận Bếp ghi đã mua.
 */
abstract class UrgentTestBase extends ProcurementTestBase {
    static final String ITEMS = "/api/v1/procurement-urgent-items";

    String itemBody(long department, String name, String type, long maxAmount) {
        return "{\"departmentId\":" + department + ",\"name\":\"" + name + "\",\"type\":\"" + type + "\",\"maxAmount\":"
                + maxAmount + ",\"note\":\"Dùng khi hết hàng\"}";
    }

    ResultActions createItem(String body) throws Exception {
        return mvc.perform(post(ITEMS)
                .header("Idempotency-Key", "ui-" + TestUsers.nextId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    /** Mục Hiệu lực do Quản lý viện lập cho bộ phận; trả id. */
    long item(long department, String name, long maxAmount) throws Exception {
        as(manager);
        String json = createItem(itemBody(department, name, "INGREDIENT", maxAmount))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JSON.readTree(json).get("id").asLong();
    }

    ResultActions updateItem(long id, String ifMatch, String body) throws Exception {
        return mvc.perform(put(ITEMS + "/" + id)
                .header("If-Match", ifMatch)
                .header("Idempotency-Key", "uu-" + TestUsers.nextId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    ResultActions itemCommand(long id, String command, String ifMatch) throws Exception {
        return mvc.perform(post(ITEMS + "/" + id + "/" + command)
                .header("If-Match", ifMatch)
                .header("Idempotency-Key", "uc-" + TestUsers.nextId()));
    }

    ResultActions listItems(String query) throws Exception {
        return mvc.perform(get(ITEMS + query));
    }

    JsonNode itemJson(long id) throws Exception {
        as(manager);
        for (JsonNode node : JSON.readTree(listItems("")
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString())) if (node.get("id").asLong() == id) return node;
        throw new AssertionError("Không thấy mục " + id);
    }

    /** Yêu cầu nguyên liệu Bếp: gạo 50 × 30.000 = 1.500.000 và thịt 20 × 25.000 = 500.000, tổng 2.000.000. */
    String urgentBody(long department, long riceItem, long meatItem) {
        return "{\"departmentId\":" + department + ",\"type\":\"INGREDIENT\",\"reason\":\"Hết gạo và thịt\","
                + "\"neededOn\":\"2026-11-10\",\"lines\":["
                + "{\"name\":\"Gạo\",\"quantity\":50,\"estimatedUnitPrice\":30000,\"urgentItemId\":" + riceItem + "},"
                + "{\"name\":\"Thịt\",\"quantity\":20,\"estimatedUnitPrice\":25000,\"urgentItemId\":" + meatItem
                + "}]}";
    }

    /** Bảng bếp có gạo (tối đa 2.000.000) và thịt (tối đa 600.000); trả yêu cầu Nháp dùng cả hai. */
    long urgentDraft() throws Exception {
        long rice = item(kitchen, "Gạo " + System.nanoTime(), 2_000_000);
        long meat = item(kitchen, "Thịt " + System.nanoTime(), 600_000);
        as(kitchenLead);
        return created(urgentBody(kitchen, rice, meat));
    }

    String urgentPurchase(long actual, String reason, LocalDate on) {
        return "{\"actualAmount\":" + actual + ",\"purchasedOn\":\"" + on + "\",\"supplier\":\"Chợ Bến Thành\","
                + "\"reason\":\"" + reason + "\",\"receiptFileIds\":[" + receipt(kitchenLead) + "]}";
    }

    String urgentPurchase(long actual) {
        return urgentPurchase(actual, "Bếp hết gạo, không chờ duyệt được", time.today());
    }

    String advanceBody(long amount, LocalDate on, String method) {
        return "{\"advanceAmount\":" + amount + ",\"advancedOn\":\"" + on + "\",\"method\":\"" + method + "\"}";
    }

    String reimbursementBody(long amount, LocalDate on, String reason) {
        return "{\"reimbursedAmount\":" + amount + ",\"reimbursedOn\":\"" + on + "\",\"method\":\"BANK_TRANSFER\""
                + (reason == null ? "" : ",\"reason\":\"" + reason + "\"") + "}";
    }

    /** Yêu cầu Đã duyệt, bếp ghi đã mua và đánh dấu tự ứng (Chờ đối chiếu). */
    long selfAdvanced(long approvedAmount, long actual) throws Exception {
        long id = approved(approvedAmount);
        as(kitchenLead);
        String body = purchase(actual, kitchenLead).replaceFirst("\\{", "{\"selfAdvanced\":true,");
        command(id, "record-purchased", body).andExpect(status().isOk());
        return id;
    }
}
