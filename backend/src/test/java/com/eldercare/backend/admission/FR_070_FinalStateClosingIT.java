package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.admission.internal.change.service.ResidencyChangeClosing;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * FR-065, FR-070 (lệnh Kết thúc lưu trú, Ghi nhận qua đời không bị chặn): khi người cao tuổi sang trạng thái cuối, mọi yêu
 * cầu thay đổi lưu trú đã ghi nhận được đóng; yêu cầu đã ở trạng thái cuối (ví dụ Từ chối) giữ nguyên chứ không làm hỏng
 * lệnh.
 */
@AutoConfigureMockMvc
@WithMockUser
class FR_070_FinalStateClosingIT extends ChangeTestBase {

    @Autowired
    ResidencyChangeClosing closing;

    @Autowired
    TransactionTemplate transactions;

    @Test
    void FR_070_closingWithARejectedRequest_closesTheOthers() throws Exception {
        Setup s = activeSetup();
        long rejected = createChange(request(
                        s.contractId(), "[\"CARE_LEVEL\"]", "{\"careLevel\": \"REGULAR\"}", today().plusDays(3)))
                .get("approvalRequestId")
                .asLong();
        submit(rejected);
        user.set(manager.user());
        generic(rejected, "reject", "{\"comment\":\"Chưa phù hợp\"}").andExpect(status().isOk());
        long pending = createChange(request(
                        s.contractId(),
                        "[\"DURATION\"]",
                        "{\"endDate\": \"%s\"}".formatted(today().plusDays(400)),
                        today().plusDays(3)))
                .get("approvalRequestId")
                .asLong();
        submit(pending);
        assertThat(requestStatus(rejected)).isEqualTo("REJECTED");

        transactions.executeWithoutResult(t -> closing.closeAll(s.residentId(), "FR-070"));

        assertThat(requestStatus(rejected)).isEqualTo("REJECTED");
        assertThat(requestStatus(pending)).isEqualTo("CANCELLED");
    }

    /** R15 (plan-bf08): phụ lục còn Chờ ký khi người cao tuổi sang trạng thái cuối chuyển Không áp dụng. */
    @Test
    void FR_070_pendingSignatureAddendum_becomesNotApplied() throws Exception {
        Setup s = activeSetup();
        long extra = service("ACTIVITY", "Giặt là riêng " + System.nanoTime(), null, 300_000);
        long approved = createApproveUnsigned(request(
                s.contractId(),
                "[\"SERVICE\"]",
                "{\"services\": [{\"serviceId\": " + extra + ", \"action\": \"ADD\"}]}",
                today().plusDays(3)));
        assertThat(addendumStatus(approved)).isEqualTo("PENDING_SIGNATURE");

        transactions.executeWithoutResult(t -> closing.closeAll(s.residentId(), "FR-070"));

        assertThat(requestStatus(approved)).isEqualTo("APPLY_FAILED");
        assertThat(addendumStatus(approved)).isEqualTo("NOT_APPLIED");
    }
}
