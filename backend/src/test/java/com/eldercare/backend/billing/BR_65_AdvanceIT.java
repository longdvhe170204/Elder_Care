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
 * 019 FR-008f (BR-M11-25, Q-465): hai đường chi tiền. Tạm ứng: Kế toán ghi đã đưa tiền cho yêu cầu Đã duyệt. Tự ứng: Phụ
 * trách bộ phận đánh dấu khi ghi đã mua; khớp hoặc chấp nhận lệch thì sang Chờ thanh toán cho người mua, Kế toán xác nhận
 * đã thanh toán rồi mới Đã đối chiếu; tự ứng không có nhánh hoàn tiền.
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
    void aHandedOverRequestCannotBeMarkedSelfAdvanced() throws Exception {
        long id = approved(1_800_000);
        as(accountant);
        command(id, "record-advance", advanceBody(1_800_000, time.today(), "BANK_TRANSFER"))
                .andExpect(status().isOk());
        as(kitchenLead);
        command(id, "record-purchased", purchase(1_800_000, kitchenLead).replaceFirst("\\{", "{\"selfAdvanced\":true,"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ADVANCE_ALREADY_RECORDED"));
        command(id, "record-purchased", purchase(1_800_000, kitchenLead)).andExpect(status().isOk());
        assertThat((Boolean) row(id).get("self_advanced")).isFalse();
    }

    @Test
    void cancellingAfterTheHandoverTellsTheAccountantToCollectTheMoney() throws Exception {
        long id = approved(1_800_000);
        as(accountant);
        command(id, "record-advance", advanceBody(1_800_000, time.today(), "CASH"))
                .andExpect(status().isOk());
        as(kitchenLead);
        command(id, "cancel", "{\"reason\":\"Không cần mua nữa\"}").andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("CANCELLED");
        assertThat(recipients(id, "CANCELLED")).contains(new RecipientGroup.FacilityRole(Role.ACCOUNTANT));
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

    // ---- Tự ứng -------------------------------------------------------------------------------------------------

    @Test
    void aMatchedSelfAdvancedRequestWaitsForThePaymentToTheBuyerInsteadOfClosing() throws Exception {
        long id = selfAdvanced(1_800_000, 1_800_000);
        assertThat((Boolean) row(id).get("self_advanced")).isTrue();
        as(accountant);
        command(id, "confirm-match").andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("AWAITING_REIMBURSEMENT");
        assertThat(row(id).get("awaiting_reimbursement_at")).isNotNull();
        assertThat(commandsOf(id)).contains("confirm-reimbursement").doesNotContain("confirm-match");
    }

    @Test
    void aMatchedRequestThatWasNotSelfAdvancedStillClosesAtOnce() throws Exception {
        long id = purchased(1_800_000, 1_800_000);
        as(accountant);
        command(id, "confirm-match").andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("RECONCILED");
    }

    @Test
    void thePaymentToTheBuyerClosesTheRequestWithinTheRecordedAmount() throws Exception {
        long id = selfAdvanced(1_800_000, 1_800_000);
        as(accountant);
        command(id, "confirm-match").andExpect(status().isOk());
        command(id, "confirm-reimbursement", reimbursementBody(1_800_000, time.today(), null))
                .andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("RECONCILED");
        var row = row(id);
        assertThat(((Number) row.get("reimbursed_amount")).longValue()).isEqualTo(1_800_000);
        assertThat(row.get("reimbursement_method")).isEqualTo("BANK_TRANSFER");
        assertThat(((Number) row.get("reimbursed_by_staff_id")).longValue()).isEqualTo(accountant.staffId());
        assertThat(recipients(id, "RECONCILED")).isNotEmpty();
    }

    @Test
    void payingLessThanRecordedNeedsAReasonAndPayingMoreIsBlocked() throws Exception {
        long id = selfAdvanced(1_800_000, 1_800_000);
        as(accountant);
        command(id, "confirm-match").andExpect(status().isOk());
        command(id, "confirm-reimbursement", reimbursementBody(1_800_001, time.today(), "Dư"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("REIMBURSEMENT_ABOVE_ACTUAL"));
        command(id, "confirm-reimbursement", reimbursementBody(1_700_000, time.today(), null))
                .andExpect(status().isUnprocessableEntity());
        command(id, "confirm-reimbursement", reimbursementBody(0, time.today(), "Không"))
                .andExpect(status().isUnprocessableEntity());
        command(id, "confirm-reimbursement", reimbursementBody(1_700_000, time.today(), "Hóa đơn thực tế thấp hơn"))
                .andExpect(status().isOk());
        assertThat(((Number) row(id).get("reimbursed_amount")).longValue()).isEqualTo(1_700_000);
        assertThat(row(id).get("reimbursement_reason")).isEqualTo("Hóa đơn thực tế thấp hơn");
    }

    @Test
    void thePaymentDateCannotPrecedeThePurchaseNorBeInTheFuture() throws Exception {
        long id = selfAdvanced(1_800_000, 1_800_000);
        as(accountant);
        command(id, "confirm-match").andExpect(status().isOk());
        command(id, "confirm-reimbursement", reimbursementBody(1_800_000, LocalDate.of(2026, 11, 4), null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("REIMBURSEMENT_DATE_BEFORE_PURCHASE"));
        command(
                        id,
                        "confirm-reimbursement",
                        reimbursementBody(1_800_000, time.today().plusDays(1), null))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void onlyAnAccountantWhoDidNotRecordThePurchaseConfirmsThePayment() throws Exception {
        long id = selfAdvanced(1_800_000, 1_800_000);
        as(accountant);
        command(id, "confirm-match").andExpect(status().isOk());
        for (var who : new com.eldercare.backend.support.TestUsers.TestUser[] {kitchenLead, manager}) {
            as(who);
            command(id, "confirm-reimbursement", reimbursementBody(1_800_000, time.today(), null))
                    .andExpect(status().isForbidden());
        }
        as(accountant);
        command(id, "confirm-match").andExpect(status().isConflict());
        command(id, "confirm-reimbursement", reimbursementBody(1_800_000, time.today(), null))
                .andExpect(status().isOk());
        command(id, "confirm-reimbursement", reimbursementBody(1_800_000, time.today(), null))
                .andExpect(status().isConflict());
    }

    @Test
    void aSelfAdvancedDiscrepancyHasNoRefundBranchAndAcceptingItLeadsToThePayment() throws Exception {
        long id = selfAdvanced(1_800_000, 1_800_000);
        as(accountant);
        command(id, "record-discrepancy", "{\"reason\":\"Hóa đơn thấp hơn\",\"discrepancyAmount\":200000}")
                .andExpect(status().isOk());
        as(manager);
        command(id, "resolve-discrepancy", "{\"reason\":\"Hoàn tiền\",\"resolution\":\"REQUEST_REFUND\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("SELF_ADVANCED_NO_REFUND"));
        assertThat(stateOf(id)).isEqualTo("DISCREPANCY");
        command(id, "resolve-discrepancy", "{\"reason\":\"Chấp nhận\",\"resolution\":\"ACCEPT_DISCREPANCY\"}")
                .andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("AWAITING_REIMBURSEMENT");
        assertThat(row(id).get("awaiting_reimbursement_at")).isNotNull();
    }

    @Test
    void anAdvancedRequestKeepsTheRefundBranch() throws Exception {
        long id = approved(1_800_000);
        as(accountant);
        command(id, "record-advance", advanceBody(1_800_000, time.today(), "CASH"))
                .andExpect(status().isOk());
        as(kitchenLead);
        command(id, "record-purchased", purchase(1_800_000, kitchenLead)).andExpect(status().isOk());
        as(accountant);
        command(id, "record-discrepancy", "{\"reason\":\"Thừa tiền\",\"discrepancyAmount\":300000}")
                .andExpect(status().isOk());
        as(manager);
        command(id, "resolve-discrepancy", "{\"reason\":\"Hoàn lại\",\"resolution\":\"REQUEST_REFUND\"}")
                .andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("DISCREPANCY");
    }

    @Test
    void returningASelfAdvancedRequestOfTheManagerBasisClearsTheMark() throws Exception {
        long id = selfAdvanced(1_800_000, 1_800_000);
        as(accountant);
        command(id, "return-for-reconciliation", "{\"reason\":\"Thiếu hóa đơn\"}")
                .andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("APPROVED");
        assertThat((Boolean) row(id).get("self_advanced")).isFalse();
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
