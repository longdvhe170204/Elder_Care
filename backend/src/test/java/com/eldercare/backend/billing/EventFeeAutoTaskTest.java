package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.billing.internal.period.service.CostBillingCoverage;
import com.eldercare.backend.billing.internal.source.domain.BillingSourceKey;
import com.eldercare.backend.billing.internal.source.domain.CostSourceCandidate;
import com.eldercare.backend.billing.internal.source.domain.SourceCostResult;
import com.eldercare.backend.billing.internal.source.domain.SourceCostSelection;
import com.eldercare.backend.billing.internal.source.persistence.BillingSourceIndexStore;
import com.eldercare.backend.billing.internal.source.service.CostSourceLookup;
import com.eldercare.backend.billing.internal.source.service.EventFeeAutoTask;
import com.eldercare.backend.billing.internal.source.service.SourceCostCommands;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class EventFeeAutoTaskTest {

    private final CostBillingCoverage coverage = mock(CostBillingCoverage.class);
    private final CostSourceLookup lookup = mock(CostSourceLookup.class);
    private final BillingSourceIndexStore index = mock(BillingSourceIndexStore.class);
    private final SourceCostCommands commands = mock(SourceCostCommands.class);
    private final EventFeeAutoTask task =
            new EventFeeAutoTask(coverage, lookup, index, commands, mock(BusinessTime.class));

    private static CostSourceCandidate source(String id, Long existingItemId, String blockedCode) {
        var candidate = mock(CostSourceCandidate.class);
        when(candidate.sourceId()).thenReturn(id);
        when(candidate.billingUnit()).thenReturn("UNIT");
        when(candidate.existingItemId()).thenReturn(existingItemId);
        when(candidate.blockedCode()).thenReturn(blockedCode);
        return candidate;
    }

    @Test
    void Q_570_chiLapSuKienChuaCoKhoanKhongBiChanVaChuaBiNguoiDungHuy() {
        when(coverage.expected(YearMonth.of(2026, 12))).thenReturn(Set.of(9003L));
        when(lookup.find(anyLong(), anyString(), any(), any())).thenReturn(List.of());
        var candidates = List.of(
                source("moi", null, null),
                source("daCoKhoan", 1L, null),
                source("biChan", null, "CONDITION_NOT_MET"),
                source("daHuy", null, null));
        when(lookup.find(9003L, "CARE_TASK_RESULT", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 19)))
                .thenReturn(candidates);
        when(index.cancelledByUser(eq(9003L), eq("CARE_TASK_RESULT")))
                .thenReturn(Set.of(new BillingSourceKey("daHuy", "UNIT")));
        when(commands.createBySystem(any())).thenReturn(new SourceCostResult(List.of(7L), List.of()));

        int created = task.run(LocalDate.of(2026, 12, 20)
                .atTime(0, 20)
                .atZone(BusinessTime.ZONE)
                .toInstant());

        var captor = ArgumentCaptor.forClass(SourceCostSelection.class);
        verify(commands).createBySystem(captor.capture());
        assertThat(captor.getValue().sourceType()).isEqualTo("CARE_TASK_RESULT");
        assertThat(captor.getValue().sourceUnits()).containsExactly(new BillingSourceKey("moi", "UNIT"));
        assertThat(created).isEqualTo(1);
    }
}
