package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

/**
 * 019 FR-008e (BR-M11-24, Q-464): bảng Hàng được phép mua gấp của từng bộ phận. Chỉ Quản lý viện thêm, sửa, ngừng, bật
 * lại; tên không trùng trong bộ phận; loại không có tài sản; hạn mức lớn hơn 0; Phụ trách bộ phận chỉ xem bảng bộ phận
 * mình, Kế toán và Quản lý viện xem tất cả.
 */
class BR_65_UrgentItemIT extends UrgentTestBase {

    @Test
    void managerAddsAnItemThatStartsActive() throws Exception {
        as(manager);
        createItem(itemBody(kitchen, "Gas bếp", "INGREDIENT", 500_000))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.maxAmount").value(500_000))
                .andExpect(jsonPath("$.departmentId").value(kitchen))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void onlyTheManagerManagesTheTable() throws Exception {
        as(kitchenLead);
        createItem(itemBody(kitchen, "Gas bếp", "INGREDIENT", 500_000)).andExpect(status().isForbidden());
        as(accountant);
        createItem(itemBody(kitchen, "Gas bếp", "INGREDIENT", 500_000)).andExpect(status().isForbidden());
        long id = item(kitchen, "Muối", 100_000);
        as(kitchenLead);
        updateItem(id, "\"0\"", itemBody(kitchen, "Muối i-ốt", "INGREDIENT", 120_000))
                .andExpect(status().isForbidden());
        itemCommand(id, "deactivate", "\"0\"").andExpect(status().isForbidden());
    }

    @Test
    void theSameNameInOneDepartmentIsBlockedButAnotherDepartmentMayUseIt() throws Exception {
        item(kitchen, "Gas bếp", 500_000);
        as(manager);
        createItem(itemBody(kitchen, "Gas bếp", "INGREDIENT", 700_000))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("URGENT_ITEM_DUPLICATE"));
        createItem(itemBody(technical, "Gas bếp", "OTHER", 700_000)).andExpect(status().isCreated());
    }

    @Test
    void invalidValuesAreRejected() throws Exception {
        as(manager);
        createItem(itemBody(kitchen, "Máy tính", "ASSET", 500_000)).andExpect(status().isUnprocessableEntity());
        createItem(itemBody(kitchen, "Gạo", "INGREDIENT", 0)).andExpect(status().isUnprocessableEntity());
        createItem(itemBody(kitchen, "Gạo", "INGREDIENT", -5)).andExpect(status().isUnprocessableEntity());
        createItem(itemBody(kitchen, "  ", "INGREDIENT", 500_000)).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void editingNeedsTheCurrentVersionAndKeepsTheDepartment() throws Exception {
        long id = item(kitchen, "Gas bếp", 500_000);
        as(manager);
        updateItem(id, "\"7\"", itemBody(kitchen, "Gas bếp", "INGREDIENT", 600_000))
                .andExpect(status().isPreconditionFailed());
        updateItem(id, "\"0\"", itemBody(technical, "Gas bếp", "INGREDIENT", 600_000))
                .andExpect(status().isUnprocessableEntity());
        updateItem(id, "\"0\"", itemBody(kitchen, "Gas bếp 12 kg", "SERVICE", 650_000))
                .andExpect(status().isOk());
        var json = itemJson(id);
        assertThat(json.get("name").asText()).isEqualTo("Gas bếp 12 kg");
        assertThat(json.get("type").asText()).isEqualTo("SERVICE");
        assertThat(json.get("maxAmount").asLong()).isEqualTo(650_000);
        assertThat(json.get("version").asInt()).isEqualTo(1);
    }

    @Test
    void deactivatingAndReactivatingTogglesTheStatus() throws Exception {
        long id = item(kitchen, "Gas bếp", 500_000);
        as(manager);
        itemCommand(id, "activate", "\"0\"").andExpect(status().isConflict());
        itemCommand(id, "deactivate", "\"0\"").andExpect(status().isOk());
        assertThat(itemJson(id).get("status").asText()).isEqualTo("INACTIVE");
        itemCommand(id, "deactivate", "\"1\"").andExpect(status().isConflict());
        updateItem(id, "\"1\"", itemBody(kitchen, "Gas bếp", "INGREDIENT", 600_000))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("URGENT_ITEM_INACTIVE"));
        itemCommand(id, "activate", "\"1\"").andExpect(status().isOk());
        assertThat(itemJson(id).get("status").asText()).isEqualTo("ACTIVE");
    }

    @Test
    void leadsSeeOnlyTheirOwnDepartmentWhileAccountantAndManagerSeeAll() throws Exception {
        long kitchenItem = item(kitchen, "Gas bếp", 500_000);
        long technicalItem = item(technical, "Ống nước", 800_000);
        as(kitchenLead);
        var mine = JSON.readTree(listItems("")
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
        assertThat(mine)
                .extracting(n -> n.get("id").asLong())
                .contains(kitchenItem)
                .doesNotContain(technicalItem);
        as(accountant);
        var all = JSON.readTree(listItems("")
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
        assertThat(all).extracting(n -> n.get("id").asLong()).contains(kitchenItem, technicalItem);
        listItems("?departmentId=" + technical + "&status=ACTIVE").andExpect(status().isOk());
        as(kitchenStaff);
        listItems("").andExpect(status().isForbidden());
    }

    @Test
    void managerSeesWhichCommandsAnItemAllows() throws Exception {
        long id = item(kitchen, "Gas bếp", 500_000);
        assertThat(itemJson(id).get("allowedCommands"))
                .extracting(n -> n.asText())
                .containsExactlyInAnyOrder("update", "deactivate");
        as(manager);
        itemCommand(id, "deactivate", "\"0\"").andExpect(status().isOk());
        assertThat(itemJson(id).get("allowedCommands"))
                .extracting(n -> n.asText())
                .containsExactly("activate");
    }
}
