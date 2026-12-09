package com.eldercare.backend.reporting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.reporting.internal.export.domain.ExportContent;
import com.eldercare.backend.reporting.internal.metric.domain.DetailRow;
import com.eldercare.backend.reporting.internal.metric.domain.Metric;
import com.eldercare.backend.reporting.internal.metric.domain.MetricGroup;
import com.eldercare.backend.reporting.internal.metric.domain.MetricRecord;
import com.eldercare.backend.reporting.internal.metric.domain.MetricValue;
import com.eldercare.backend.reporting.internal.report.domain.MetricResult;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 018: bổ sung nhánh và điều kiện còn thiếu của các hàm thuần báo cáo. */
class ReportingDomainBranchTest {

    private static final Set<Role> MANAGER = Set.of(Role.NURSING_HOME_MANAGER);

    private static MetricResult result(Set<Long> residents, Map<String, Set<Long>> byKey) {
        var value = new MetricValue(
                "M1",
                BigDecimal.TEN,
                null,
                null,
                Set.of(),
                0,
                List.of(
                        new MetricValue.Breakdown("floor1", BigDecimal.ONE, null, null),
                        new MetricValue.Breakdown("floor2", BigDecimal.ONE, null, null)));
        return new MetricResult("M1", "Giường", value, residents, byKey, List.of(mock(DetailRow.class)));
    }

    @Test
    void FR_061_identifiedExportNeedsManagerAndPurpose() {
        assertThatThrownBy(() -> ExportContent.decide(Set.of(Role.DOCTOR), true, Optional.of("x"), List.of()))
                .isInstanceOf(PermissionDeniedException.class);
        assertThatThrownBy(() -> ExportContent.decide(MANAGER, true, Optional.empty(), List.of()))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> ExportContent.decide(MANAGER, true, Optional.of(" "), List.of()))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void FR_061_anonymousExportHidesFiguresOfASinglePerson() {
        var results = List.of(result(Set.of(1L), Map.of("floor1", Set.of(1L), "floor2", Set.of(1L, 2L))));

        var anonymous = ExportContent.decide(Set.of(Role.ACCOUNTANT), false, Optional.empty(), results);
        var identified = ExportContent.decide(MANAGER, true, Optional.of("Kiểm tra"), results);

        assertThat(anonymous.summary())
                .extracting(ExportContent.SummaryRow::breakdownKey)
                .containsExactly("floor2");
        assertThat(anonymous.details()).isEmpty();
        assertThat(identified.rowCount()).isEqualTo(4);
    }

    @Test
    void FR_061_detailsByKeyAreEmptyForMetricWithoutBreakdown() {
        var metric = new Metric<MetricRecord>(
                "M1",
                MetricGroup.BEDS,
                "Giường",
                "Số giường",
                "Giường",
                new Metric.Computation.Count<>(r -> true),
                null,
                r -> mock(DetailRow.class));
        var rows = List.of(mock(MetricRecord.class));

        assertThat(metric.details(rows, null)).hasSize(1);
        assertThat(metric.details(rows, "floor1")).isEmpty();
    }
}
