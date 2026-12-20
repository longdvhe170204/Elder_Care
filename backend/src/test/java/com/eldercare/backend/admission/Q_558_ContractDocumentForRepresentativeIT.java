package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.support.TestUsers.TestUser;
import com.eldercare.backend.support.fake.administration.FakeFamilyRelationships;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Q-558 (D chốt 2026-12-18): người đại diện hiệu lực tải được bản hợp đồng PDF (FR-020a) để xem trên app người thân;
 * người thân không phải người đại diện bị chặn; hợp đồng còn Nháp thì người đại diện không thấy (404).
 */
@AutoConfigureMockMvc
@WithMockUser
class Q_558_ContractDocumentForRepresentativeIT extends ContractTestBase {

    private final Map<Long, TestUser> accounts = new HashMap<>();

    // Phạm vi quan hệ của lớp quyền lấy từ bản giả SPI (TestUsers); quan hệ thật (RelationshipFixtures) cho 012
    @Autowired
    FakeFamilyRelationships families;

    private ResultActions documentAs(long familyMemberId, long contractId, boolean representative) throws Exception {
        long residentId = jdbc.queryForObject("SELECT resident_id FROM contract WHERE id = ?", Long.class, contractId);
        long relationship = families.relate(familyMemberId, residentId);
        if (representative) {
            families.representative(relationship);
        }
        user.set(accounts.computeIfAbsent(familyMemberId, users::family).user());
        return mvc.perform(get("/api/v1/contracts/" + contractId + "/document"));
    }

    @Test
    void Q_558_representative_downloadsSignedContractPdf() throws Exception {
        long residentId = residentWithRepresentative();
        long id = createDraft(residentId);
        bedForSigning(residentId);
        recordSignedRaw(id, signedBody(residentId, today())).andExpect(status().isOk());

        byte[] pdf = documentAs(representativeOf(residentId), id, true)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
    }

    @Test
    void Q_558_otherRelative_forbidden() throws Exception {
        long residentId = residentWithRepresentative();
        long id = createDraft(residentId);
        bedForSigning(residentId);
        recordSignedRaw(id, signedBody(residentId, today())).andExpect(status().isOk());
        long other = family().familyMember("Người thân khác " + residentId, "0908" + residentId % 1_000_000);
        family().relate(other, residentId, 2, false, false);

        documentAs(other, id, false).andExpect(status().isForbidden());
    }

    @Test
    void Q_558_representative_draftContract_notFound() throws Exception {
        long residentId = residentWithRepresentative();
        long id = createDraft(residentId);

        documentAs(representativeOf(residentId), id, true).andExpect(status().isNotFound());
    }
}
