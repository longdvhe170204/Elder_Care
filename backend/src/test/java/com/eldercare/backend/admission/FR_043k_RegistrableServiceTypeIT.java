package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * FR-043k (Q-426, R21; Q-464 bỏ tiêm, thêm phụ phí chăm sóc): loại thay đổi "Dịch vụ" chỉ thêm được phục hồi chức năng,
 * hoạt động, đưa đi khám, phụ phí chăm sóc; loại khác
 * bị chặn 422 {@code SERVICE_TYPE_NOT_REGISTRABLE} kèm mô tả chỉ đúng luồng cần dùng; bớt được mọi dòng đang có trong hợp
 * đồng; yêu cầu lập trước khi có quy tắc bị chặn lại khi gửi duyệt.
 */
@AutoConfigureMockMvc
@WithMockUser
class FR_043k_RegistrableServiceTypeIT extends ChangeTestBase {

    private ObjectNode addService(long contractId, long serviceId) {
        return request(
                contractId,
                "[\"SERVICE\"]",
                "{\"services\": [{\"serviceId\": " + serviceId + ", \"action\": \"ADD\"}]}",
                today().plusDays(3));
    }

    private String rejected(long contractId, long serviceId) throws Exception {
        user.set(office.user());
        MvcResult result = createRaw("/api/v1/residency-change-requests", addService(contractId, serviceId))
                .andExpect(status().is(422))
                .andReturn();
        String body = result.getResponse().getContentAsString();
        assertThat(body).contains("SERVICE_TYPE_NOT_REGISTRABLE");
        return body;
    }

    @Test
    void R21_addNonRegistrableTypes_rejectedWithFlowHint() throws Exception {
        Setup s = activeSetup();
        Map<String, String> hints = Map.of(
                "CONSUMABLE", "lần dùng",
                "FACILITY_SUPPLIED_MEDICATION", "đơn thuốc",
                "MEAL", "dinh dưỡng",
                "RESIDENCY_FEE", "Loại phòng",
                "CARE", "Mức chăm sóc",
                "INJECTION", "không khám chữa bệnh");
        Map<String, String> names = Map.of(
                "CONSUMABLE", "Tã người lớn",
                "FACILITY_SUPPLIED_MEDICATION", "Paracetamol nguồn viện",
                "MEAL", "Suất ăn",
                "RESIDENCY_FEE", "Phí lưu trú",
                "CARE", "Chăm sóc cơ bản",
                "INJECTION", "Tiêm theo y lệnh (dữ liệu cũ)");
        for (var entry : hints.entrySet()) {
            // Mỗi mức chỉ một dịch vụ chăm sóc Hiệu lực: dùng dịch vụ mức Thường xuyên có sẵn, chưa có trong hợp đồng
            long serviceId = "CARE".equals(entry.getKey())
                    ? regularCare
                    : service(entry.getKey(), names.get(entry.getKey()), null, 200_000);
            assertThat(rejected(s.contractId(), serviceId)).as(entry.getKey()).contains(entry.getValue());
        }
    }

    @Test
    void R21_addRegistrableTypes_created() throws Exception {
        Setup s = activeSetup();
        Map<String, String> allowed = Map.of(
                "REHABILITATION", "Phục hồi chức năng",
                "ACTIVITY", "Hoạt động ngoài trời",
                "MEDICAL_ESCORT", "Đưa đi khám");
        for (var entry : allowed.entrySet()) {
            long serviceId = service(entry.getKey(), entry.getValue(), null, 200_000);
            assertThat(createChange(addService(s.contractId(), serviceId)).get("approvalRequestId"))
                    .as(entry.getKey())
                    .isNotNull();
        }
    }

    /** Q-509: phụ phí chăm sóc chỉ thêm được khi hợp đồng ở mức Chăm sóc đặc biệt. */
    @Test
    void Q_509_addSupplement_onlyForSpecialCare() throws Exception {
        long sonde = service("CARE_SUPPLEMENT", "Nuôi ăn qua sonde", null, 200_000);
        Setup basic = activeSetup();
        user.set(office.user());
        assertThat(createRaw("/api/v1/residency-change-requests", addService(basic.contractId(), sonde))
                        .andExpect(status().is(422))
                        .andReturn()
                        .getResponse()
                        .getContentAsString())
                .contains("CARE_SUPPLEMENT_REQUIRES_SPECIAL");

        long residentId = residentWithRepresentative(com.eldercare.backend.resident.api.dto.CareLevel.SPECIAL);
        long specialCare = service("CARE", "Chăm sóc đặc biệt", "SPECIAL", 9_000_000);
        ObjectNode body = body(residentId);
        body.put("careLevel", "SPECIAL");
        ((ArrayNode) body.get("services")).set(0, line(specialCare));
        long special = activeContract(residentId, body);
        assertThat(createChange(addService(special, sonde)).get("approvalRequestId"))
                .isNotNull();
    }

    @Test
    void R21_removeExistingConsumableLine_allowed() throws Exception {
        long residentId = residentWithRepresentative();
        long diaper = service("CONSUMABLE", "Tã người lớn", null, 150_000);
        ObjectNode body = body(residentId);
        ObjectNode diaperLine = line(diaper);
        diaperLine.put("inPackage", false);
        ((ArrayNode) body.get("services")).add(line(meal)).add(diaperLine);
        long contractId = activeContract(residentId, body);

        assertThat(createChange(request(
                                contractId,
                                "[\"SERVICE\"]",
                                "{\"services\": [{\"serviceId\": " + diaper + ", \"action\": \"REMOVE\"}]}",
                                today().plusDays(3)))
                        .get("approvalRequestId"))
                .isNotNull();
    }

    @Test
    void R21_requestCreatedBeforeRule_blockedOnSubmit() throws Exception {
        Setup s = activeSetup();
        long serviceId = service("ACTIVITY", "Hoạt động dài hạn", null, 200_000);
        long id = createChange(addService(s.contractId(), serviceId))
                .get("approvalRequestId")
                .asLong();
        // Dịch vụ đổi loại sau khi lập (yêu cầu cũ lập trước khi có quy tắc)
        jdbc.update(
                "UPDATE catalog_item SET attributes = JSON_SET(attributes, '$.type', 'CONSUMABLE') WHERE id = ?",
                serviceId);

        user.set(office.user());
        MvcResult blocked =
                generic(id, "submit", "{}").andExpect(status().isConflict()).andReturn();
        assertThat(blocked.getResponse().getContentAsString()).contains("SERVICE_TYPE_NOT_REGISTRABLE");
    }
}
