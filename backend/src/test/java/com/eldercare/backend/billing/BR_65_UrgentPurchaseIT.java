package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.RecipientGroup;
import org.junit.jupiter.api.Test;

/**
 * 019 FR-008e (BR-M11-24, Q-469): mua gấp trước khi duyệt chỉ khi mọi dòng thuộc bảng Hàng được phép mua gấp của đúng bộ
 * phận, còn Hiệu lực, trong hạn mức; có lý do, chứng từ; ngày mua không trước ngày lập, không sau hôm nay; số thực tế
 * bất kỳ (Q-543 bỏ CFG-M11-07). Thỏa thì mặc nhiên được duyệt theo bảng, là tự ứng, sang Chờ đối chiếu.
 */
class BR_65_UrgentPurchaseIT extends UrgentTestBase {

    private java.util.Map<String, Object> row(long id) {
        return jdbc.queryForMap(
                "SELECT approval_basis, self_advanced, approved_amount, urgent_reason, actual_amount, status"
                        + " FROM procurement_request WHERE id=?",
                id);
    }

    @Test
    void aDraftWithAllLinesInTheTableIsPreAuthorizedAndGoesStraightToReconciliation() throws Exception {
        long id = urgentDraft();
        command(id, "record-urgent-purchase", urgentPurchase(2_000_000)).andExpect(status().isOk());

        assertThat(stateOf(id)).isEqualTo("PENDING_RECONCILIATION");
        var row = row(id);
        assertThat(row.get("approval_basis")).isEqualTo("URGENT_LIST");
        assertThat((Boolean) row.get("self_advanced")).isTrue();
        assertThat(((Number) row.get("approved_amount")).longValue()).isEqualTo(2_000_000);
        assertThat(((Number) row.get("actual_amount")).longValue()).isEqualTo(2_000_000);
        assertThat(row.get("urgent_reason")).isEqualTo("Bếp hết gạo, không chờ duyệt được");
        assertThat(recipients(id, "PENDING_RECONCILIATION"))
                .containsExactlyInAnyOrder(
                        new RecipientGroup.FacilityRole(Role.ACCOUNTANT),
                        new RecipientGroup.FacilityRole(Role.NURSING_HOME_MANAGER));
    }

    @Test
    void aSubmittedRequestStillWaitingForApprovalCanBePurchasedUrgentlyToo() throws Exception {
        long id = urgentDraft();
        command(id, "submit").andExpect(status().isOk());
        command(id, "record-urgent-purchase", urgentPurchase(1_900_000)).andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("PENDING_RECONCILIATION");
    }

    @Test
    void theManagerCannotApproveOrRejectAfterwards() throws Exception {
        long id = urgentDraft();
        command(id, "submit").andExpect(status().isOk());
        command(id, "record-urgent-purchase", urgentPurchase(2_000_000)).andExpect(status().isOk());
        as(manager);
        command(id, "approve", "{}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("STATE_CHANGED"));
        command(id, "reject", "{\"reason\":\"Không đồng ý\"}").andExpect(status().isConflict());
        assertThat(stateOf(id)).isEqualTo("PENDING_RECONCILIATION");
    }

    @Test
    void aLineWithoutAnItemFromTheTableBlocksIt() throws Exception {
        as(kitchenLead);
        long id = created(ingredientBody(kitchen));
        command(id, "record-urgent-purchase", urgentPurchase(2_000_000))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("URGENT_ITEM_REQUIRED"));
        assertThat(stateOf(id)).isEqualTo("DRAFT");
    }

    @Test
    void anItemDeactivatedAfterThePlanBlocksIt() throws Exception {
        long id = urgentDraft();
        as(manager);
        long item = jdbc.queryForObject(
                "SELECT id FROM procurement_urgent_item WHERE department_id=? AND name LIKE 'Gạo%' ORDER BY id DESC LIMIT 1",
                Long.class, kitchen);
        itemCommand(item, "deactivate", "\"0\"").andExpect(status().isOk());
        as(kitchenLead);
        command(id, "record-urgent-purchase", urgentPurchase(2_000_000))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("URGENT_ITEM_INACTIVE"));
    }

    @Test
    void anItemOfAnotherDepartmentIsRefusedAlreadyWhenPlanning() throws Exception {
        long foreign = item(technical, "Ống nước " + System.nanoTime(), 5_000_000);
        long meat = item(kitchen, "Thịt " + System.nanoTime(), 600_000);
        as(kitchenLead);
        create(urgentBody(kitchen, foreign, meat))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("URGENT_ITEM_OTHER_DEPARTMENT"));
    }

    @Test
    void aLineAboveTheItemLimitIsRefusedWhenPlanning() throws Exception {
        long rice = item(kitchen, "Gạo " + System.nanoTime(), 1_000_000);
        long meat = item(kitchen, "Thịt " + System.nanoTime(), 600_000);
        as(kitchenLead);
        create(urgentBody(kitchen, rice, meat))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("URGENT_LIMIT_EXCEEDED"));
    }

    @Test
    void anUnknownItemIsRejected() throws Exception {
        long meat = item(kitchen, "Thịt " + System.nanoTime(), 600_000);
        as(kitchenLead);
        create(urgentBody(kitchen, 999_999_999L, meat)).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void assetsAreNeverBoughtUrgentlyFromTheTable() throws Exception {
        long rice = item(kitchen, "Gạo " + System.nanoTime(), 2_000_000);
        long meat = item(kitchen, "Thịt " + System.nanoTime(), 600_000);
        as(kitchenLead);
        create(urgentBody(kitchen, rice, meat).replace("\"INGREDIENT\"", "\"ASSET\""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ASSET_NOT_URGENT"));
    }

    @Test
    void Q543_anActualAmountAboveTheEstimateIsStillRecorded() throws Exception {
        long id = urgentDraft();
        command(id, "record-urgent-purchase", urgentPurchase(2_300_000)).andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("PENDING_RECONCILIATION");
    }

    @Test
    void aReasonAndAReceiptAreMandatory() throws Exception {
        long id = urgentDraft();
        command(id, "record-urgent-purchase", urgentPurchase(2_000_000, " ", time.today()))
                .andExpect(status().isUnprocessableEntity());
        command(
                        id,
                        "record-urgent-purchase",
                        "{\"actualAmount\":2000000,\"purchasedOn\":\"" + time.today()
                                + "\",\"supplier\":\"Chợ\",\"reason\":\"Hết gạo\",\"receiptFileIds\":[]}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("RECEIPT_REQUIRED"));
        assertThat(stateOf(id)).isEqualTo("DRAFT");
    }

    @Test
    void thePurchaseDateCannotPrecedeTheRequestNorBeInTheFuture() throws Exception {
        long id = urgentDraft();
        command(
                        id,
                        "record-urgent-purchase",
                        urgentPurchase(2_000_000, "Hết gạo", time.today().minusDays(1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("PURCHASE_DATE_BEFORE_REQUEST"));
        command(
                        id,
                        "record-urgent-purchase",
                        urgentPurchase(2_000_000, "Hết gạo", time.today().plusDays(1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("PURCHASE_DATE_IN_FUTURE"));
    }

    @Test
    void onlyTheDepartmentLeadMayRecordItAndNotOnAnApprovedRequest() throws Exception {
        long id = urgentDraft();
        as(kitchenStaff);
        command(id, "record-urgent-purchase", urgentPurchase(2_000_000)).andExpect(status().isForbidden());
        as(manager);
        command(id, "record-urgent-purchase", urgentPurchase(2_000_000)).andExpect(status().isForbidden());
        as(kitchenLead);
        command(id, "submit").andExpect(status().isOk());
        as(manager);
        command(id, "approve", "{}").andExpect(status().isOk());
        as(kitchenLead);
        command(id, "record-urgent-purchase", urgentPurchase(2_000_000))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("STATE_CHANGED"));
    }

    @Test
    void returningForReconciliationKeepsTheUrgentBasisAndTheSelfAdvancedMark() throws Exception {
        long id = urgentDraft();
        command(id, "record-urgent-purchase", urgentPurchase(2_000_000)).andExpect(status().isOk());
        as(accountant);
        command(id, "return-for-reconciliation", "{\"reason\":\"Thiếu trang hóa đơn\"}")
                .andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("APPROVED");
        var row = row(id);
        assertThat(row.get("approval_basis")).isEqualTo("URGENT_LIST");
        assertThat((Boolean) row.get("self_advanced")).isTrue();
        as(kitchenLead);
        command(id, "record-purchased", purchase(2_000_000, kitchenLead)).andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("PENDING_RECONCILIATION");
    }

    @Test
    void theListShowsTheBasisAndOffersTheUrgentCommandOnlyWhenEveryLineIsFromTheTable() throws Exception {
        long urgent = urgentDraft();
        as(kitchenLead);
        long plain = created(ingredientBody(kitchen));
        String json = mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        var all = JSON.readTree(json);
        for (var node : all) {
            long id = node.get("id").asLong();
            var commands = node.get("allowedCommands");
            if (id == urgent) assertThat(commands).extracting(n -> n.asText()).contains("record-urgent-purchase");
            if (id == plain) assertThat(commands).extracting(n -> n.asText()).doesNotContain("record-urgent-purchase");
        }
        command(urgent, "record-urgent-purchase", urgentPurchase(2_000_000)).andExpect(status().isOk());
        as(manager);
        var after =
                JSON.readTree(mvc.perform(get(URL)).andReturn().getResponse().getContentAsString());
        for (var node : after)
            if (node.get("id").asLong() == urgent) {
                assertThat(node.get("approvalBasis").asText()).isEqualTo("URGENT_LIST");
                assertThat(node.get("selfAdvanced").asBoolean()).isTrue();
                assertThat(node.get("urgentReason").asText()).isEqualTo("Bếp hết gạo, không chờ duyệt được");
            }
    }

    @Test
    void Q543_theAccountantPaysTheBuyerTheWholeActualAmountAfterMatching() throws Exception {
        long id = urgentDraft();
        command(id, "record-urgent-purchase", urgentPurchase(2_000_000)).andExpect(status().isOk());
        as(accountant);
        command(id, "confirm-match").andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("AWAITING_REIMBURSEMENT");
        command(id, "confirm-settlement", "{}").andExpect(status().isUnprocessableEntity());
        command(id, "confirm-settlement", settlement()).andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("RECONCILED");
        assertThat(jdbc.queryForObject("SELECT reimbursed_amount FROM procurement_request WHERE id=?", Long.class, id))
                .isEqualTo(2_000_000);
    }
}
