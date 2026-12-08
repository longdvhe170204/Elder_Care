package com.eldercare.backend.care.internal.checklist.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.care.api.spi.AlertReadPort.AlertView;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * 005 FR-057 (sửa 2026-12-08, chủ dự án): người cao tuổi không có đơn thuốc nào thì cảnh báo "Thuốc chưa đối chiếu" (006
 * FR-034, phiếu không có dòng theo Q-411) không hiện nhãn "Đang theo dõi" trên checklist; có đơn thì hiện lại.
 */
class FR_057_FollowingLabelTest {

    @Test
    void unreconciledMedicationAlertIsFollowedOnlyWhenResidentHasMedication() {
        var withMedication = Set.of(8L);
        assertThat(CareChecklistService.followedOnChecklist(new AlertView(1, 9, "CHUA_DOI_CHIEU"), withMedication))
                .isFalse();
        assertThat(CareChecklistService.followedOnChecklist(
                        new AlertView(2, 9, "CHUA_DOI_CHIEU_QUA_8_GIO"), withMedication))
                .isFalse();
        assertThat(CareChecklistService.followedOnChecklist(new AlertView(3, 8, "CHUA_DOI_CHIEU"), withMedication))
                .isTrue();
        assertThat(CareChecklistService.followedOnChecklist(new AlertView(4, 9, "CHI_SO"), withMedication))
                .isTrue();
    }
}
