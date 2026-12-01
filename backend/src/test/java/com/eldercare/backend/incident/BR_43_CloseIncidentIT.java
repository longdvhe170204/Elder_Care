package com.eldercare.backend.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.incident.internal.alert.domain.ProgressionGroup;
import org.junit.jupiter.api.Test;

/**
 * Chuyển theo dõi cần ít nhất một diễn biến (đề xuất 2026-12-01, trước đây cần cả đánh giá và xử lý); đóng theo mức
 * (BR-M05-09, bảng FR-045; T032) qua HTTP với quyền thật: Trưởng tầng, Điều dưỡng có quyền "theo phân công".
 */
class BR_43_CloseIncidentIT extends IncidentHttpTestBase {
    private static final String CLOSE = "/api/v1/incidents/{id}/close";
    private static final String MONITOR = "/api/v1/incidents/{id}/move-to-monitoring";

    @Test
    void FR_045_moveToMonitoringNeedsAtLeastOneProgression() throws Exception {
        // Chuyển theo dõi đọc trạng thái người cao tuổi để báo Bác sĩ trực, nên cần dòng resident thật
        jdbc.update(
                "INSERT INTO resident (id, profile_code, full_name, date_of_birth, gender, status, status_since,"
                        + " current_care_level, created_at, created_by) VALUES (?, ?, '[Người cao tuổi BR-43]',"
                        + " '1940-05-01', 'FEMALE', 'IN_RESIDENCE', NOW(6), 'BASIC', NOW(6), 1)",
                resident,
                "BR43-" + resident);
        long id = incident("FALL", "MEDIUM", "IN_PROGRESS", nurse.accountId(), nurse.accountId());

        post(nurse, MONITOR, id, "{}").andExpect(status().isConflict());
        progression(id, ProgressionGroup.EVALUATION);
        post(nurse, MONITOR, id, "{}").andExpect(status().isOk());

        assertThat(incidentStatus(id)).isEqualTo("MONITORING");
    }

    private void progression(long incident, ProgressionGroup group) throws Exception {
        post(
                        nurse,
                        "/api/v1/incidents/{id}/progressions",
                        incident,
                        "{\"progressionTypeId\":" + progressionType(group) + ",\"content\":\"Ghi diễn biến\"}")
                .andExpect(status().isCreated());
    }
}
