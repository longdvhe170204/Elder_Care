package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.node.ObjectNode;

/**
 * Q-482 (chủ dự án chốt 2026-11-30): bỏ Chờ ký; lập hợp đồng xong thì Ghi nhận đã ký (Nháp → Hiệu lực) kèm bản scan, các
 * kiểm trước đây của Gửi ký chạy ở lệnh này; sổ cọc mở khi hợp đồng Hiệu lực; xuất bản hợp đồng PDF để in, ký.
 */
@AutoConfigureMockMvc
@WithMockUser
class Q_482_ContractSigningIT extends ContractTestBase {

    @Test
    void Q_482_recordSigned_fromDraft_makesActive_andOpensDepositLedger() throws Exception {
        long residentId = residentWithRepresentative();
        long id = createDraft(residentId);
        assertThat(contract(id).get("allowedCommands").toString())
                .contains("record-signed")
                .doesNotContain("send-for-signature");
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM resident_balance WHERE resident_id = ?", Integer.class, residentId))
                .as("chưa mở sổ khi hợp đồng còn Nháp")
                .isZero();

        bedForSigning(residentId);
        recordSignedRaw(id, signedBody(residentId, today())).andExpect(status().isOk());

        assertThat(contractStatus(id)).isEqualTo("ACTIVE");
        assertThat(jdbc.queryForObject(
                        "SELECT opening_contract_id FROM resident_balance WHERE resident_id = ?",
                        Long.class,
                        residentId))
                .isEqualTo(id);
    }

    @Test
    void Q_482_nonStandardTermsNotApproved_blockRecordSignedAndDocument() throws Exception {
        long residentId = residentWithRepresentative();
        ObjectNode body = body(residentId);
        ((ObjectNode) body.get("services").get(0)).put("customUnitPrice", 1000);
        long id = create(body).get("contract").get("id").asLong();
        bedForSigning(residentId);

        MvcResult signed = recordSignedRaw(id, signedBody(residentId, today()))
                .andExpect(status().isConflict())
                .andReturn();
        assertThat(unmetCodes(signed)).contains("TERMS_APPROVAL_REQUIRED");
        MvcResult printed = documentRaw(id).andExpect(status().isConflict()).andReturn();
        assertThat(unmetCodes(printed)).contains("TERMS_APPROVAL_REQUIRED");
        assertThat(contractStatus(id)).isEqualTo("DRAFT");
    }

    @Test
    void Q_482_document_isPdf_forDraftAndActive_notForCancelled() throws Exception {
        long residentId = residentWithRepresentative();
        long id = createDraft(residentId);

        byte[] draft = documentRaw(id)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        assertThat(new String(draft, 0, 5)).isEqualTo("%PDF-");

        bedForSigning(residentId);
        recordSignedRaw(id, signedBody(residentId, today())).andExpect(status().isOk());
        printable(id);

        long cancelled = createDraft(residentWithRepresentative());
        commandWithReason(cancelled, "cancel", "Lập lại").andExpect(status().isOk());
        documentRaw(cancelled)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("INVALID_TRANSITION"));
    }
}
