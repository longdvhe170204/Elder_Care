package com.eldercare.backend.belongings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.administration.account.api.spi.StaffStatus;
import com.eldercare.backend.common.notification.FamilyRight;
import com.eldercare.backend.staffing.api.dto.StaffPublicView;
import com.eldercare.backend.support.TestUsers;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * Test luồng BF-14 2026-12-04 (chủ dự án duyệt làm hết đề xuất audit; Q-503): người dùng chọn theo tên thay cho ô gõ mã
 * (người giữ được, người thân giao, nhận), danh sách đồ có tên người giữ, đơn vị, tình trạng hiện tại, tên người cao tuổi;
 * mẫu giấy đồng ý tự giữ và phiếu trả đồ PDF để in, ký; thông báo thất lạc, hư hỏng nêu người cao tuổi và đồ.
 */
class Q_503_EasierBelongingFlowIT extends ReturnTestBase {

    @Test
    void custodians_listOfficeAndNursesByName_notOtherRoles() throws Exception {
        shifts.staff(new StaffPublicView(officeB.staffId(), "Hành chính B", "Hành chính", null, StaffStatus.WORKING));
        shifts.staff(new StaffPublicView(nurseUser.staffId(), "Điều dưỡng N", "Điều dưỡng", null, StaffStatus.WORKING));
        shifts.staff(
                new StaffPublicView(managerUser.staffId(), "Quản lý Q", "Quản lý viện", null, StaffStatus.WORKING));

        getJson(tokenA, "/api/v1/belongings/custodians")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].staffId").value(hasItem((int) officeB.staffId())))
                .andExpect(jsonPath("$[*].staffId").value(hasItem((int) nurseUser.staffId())))
                .andExpect(jsonPath("$[*].fullName").value(hasItem("Điều dưỡng N")))
                .andExpect(jsonPath("$[*].staffId").value(not(hasItem((int) managerUser.staffId()))));
    }

    @Test
    void familyContacts_nameRepresentativeAndPickupRight() throws Exception {
        long resident = resident("IN_RESIDENCE");
        long representative = representative(resident, "0101");
        long other = TestUsers.nextId();
        family.relate(other, resident);

        getJson(tokenA, "/api/v1/residents/" + resident + "/belongings/family-contacts")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].familyMemberId").value(representative))
                .andExpect(jsonPath("$[0].fullName").value("Người thân " + representative))
                .andExpect(jsonPath("$[0].representative").value(true))
                .andExpect(jsonPath("$[0].pickupAllowed").value(true))
                .andExpect(jsonPath("$[1].familyMemberId").value(other))
                .andExpect(jsonPath("$[1].representative").value(false))
                .andExpect(jsonPath("$[1].pickupAllowed").value(false));
    }

    @Test
    void residentList_showsHolderNameUnitConditionAndResidentName() throws Exception {
        shifts.staff(new StaffPublicView(officeA.staffId(), "Hành chính A", "Hành chính", null, StaffStatus.WORKING));
        long resident = resident("IN_RESIDENCE");
        long item = intake(resident, "CLOTHING", "\"quantity\": 4, \"unit\": \"bộ\"", location());

        getJson(tokenA, "/api/v1/residents/" + resident + "/belongings")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(item))
                .andExpect(jsonPath("$[0].unit").value("bộ"))
                .andExpect(jsonPath("$[0].holderName").value("Hành chính A"))
                .andExpect(jsonPath("$[0].conditionLevelId").value(levelId("SIGNS_OF_USE")))
                .andExpect(jsonPath("$[0].residentName").value("Người cao tuổi thử"));
    }

    @Test
    void consentAndReturnDocuments_arePdf() throws Exception {
        long resident = resident("IN_RESIDENCE");
        representative(resident, "0202");
        long ring = intake(resident, "JEWELRY", "\"quantity\": 1", location());
        long shirt = intake(resident, "CLOTHING", "\"quantity\": 2", location());

        pdf("/api/v1/belongings/" + ring + "/self-custody-consent-document");
        pdf("/api/v1/residents/" + resident + "/belongings/return-document?belongingIds=" + ring + "&belongingIds="
                + shirt);
        getJson(
                        tokenA,
                        "/api/v1/residents/" + resident("IN_RESIDENCE") + "/belongings/return-document?belongingIds="
                                + ring)
                .andExpect(status().isNotFound());
    }

    @Test
    void lostNotice_namesResidentItemAmountAndReason() throws Exception {
        long resident = resident("IN_RESIDENCE");
        family.primaryContact(TestUsers.nextId(), resident, FamilyRight.PICKUP_ALLOWED);
        long item = intake(resident, "CLOTHING", "\"quantity\": 4, \"unit\": \"bộ\"", location());

        handover(
                        tokenA,
                        command(
                                "REPORT_LOST",
                                item(item, ", \"quantity\": 1, \"incident\": {\"method\": \"NONE\"}"),
                                ", \"reason\": \"Không thấy sau giặt\""))
                .andExpect(status().isOk());

        assertThat(notices())
                .anySatisfy(n -> assertThat(n.toString())
                        .contains("Người cao tuổi thử")
                        .contains("Đồ thử")
                        .contains("1 bộ")
                        .contains("Không thấy sau giặt"));
    }

    private void pdf(String path) throws Exception {
        byte[] body = mvc.perform(get(path).header("Authorization", tokenA))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().exists("Content-Disposition"))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        assertThat(new String(body, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");
    }
}
