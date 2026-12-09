package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationItem;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Q-516: bỏ thời điểm liều cuối tại bệnh viện trên dòng đối chiếu. Phiếu cũ (kể cả phiếu Đã xác nhận, không sửa được)
 * còn khóa {@code lastHospitalDoseAt} trong JSON {@code lines}: đọc vẫn được, khóa bị bỏ qua.
 */
class Q_516_ReconciliationLineLegacyKeyTest {

    @Test
    void Q_516_dongPhieuCuCoKhoaLieuCuoiBV_vanDocDuoc() throws Exception {
        var mapper = JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();

        ReconciliationItem item = mapper.readValue(
                "{\"itemOrder\":1,\"comparisonSummary\":\"[Đơn ra viện] 5 mg\",\"lastHospitalDoseAt\":\"2026-12-01T00:00:00Z\"}",
                ReconciliationItem.class);

        assertThat(item.getComparisonSummary()).isEqualTo("[Đơn ra viện] 5 mg");
    }
}
