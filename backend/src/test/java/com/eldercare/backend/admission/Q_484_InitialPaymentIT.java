package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.admission.api.ContractReadApi;
import com.eldercare.backend.admission.api.dto.DepositStatus;
import com.eldercare.backend.admission.internal.application.service.AdmissionContractConditions;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.resident.api.dto.Condition;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import tools.jackson.databind.JsonNode;

/**
 * Q-484 (chủ dự án chốt 2026-12-01): điều kiện tiền ban đầu của Hoàn tất tiếp nhận gồm đặt cọc Đã đáp ứng và số dư không nhỏ
 * hơn ứng trước tháng đầu (một tháng phí cố định không gồm phụ phí chăm sóc); {@code GET /contracts/{id}/deposit} trả
 * {@code advanceAmount}.
 */
@AutoConfigureMockMvc
@WithMockUser
class Q_484_InitialPaymentIT extends ContractTestBase {

    @Autowired
    AdmissionContractConditions conditions;

    @Autowired
    ContractReadApi contractReads;

    @Test
    void Q_484_admission_needsDepositAndAdvance() throws Exception {
        long residentId = residentWithRepresentative();
        long id = activeContract(residentId, body(residentId));

        user.set(office.user());
        JsonNode deposit = JSON.readTree(mvc.perform(get("/api/v1/contracts/" + id + "/deposit"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
        long advance = deposit.get("advanceAmount").asLong();
        assertThat(advance)
                .as("hợp đồng chỉ có phí chăm sóc theo mức 5.000.000 đ/tháng")
                .isEqualTo(5_000_000L)
                .isEqualTo(deposit.get("requiredAmount").asLong());

        deposits.status(id, DepositStatus.SATISFIED);
        deposits.balance(residentId, 2_000_000L);
        assertThat(conditions.unmet(residentId, time.now()))
                .filteredOn(c -> AdmissionContractConditions.DEPOSIT.equals(c.code()))
                .extracting(Condition::description)
                .containsExactly("Số dư còn thiếu 3.000.000 đ tiền ứng trước tháng đầu");

        deposits.balance(residentId, advance);
        assertThat(conditions.unmet(residentId, time.now()))
                .extracting(Condition::code)
                .doesNotContain(AdmissionContractConditions.DEPOSIT);

        deposits.status(id, DepositStatus.NOT_SATISFIED);
        assertThat(conditions.unmet(residentId, time.now()))
                .filteredOn(c -> AdmissionContractConditions.DEPOSIT.equals(c.code()))
                .extracting(Condition::description)
                .containsExactly("Đặt cọc chưa đáp ứng");
    }

    /** Q-485: Kế toán không đọc hợp đồng; ứng trước đưa sang 017 qua {@link ContractReadApi#advanceAmount}. */
    @Test
    void Q_485_accountant_cannotReadContract_advanceFromReadApi() throws Exception {
        long residentId = residentWithRepresentative();
        long id = activeContract(residentId, body(residentId));

        user.set(users.staff(Role.ACCOUNTANT).user());
        mvc.perform(get("/api/v1/contracts/" + id + "/deposit")).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/contracts?residentId=" + residentId)).andExpect(status().isForbidden());

        assertThat(contractReads.advanceAmount(id))
                .hasValueSatisfying(a -> assertThat(a.longValueExact()).isEqualTo(5_000_000L));
    }
}
