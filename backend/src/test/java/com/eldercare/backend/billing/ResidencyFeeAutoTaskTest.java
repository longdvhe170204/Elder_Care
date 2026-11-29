package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.billing.internal.period.domain.CostJobCadence;
import com.eldercare.backend.billing.internal.period.service.CostBillingCoverage;
import com.eldercare.backend.billing.internal.source.domain.SourceCostResult;
import com.eldercare.backend.billing.internal.source.domain.SourceCostSelection;
import com.eldercare.backend.billing.internal.source.service.ResidencyFeeAutoTask;
import com.eldercare.backend.billing.internal.source.service.SourceCostCommands;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Q-306 (sửa): cuối mỗi ngày hệ thống tự lập khoản Nháp phí lưu trú của các ngày đã kết thúc. */
class ResidencyFeeAutoTaskTest {

    private final CostBillingCoverage coverage = mock(CostBillingCoverage.class);
    private final SourceCostCommands commands = mock(SourceCostCommands.class);
    private final ResidencyFeeAutoTask task = new ResidencyFeeAutoTask(coverage, commands);

    private static java.time.Instant at(LocalDate day) {
        return day.atTime(0, 20).atZone(BusinessTime.ZONE).toInstant();
    }

    @Test
    void runsDailyAndNamesItself() {
        assertThat(task.cadence()).isEqualTo(CostJobCadence.DAILY);
        assertThat(task.name()).isEqualTo("COST_AUTO_RESIDENCY_FEE");
    }

    @Test
    void createsResidencyFeeFromFirstOfMonthThroughYesterdayForEveryBilledResident() {
        when(coverage.expected(YearMonth.of(2026, 11))).thenReturn(Set.of(9003L, 9004L));
        when(commands.createBySystem(any())).thenReturn(new SourceCostResult(List.of(1L, 2L), List.of()));

        int created = task.run(at(LocalDate.of(2026, 11, 29)));

        var captor = ArgumentCaptor.forClass(SourceCostSelection.class);
        verify(commands, org.mockito.Mockito.times(2)).createBySystem(captor.capture());
        assertThat(captor.getAllValues()).allSatisfy(selection -> {
            assertThat(selection.sourceType()).isEqualTo("RESIDENCY_DAY");
            assertThat(selection.from()).isEqualTo(LocalDate.of(2026, 11, 1));
            assertThat(selection.to()).isEqualTo(LocalDate.of(2026, 11, 28));
        });
        assertThat(captor.getAllValues())
                .extracting(SourceCostSelection::residentId)
                .containsExactlyInAnyOrder(9003L, 9004L);
        assertThat(created).isEqualTo(4);
    }

    @Test
    void onTheFirstOfTheMonthItBillsTheLastDayOfThePreviousMonth() {
        when(coverage.expected(YearMonth.of(2026, 11))).thenReturn(Set.of(9003L));
        when(commands.createBySystem(any())).thenReturn(new SourceCostResult(List.of(), List.of()));

        task.run(at(LocalDate.of(2026, 12, 1)));

        var captor = ArgumentCaptor.forClass(SourceCostSelection.class);
        verify(commands).createBySystem(captor.capture());
        assertThat(captor.getValue().from()).isEqualTo(LocalDate.of(2026, 11, 1));
        assertThat(captor.getValue().to()).isEqualTo(LocalDate.of(2026, 11, 30));
    }

    @Test
    void doesNothingWhenNoResidentHasBillingTime() {
        when(coverage.expected(any())).thenReturn(Set.of());

        assertThat(task.run(at(LocalDate.of(2026, 11, 29)))).isZero();
        verify(commands, never()).createBySystem(any());
    }
}
