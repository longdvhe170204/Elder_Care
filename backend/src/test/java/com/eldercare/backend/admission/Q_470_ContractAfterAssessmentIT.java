package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.resident.api.dto.CareLevel;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Q-470, Q-471 (chủ dự án chốt 2026-11-30; 004 FR-025, FR-030): hợp đồng chỉ lập được khi người cao tuổi đã có lần đánh giá
 * Đã xác nhận, mức của hợp đồng là mức chăm sóc hiện hành; khoản cần đặt cọc do hệ thống tính (CFG-M02-19 tháng × phí cố
 * định một tháng), lựa chọn "không yêu cầu đặt cọc" và khoản cọc gửi lên bị bỏ qua.
 */
@AutoConfigureMockMvc
@WithMockUser
class Q_470_ContractAfterAssessmentIT extends ContractTestBase {

    /** Người cao tuổi Đang tiếp nhận có người đại diện nhưng chưa có đánh giá đầu vào. */
    private long notAssessed() {
        long residentId = admissionResident();
        long member = family().familyMember("Người đại diện " + residentId, "0904" + residentId % 1_000_000);
        family().relate(member, residentId, 1, true, true);
        return residentId;
    }

    @Test
    void Q_470_createWithoutConfirmedAssessment_isBlocked() throws Exception {
        long residentId = notAssessed();

        createRaw(body(residentId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("INITIAL_ASSESSMENT_REQUIRED"));
    }

    @Test
    void Q_470_careLevelMustEqualTheAssessedLevel_onCreateAndUpdate() throws Exception {
        long residentId = notAssessed();
        confirmedAssessment(residentId, CareLevel.BASIC);
        ObjectNode other = body(residentId);
        other.put("careLevel", "REGULAR");
        other.putArray("services").add(line(regularCare));

        createRaw(other)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("CARE_LEVEL_NOT_FROM_ASSESSMENT"));

        long id = create(body(residentId)).get("contract").get("id").asLong();
        updateRaw(id, etag(id), other)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("CARE_LEVEL_NOT_FROM_ASSESSMENT"));
    }

    @Test
    void Q_471_depositIsComputed_andNoDepositChoiceIsIgnored() throws Exception {
        long residentId = notAssessed();
        confirmedAssessment(residentId, CareLevel.BASIC);
        ObjectNode body = body(residentId);
        body.put("noDepositRequired", true);
        body.put("depositAmount", 1);

        JsonNode contract = create(body).get("contract");

        assertThat(contract.get("noDepositRequired").asBoolean()).isFalse();
        // Chăm sóc cơ bản 5.000.000 đ/tháng × CFG-M02-19 (mặc định 1 tháng)
        assertThat(contract.get("depositAmount").asLong()).isEqualTo(5_000_000L);
    }
}
