package com.eldercare.backend.billing.balance;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.support.TestUsers;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/**
 * Q-485 (chủ dự án chốt 2026-12-01): Kế toán không xem hợp đồng; sổ số dư trả số cần thu ban đầu của hợp đồng Hiệu lực
 * ({@code depositRequired}, {@code advanceRequired}) để form ghi nhận tiền nộp điền sẵn.
 */
class Q_485_InitialAmountsIT extends BalanceTestBase {

    @Test
    void Q_485_balance_showsDepositAndAdvanceOfActiveContract() throws Exception {
        long contractId = TestUsers.nextId();
        contracts.advance(contractId, BigDecimal.valueOf(9_000_000));
        long resident = signedContract(contractId, 12_000_000L);

        getAs(accountant, "/api/v1/residents/" + resident + "/balance")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.depositRequired").value(12_000_000))
                .andExpect(jsonPath("$.advanceRequired").value(9_000_000));
    }
}
