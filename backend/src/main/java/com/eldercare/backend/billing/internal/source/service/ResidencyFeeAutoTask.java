package com.eldercare.backend.billing.internal.source.service;

import com.eldercare.backend.billing.internal.period.domain.CostJobCadence;
import com.eldercare.backend.billing.internal.period.service.CostBillingCoverage;
import com.eldercare.backend.billing.internal.period.service.CostTimedTask;
import com.eldercare.backend.billing.internal.source.domain.SourceCostSelection;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Q-306 (sửa 2026-11-29): mỗi ngày tự lập khoản Nháp phí lưu trú của các ngày đã kết thúc trong tháng. Nguồn đã có khoản
 * thì bỏ qua (FR-006), nên chạy lại hay chạy bù không lập trùng. Các loại nguồn khác do {@link EventFeeAutoTask}.
 */
@Service
public class ResidencyFeeAutoTask implements CostTimedTask {

    private final CostBillingCoverage coverage;
    private final SourceCostCommands commands;

    public ResidencyFeeAutoTask(CostBillingCoverage coverage, SourceCostCommands commands) {
        this.coverage = coverage;
        this.commands = commands;
    }

    @Override
    public String name() {
        return "COST_AUTO_RESIDENCY_FEE";
    }

    @Override
    public CostJobCadence cadence() {
        return CostJobCadence.DAILY;
    }

    @Override
    public boolean latestOnly() {
        return true;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public int run(Instant slot) {
        LocalDate yesterday = LocalDate.ofInstant(slot, BusinessTime.ZONE).minusDays(1);
        YearMonth month = YearMonth.from(yesterday);
        int created = 0;
        for (long resident : coverage.expected(month)) {
            created += commands.createBySystem(
                            new SourceCostSelection(resident, "RESIDENCY_DAY", null, null, month.atDay(1), yesterday))
                    .succeededIds()
                    .size();
        }
        return created;
    }
}
