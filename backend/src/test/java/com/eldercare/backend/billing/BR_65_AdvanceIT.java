package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.RecipientGroup;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * 019 FR-008f (BR-M11-25, Q-470, Q-543): Kế toán ghi đã đưa tiền (tạm ứng) cho yêu cầu Đã duyệt; khi đối chiếu khớp thì
 * quyết toán ngay trong lệnh: chi nhiều hơn số tạm ứng thì trả thêm cho người mua, ít hơn thì ghi bộ phận đã hoàn lại.
 */
class BR_65_AdvanceIT extends UrgentTestBase {

    private Map<String, Object> row(long id) {
        return jdbc.queryForMap(
                "SELECT status, self_advanced, advance_amount, advance_on, advance_method, advance_recipient_staff_id,"
                        + " advance_recorded_by_staff_id, reimbursed_amount, reimbursed_on, reimbursement_method,"
                        + " reimbursement_reason, reimbursed_by_staff_id, awaiting_reimbursement_at"
                        + " FROM procurement_request WHERE id=?",
                id);
    }

    // ---- Tạm ứng: ghi đã đưa tiền ------------------------------------------------------------------------------

    @Test
    void theAccountantRecordsTheHandoverOnceOnAnApprovedRequest() throws Exception {
        long id = approved(1_800_000);
        as(accountant);
        command(id, "record-advance", advanceBody(1_800_000, time.today(), "CASH"))
                .andExpect(status().isOk());

        assertThat(stateOf(id)).isEqualTo("APPROVED");
        var row = row(id);
        assertThat(((Number) row.get("advance_amount")).longValue()).isEqualTo(1_800_000);
        assertThat(row.get("advance_method")).isEqualTo("CASH");
        assertThat(((Number) row.get("advance_recipient_staff_id")).longValue()).isEqualTo(kitchenLead.staffId());
        assertThat(((Number) row.get("advance_recorded_by_staff_id")).longValue())
                .isEqualTo(accountant.staffId());
        command(id, "record-advance", advanceBody(100_000, time.today(), "CASH"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ADVANCE_ALREADY_RECORDED"));
    }

    @Test
    void onlyTheAccountantMayRecordTheHandover() throws Exception {
        long id = approved(1_800_000);
        for (var who : new com.eldercare.backend.support.TestUsers.TestUser[] {kitchenLead, manager, kitchenStaff}) {
            as(who);
            command(id, "record-advance", advanceBody(1_800_000, time.today(), "CASH"))
                    .andExpect(status().isForbidden());
        }
        assertThat(row(id).get("advance_amount")).isNull();
    }

    @Test
    void theHandoverCannotExceedTheApprovedAmountNorPrecedeTheApprovalNorBeInTheFuture() throws Exception {
        long id = approved(1_800_000);
        as(accountant);
        command(id, "record-advance", advanceBody(1_800_001, time.today(), "CASH"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ADVANCE_ABOVE_APPROVED"));
        command(id, "record-advance", advanceBody(1_000_000, time.today().minusDays(1), "CASH"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ADVANCE_DATE_BEFORE_APPROVAL"));
        command(id, "record-advance", advanceBody(1_000_000, time.today().plusDays(1), "CASH"))
                .andExpect(status().isUnprocessableEntity());
        command(id, "record-advance", advanceBody(0, time.today(), "CASH")).andExpect(status().isUnprocessableEntity());
        command(id, "record-advance", advanceBody(1_000_000, time.today(), "CHEQUE"))
                .andExpect(status().isUnprocessableEntity());
        assertThat(row(id).get("advance_amount")).isNull();
    }

    @Test
    void theHandoverOnlyExistsOnAnApprovedRequest() throws Exception {
        as(kitchenLead);
        long draft = created(ingredientBody(kitchen));
        as(accountant);
        command(draft, "record-advance", advanceBody(1_000_000, time.today(), "CASH"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("STATE_CHANGED"));
        long bought = purchased(1_800_000, 1_800_000);
        as(accountant);
        command(bought, "record-advance", advanceBody(1_000_000, time.today(), "CASH"))
                .andExpect(status().isConflict());
    }

    @Test
    void cancellingAfterTheHandoverWaitsUntilTheAccountantGetsTheMoneyBack() throws Exception {
        long id = approved(1_800_000);
        as(accountant);
        command(id, "record-advance", advanceBody(1_800_000, time.today(), "CASH"))
                .andExpect(status().isOk());
        as(kitchenLead);
        command(id, "cancel", "{\"reason\":\"Không cần mua nữa\"}").andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("AWAITING_REIMBURSEMENT");
        assertThat(recipients(id, "AWAITING_REIMBURSEMENT")).contains(new RecipientGroup.FacilityRole(Role.ACCOUNTANT));
        as(accountant);
        assertThat(commandsOf(id)).containsExactly("confirm-settlement");
        command(id, "confirm-settlement", settlement(time.today(), "CASH")).andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("CANCELLED");
        assertThat(jdbc.queryForObject("SELECT refunded_amount FROM procurement_request WHERE id=?", Long.class, id))
                .isEqualTo(1_800_000);
    }

    @Test
    void theListShowsTheHandoverAndOffersItToTheAccountantOnce() throws Exception {
        long id = approved(1_800_000);
        as(accountant);
        assertThat(commandsOf(id)).contains("record-advance");
        command(id, "record-advance", advanceBody(1_800_000, time.today(), "CASH"))
                .andExpect(status().isOk());
        assertThat(commandsOf(id)).doesNotContain("record-advance");
        var node = requestJson(id);
        assertThat(node.get("advance").get("amount").asLong()).isEqualTo(1_800_000);
        assertThat(node.get("advance").get("method").asText()).isEqualTo("CASH");
        assertThat(node.get("advance").get("recipientStaffId").asLong()).isEqualTo(kitchenLead.staffId());
        as(kitchenLead);
        assertThat(commandsOf(id)).doesNotContain("record-advance");
    }

    // ---- Đối chiếu và quyết toán trong một lệnh (Q-543) -----------------------------------------------------------

    private long advancedAndBought(long advance, long actual) throws Exception {
        long id = approved(1_800_000);
        as(accountant);
        command(id, "record-advance", advanceBody(advance, time.today(), "CASH"))
                .andExpect(status().isOk());
        as(kitchenLead);
        command(id, "record-purchased", purchase(actual, kitchenLead)).andExpect(status().isOk());
        as(accountant);
        return id;
    }

    @Test
    void Q543_aNormalPurchaseWithoutAnAdvanceIsPaidBackToTheBuyerAfterMatching() throws Exception {
        long id = purchased(1_800_000, 1_800_000);
        as(accountant);
        // Q-543: người đi mua đã trả tiền hàng; khớp xong chờ Kế toán trả lại toàn bộ
        command(id, "confirm-match").andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("AWAITING_REIMBURSEMENT");
        assertThat(row(id).get("reimbursed_amount")).isNull();
        assertThat(recipients(id, "AWAITING_REIMBURSEMENT")).isNotEmpty();
        command(id, "confirm-settlement", settlement()).andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("RECONCILED");
        assertThat(((Number) row(id).get("reimbursed_amount")).longValue()).isEqualTo(1_800_000);
        assertThat(requestJson(id).get("reimbursement").get("amount").asLong()).isEqualTo(1_800_000);
    }

    @Test
    void Q543_spendingMoreThanTheAdvancePaysTheBuyerTheDifference() throws Exception {
        long id = advancedAndBought(1_500_000, 1_800_000);
        command(id, "confirm-match").andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("AWAITING_REIMBURSEMENT");
        command(id, "confirm-settlement", settlement()).andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("RECONCILED");
        assertThat(((Number) row(id).get("reimbursed_amount")).longValue()).isEqualTo(300_000);
    }

    @Test
    void Q543_spendingLessThanTheAdvanceRecordsTheRefund() throws Exception {
        long id = advancedAndBought(1_800_000, 1_500_000);
        command(id, "confirm-match").andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("AWAITING_REIMBURSEMENT");
        command(id, "confirm-settlement", settlement(time.today(), "CASH")).andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("RECONCILED");
        var saved = jdbc.queryForMap(
                "SELECT refunded_amount, refund_method, refund_confirmed_by_staff_id, reimbursed_amount"
                        + " FROM procurement_request WHERE id=?",
                id);
        assertThat(((Number) saved.get("refunded_amount")).longValue()).isEqualTo(300_000);
        assertThat(saved.get("refund_method")).isEqualTo("CASH");
        assertThat(((Number) saved.get("refund_confirmed_by_staff_id")).longValue())
                .isEqualTo(accountant.staffId());
        assertThat(saved.get("reimbursed_amount")).isNull();
        var refund = requestJson(id).get("refund");
        assertThat(refund.get("amount").asLong()).isEqualTo(300_000);
        assertThat(refund.get("method").asText()).isEqualTo("CASH");
    }

    @Test
    void Q543_spendingExactlyTheAdvanceNeedsNoSettlement() throws Exception {
        long id = advancedAndBought(1_800_000, 1_800_000);
        command(id, "confirm-match").andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("RECONCILED");
        assertThat(row(id).get("reimbursed_amount")).isNull();
    }

    @Test
    void Q543_theSettlementDateCannotPrecedeThePurchaseNorBeInTheFutureAndNeedsAMethod() throws Exception {
        long id = advancedAndBought(1_500_000, 1_800_000);
        command(id, "confirm-match").andExpect(status().isOk());
        command(id, "confirm-settlement", settlement(LocalDate.of(2026, 11, 4), "BANK_TRANSFER"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("SETTLEMENT_DATE_BEFORE_PURCHASE"));
        command(id, "confirm-settlement", settlement(time.today().plusDays(1), "BANK_TRANSFER"))
                .andExpect(status().isUnprocessableEntity());
        command(id, "confirm-settlement", settlement(time.today(), "CHEQUE"))
                .andExpect(status().isUnprocessableEntity());
        assertThat(stateOf(id)).isEqualTo("AWAITING_REIMBURSEMENT");
    }

    @Test
    void Q543_onlyAnAccountantWhoDidNotRecordThePurchaseConfirmsTheMatchOnce() throws Exception {
        long id = purchased(1_800_000, 1_800_000);
        as(manager);
        command(id, "confirm-match").andExpect(status().isForbidden());
        as(accountant);
        assertThat(commandsOf(id)).containsExactly("confirm-match", "return-for-reconciliation");
        command(id, "confirm-match").andExpect(status().isOk());
        command(id, "confirm-match").andExpect(status().isConflict());
        assertThat(commandsOf(id)).containsExactly("confirm-settlement");
        command(id, "confirm-settlement", settlement()).andExpect(status().isOk());
        assertThat(commandsOf(id)).isEmpty();
    }

    // ---- Tiện ích -----------------------------------------------------------------------------------------------

    private tools.jackson.databind.JsonNode requestJson(long id) throws Exception {
        var all = JSON.readTree(mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
        for (var node : all) if (node.get("id").asLong() == id) return node;
        throw new AssertionError("Không thấy yêu cầu " + id);
    }

    private java.util.List<String> commandsOf(long id) throws Exception {
        var out = new java.util.ArrayList<String>();
        requestJson(id).get("allowedCommands").forEach(n -> out.add(n.asText()));
        return out;
    }
}
