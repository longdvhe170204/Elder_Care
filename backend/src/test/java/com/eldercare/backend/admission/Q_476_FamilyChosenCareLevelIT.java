package com.eldercare.backend.admission;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.internal.assessment.domain.AssessmentType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Q-476 (4), Q-477 (001 FR-025): phiếu đánh giá đầu vào hiện mức gia đình chọn (mức dự kiến của lượt đăng ký đang mở, 004)
 * để Bác sĩ tham khảo; Bác sĩ không đọc được lượt đăng ký (Phụ lục 27), nên 001 đọc qua SPI {@code ContractApi} do 004 cài.
 * Đánh giá lại và người không có lượt đăng ký mở thì không có trường này. Không chọn sẵn mức (Q-307).
 */
@AutoConfigureMockMvc
@WithMockUser
class Q_476_FamilyChosenCareLevelIT extends M02TestBase {

    @Autowired
    MockMvc mvc;

    @Test
    void Q_476_initialAssessment_showsLevelChosenByFamily_notPreselected() throws Exception {
        long residentId = admissionResident();
        user.set(office.user());
        mvc.perform(post("/api/v1/admission-applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody(residentId).replace("\"BASIC\"", "\"REGULAR\"")))
                .andExpect(status().isCreated());
        assignNurse(nurse, residentId);
        user.set(nurse.user());
        long draftId = assessments
                .create(target(residentId), AssessmentType.INITIAL, "Căn cứ thử")
                .id();

        user.set(doctor.user());
        mvc.perform(get("/api/v1/assessments/" + draftId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reference.familyChosenCareLevel").value(CareLevel.REGULAR.name()))
                .andExpect(jsonPath("$.careLevel").doesNotExist());
    }

    @Test
    void Q_476_withoutOpenApplication_noFamilyChosenLevel() throws Exception {
        long residentId = admissionResident();
        assignNurse(nurse, residentId);
        user.set(nurse.user());
        long draftId = assessments
                .create(target(residentId), AssessmentType.INITIAL, "Căn cứ thử")
                .id();

        user.set(doctor.user());
        mvc.perform(get("/api/v1/assessments/" + draftId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reference.familyChosenCareLevel").doesNotExist());
    }
}
