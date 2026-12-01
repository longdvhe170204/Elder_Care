package com.eldercare.backend.resident.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.resident.api.dto.ResidentStatus;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * 001 T118 (Q-476, sửa 2026-11-30; trước đó T116, Q-412): lệnh client thấy trên hồ sơ. Hành chính có ô T⁵² nên ma trận
 * cho cả lệnh ghi phiếu, lập đánh giá; hồ sơ chỉ đưa lệnh ghi hai phiếu nguyện vọng khi người cao tuổi còn Đang tiếp nhận
 * (phiếu có hiệu lực ngay), không bao giờ đưa lệnh lập đánh giá. Bác sĩ, Điều dưỡng giữ nguyên lệnh của mình.
 */
class SelfReportDraftCommandsTest {

    private static Set<String> granted() {
        return new HashSet<>(Set.of("RECORD_END_OF_LIFE_WISH", "RECORD_TREATMENT_WISH", "CREATE_ASSESSMENT"));
    }

    @Test
    void office_whileAdmitting_recordsWishesButNotAssessments() {
        Set<String> commands = granted();
        ResidentController.applySelfReportCommands(commands, true, ResidentStatus.ADMISSION_IN_PROGRESS);
        assertThat(commands).containsExactlyInAnyOrder("RECORD_END_OF_LIFE_WISH", "RECORD_TREATMENT_WISH");
    }

    @Test
    void office_afterAdmission_getsNone() {
        Set<String> commands = granted();
        ResidentController.applySelfReportCommands(commands, true, ResidentStatus.IN_RESIDENCE);
        assertThat(commands).isEmpty();
    }

    @Test
    void clinician_keepsAllCommands() {
        Set<String> commands = granted();
        ResidentController.applySelfReportCommands(commands, false, ResidentStatus.ADMISSION_IN_PROGRESS);
        assertThat(commands)
                .containsExactlyInAnyOrder("RECORD_END_OF_LIFE_WISH", "RECORD_TREATMENT_WISH", "CREATE_ASSESSMENT");
    }
}
