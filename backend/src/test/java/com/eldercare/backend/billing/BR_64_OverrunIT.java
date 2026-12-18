package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.RecipientGroup;
import org.junit.jupiter.api.Test;

/**
 * 019 T005 (US7 kịch bản 3; FR-008a, BR-M11-18, Q-543; quickstart Q4): ghi đã mua cần chứng từ; số thực tế vượt số được
 * duyệt vẫn ghi được, không cần lý do, không chờ Quản lý viện; không tạm ứng thì viện trả thẳng nhà cung cấp,
 * Kế toán xác nhận khớp không cần nhập thêm.
 */
class BR_64_OverrunIT extends ProcurementTestBase {

    private String withReason(String body, String reason) {
        return body.replaceFirst("\\{", "{\"reason\":\"" + reason + "\",");
    }

    @Test
    void Q4_withinLimitMovesToReconciliationWithoutExcessMark() throws Exception {
        long id = approved(1_800_000);
        as(kitchenLead);
        command(id, "record-purchased", purchase(1_980_000, kitchenLead)).andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("PENDING_RECONCILIATION");
        assertThat(jdbc.queryForMap(
                        "SELECT actual_amount, supplier, purchase_recorded_by_staff_id, excess_reason"
                                + " FROM procurement_request WHERE id=?",
                        id))
                .containsEntry("supplier", "Chợ Bến Thành")
                .containsEntry("purchase_recorded_by_staff_id", kitchenLead.staffId())
                .containsEntry("excess_reason", null);
        assertThat(recipients(id, "PENDING_RECONCILIATION"))
                .containsExactly(new RecipientGroup.FacilityRole(Role.ACCOUNTANT));
    }

    @Test
    void Q543_overrunIsRecordedWithoutAReasonAndTheAccountantMatchesDirectly() throws Exception {
        long id = approved(1_800_000);
        as(kitchenLead);
        command(id, "record-purchased", purchase(2_100_000, kitchenLead)).andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("PENDING_RECONCILIATION");
        assertThat(recipients(id, "PENDING_RECONCILIATION"))
                .containsExactly(new RecipientGroup.FacilityRole(Role.ACCOUNTANT));

        as(accountant);
        command(id, "confirm-match").andExpect(status().isOk());
        // Q-543: người đi mua đã trả tiền hàng, Kế toán trả lại toàn bộ ở bước quyết toán
        assertThat(stateOf(id)).isEqualTo("AWAITING_REIMBURSEMENT");
        command(id, "confirm-settlement", settlement()).andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("RECONCILED");
        assertThat(jdbc.queryForObject("SELECT reimbursed_amount FROM procurement_request WHERE id=?", Long.class, id))
                .isEqualTo(2_100_000);
    }

    @Test
    void Q543_theExcessApprovalCommandIsGone() throws Exception {
        long id = purchased(1_800_000, 2_100_000);
        as(manager);
        command(id, "approve-excess", "{\"reason\":\"Chấp nhận\"}").andExpect(status().isNotFound());
    }
}
