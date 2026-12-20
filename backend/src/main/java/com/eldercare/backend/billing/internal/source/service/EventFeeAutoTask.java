package com.eldercare.backend.billing.internal.source.service;

import com.eldercare.backend.billing.internal.period.domain.CostJobCadence;
import com.eldercare.backend.billing.internal.period.service.CostBillingCoverage;
import com.eldercare.backend.billing.internal.period.service.CostTimedTask;
import com.eldercare.backend.billing.internal.source.domain.BillingSourceKey;
import com.eldercare.backend.billing.internal.source.domain.SourceCostSelection;
import com.eldercare.backend.billing.internal.source.persistence.BillingSourceIndexStore;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Q-570: sự kiện tính phí vừa được ghi thì tự lập ngay khoản Nháp; mỗi ngày quét lại các ngày đã kết thúc trong tháng để
 * bù nguồn còn sót (buổi bán trú, nguồn trước đó thiếu điều kiện). Nguồn đã có khoản, đang bị chặn hoặc có khoản đã bị
 * người dùng hủy thì bỏ qua.
 */
@Service
public class EventFeeAutoTask implements CostTimedTask {

    private static final List<String> TYPES = List.of(
            "DAY_CARE_SESSION",
            "CARE_TASK_RESULT",
            "DOSE",
            "PRN_ADMINISTRATION",
            "DISPENSE_RECORD",
            "FAMILY_MEAL",
            "OVERNIGHT_STAY",
            "ACTIVITY_ATTENDANCE");

    private final CostBillingCoverage coverage;
    private final CostSourceLookup lookup;
    private final BillingSourceIndexStore index;
    private final SourceCostCommands commands;
    private final BusinessTime time;

    public EventFeeAutoTask(
            CostBillingCoverage coverage,
            CostSourceLookup lookup,
            BillingSourceIndexStore index,
            SourceCostCommands commands,
            BusinessTime time) {
        this.coverage = coverage;
        this.lookup = lookup;
        this.index = index;
        this.commands = commands;
        this.time = time;
    }

    @Override
    public String name() {
        return "COST_AUTO_EVENT_FEE";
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
        for (long resident : coverage.expected(month))
            for (String type : TYPES) created += create(resident, type, month.atDay(1), yesterday);
        return created;
    }

    /** Lập ngay khi nguồn vào chỉ mục, không chờ hết ngày. Nguồn của ngày chưa tới để job lập sau. */
    @ApplicationModuleListener
    void onSourceRecorded(BillingSourceRecorded event) {
        if (TYPES.contains(event.sourceType()) && !event.date().isAfter(time.today()))
            create(event.residentId(), event.sourceType(), event.date(), event.date());
    }

    private int create(long resident, String type, LocalDate from, LocalDate to) {
        var candidates = lookup.find(resident, type, from, to).stream()
                .filter(c -> c.existingItemId() == null && c.blockedCode() == null)
                .toList();
        if (candidates.isEmpty()) return 0;
        var cancelled = index.cancelledByUser(resident, type);
        var units = candidates.stream()
                .map(c -> new BillingSourceKey(c.sourceId(), c.billingUnit()))
                .filter(key -> !cancelled.contains(key))
                .distinct()
                .toList();
        if (units.isEmpty()) return 0;
        return commands.createBySystem(new SourceCostSelection(resident, type, null, units, null, null))
                .succeededIds()
                .size();
    }
}
