package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.RecipientGroup;
import org.junit.jupiter.api.Test;

/**
 * 019 T005 (US7 kịch bản 4, 5; FR-008b, BR-M11-19, Q-293, Q-294; quickstart Q5 → Q7): Kế toán đối chiếu, người ghi đã mua
 * không tự đối chiếu; lệch thì Quản lý viện xử lý; trạng thái cuối khóa dòng.
 */
class BR_64_ReconciliationIT extends ProcurementTestBase {

    /**
     * BF-18 (2026-12-04): Kế toán đối chiếu ngay trên yêu cầu nên phản hồi trả ngày mua, nhà cung cấp, chứng từ; duyệt 0
     * đồng bị chặn (không chi thì Từ chối); ngày mua không sau hôm nay.
     */
    @Test
    void BF18_requestCarriesPurchaseDetailsAndRejectsZeroApprovalAndFutureDate() throws Exception {
        long zero = created(ingredientBody(kitchen));
        command(zero, "submit").andExpect(status().isOk());
        as(manager);
        command(zero, "approve", "{\"approvedAmount\":0,\"reason\":\"Không chi\"}")
                .andExpect(status().isUnprocessableEntity());

        long id = approved(1_800_000);
        as(kitchenLead);
        String future = time.today().plusDays(1).toString();
        command(id, "record-purchased", purchase(1_800_000, kitchenLead).replace("2026-11-05", future))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("PURCHASE_DATE_IN_FUTURE"));
        command(id, "record-purchased", purchase(1_800_000, kitchenLead)).andExpect(status().isOk());

        as(accountant);
        String row = "$[?(@.id==" + id + ")]";
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath(row + ".purchasedOn").value(org.hamcrest.Matchers.contains("2026-11-05")))
                .andExpect(jsonPath(row + ".supplier").value(org.hamcrest.Matchers.contains("Chợ Bến Thành")))
                .andExpect(jsonPath(row + ".receiptFileIds[*]").isNotEmpty());
    }

    @Test
    void Q7_discrepancyIsRecordedThenResolvedByManager() throws Exception {
        long id = purchased(1_800_000, 1_950_000);
        as(accountant);
        command(id, "record-discrepancy", "{\"reason\":\"Chứng từ 1.900.000\"}")
                .andExpect(status().isUnprocessableEntity());
        command(id, "record-discrepancy", "{\"reason\":\"Chứng từ 1.900.000\",\"discrepancyAmount\":50000}")
                .andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("DISCREPANCY");
        assertThat(recipients(id, "DISCREPANCY"))
                .containsExactly(new RecipientGroup.FacilityRole(Role.NURSING_HOME_MANAGER));

        as(otherAccountant);
        command(id, "resolve-discrepancy", "{\"reason\":\"x\",\"resolution\":\"ACCEPT_DISCREPANCY\"}")
                .andExpect(status().isForbidden());
        as(manager);
        command(id, "resolve-discrepancy", "{\"reason\":\"Chấp nhận\"}").andExpect(status().isUnprocessableEntity());
        command(id, "resolve-discrepancy", "{\"reason\":\"Yêu cầu hoàn 50.000\",\"resolution\":\"REQUEST_REFUND\"}")
                .andExpect(status().isOk());
        // Q-468: yêu cầu hoàn tiền thì yêu cầu ở lại Lệch cho tới khi Kế toán xác nhận đã hoàn
        assertThat(stateOf(id)).isEqualTo("DISCREPANCY");
        assertThat(jdbc.queryForObject(
                        "SELECT discrepancy_resolution FROM procurement_request WHERE id=?", String.class, id))
                .isEqualTo("REQUEST_REFUND");
        command(id, "resolve-discrepancy", "{\"reason\":\"Lần hai\",\"resolution\":\"ACCEPT_DISCREPANCY\"}")
                .andExpect(status().isConflict());
        command(id, "confirm-refund").andExpect(status().isForbidden());

        as(otherAccountant);
        command(id, "confirm-refund").andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("RECONCILED");
        assertThat(recipients(id, "RECONCILED"))
                .containsExactly(new RecipientGroup.Staff(kitchenLead.staffId(), "PROCUREMENT_REQUEST_CREATOR"));
        assertThat(jdbc.queryForObject(
                        "SELECT refund_confirmed_by_staff_id FROM procurement_request WHERE id=?", Long.class, id))
                .isEqualTo(otherAccountant.staffId());
    }

    @Test
    void Q468_acceptingTheDiscrepancyClosesTheRequestAtOnce() throws Exception {
        long id = purchased(1_800_000, 1_950_000);
        as(accountant);
        command(id, "record-discrepancy", "{\"reason\":\"Chứng từ 1.900.000\",\"discrepancyAmount\":50000}")
                .andExpect(status().isOk());
        as(manager);
        command(id, "resolve-discrepancy", "{\"reason\":\"Chấp nhận\",\"resolution\":\"ACCEPT_DISCREPANCY\"}")
                .andExpect(status().isOk());
        assertThat(stateOf(id)).isEqualTo("RECONCILED");
        as(accountant);
        command(id, "confirm-refund").andExpect(status().isConflict());
    }
}
