package com.eldercare.backend.billing.internal.finalperiod.service;

import com.eldercare.backend.administration.shared.api.ResidentModuleStateApi;
import com.eldercare.backend.admission.api.*;
import com.eldercare.backend.billing.internal.period.domain.BillingResidentState;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.ResidentApi;
import java.time.*;
import org.springframework.stereotype.Service;

/** BR-M11-08: phân biệt ngày dự kiến của hồ sơ đang chuẩn bị với mốc dừng thực tế. */
@Service
public class FinalBillingWindow {
    private final ResidentModuleStateApi states;
    private final ResidentApi residents;
    private final ResidencyEndingReadApi endings;
    private final ResidencyDayApi days;
    private final BusinessTime time;
    private final ContractReadApi contracts;

    public FinalBillingWindow(
            ResidentModuleStateApi states,
            ResidentApi residents,
            ResidencyEndingReadApi endings,
            ResidencyDayApi days,
            BusinessTime time,
            ContractReadApi contracts) {
        this.states = states;
        this.residents = residents;
        this.endings = endings;
        this.days = days;
        this.time = time;
        this.contracts = contracts;
    }

    public boolean overdueBillable(long resident, LocalDate date) {
        if (residents.isFinalStatus(resident) || !date.isBefore(time.today())) return false;
        return endings.preparing(resident)
                .filter(e -> e.expectedEndDate().isBefore(time.today()) && date.isAfter(e.expectedEndDate()))
                .filter(e -> days.billingStopDate(resident)
                        .filter(e.expectedEndDate()::equals)
                        .isPresent())
                .isPresent();
    }

    /**
     * FR-011: ngày phát sinh của nguồn sự kiện nằm ngoài thời gian tính phí khi chưa có nội dung hợp đồng hiệu lực tại ngày
     * (trước ngày bắt đầu hợp đồng) hoặc sau mốc dừng tính phí của 004 (ngày kết thúc dự kiến, Hủy tiếp nhận, ngày qua
     * đời); ngày mốc dừng vẫn tính. Hồ sơ kết thúc quá ngày dự kiến mà người chưa ở trạng thái cuối giữ như FR-035.
     */
    public boolean outsideEventPeriod(long resident, LocalDate date) {
        if (contracts.contentAtDate(resident, date).isEmpty()) return true;
        return days.billingStopDate(resident).filter(date::isAfter).isPresent() && !overdueBillable(resident, date);
    }

    /**
     * Mốc dừng tính phí (Q-472: tháng chứa mốc thu theo ngày): ngày qua đời 010 đã ghi trước, vì lệnh ghi nhận qua đời
     * có thể gọi 010 trước khi 004 lưu bản ghi qua đời; không có thì mốc dừng của 004.
     */
    public java.util.Optional<LocalDate> stopDate(long resident) {
        var death = deathDate(resident);
        return death.isPresent() ? death : days.billingStopDate(resident);
    }

    /**
     * Mốc chia theo số ngày của tháng cuối (Q-472); rỗng khi tháng cuối thu đủ giá tháng: chấm dứt hợp đồng trước hạn
     * mà chưa qua đời (Q-505).
     */
    public java.util.Optional<LocalDate> prorateStop(long resident) {
        var state = states.get(BillingResidentState.KIND, resident).orElseGet(BillingResidentState::empty);
        if (state.deathAt() == null && Boolean.TRUE.equals(state.fullLastMonth())) return java.util.Optional.empty();
        return stopDate(resident);
    }

    /** Ngày qua đời 010 đã ghi (Q-472: gói ngắn ngày có ngày qua đời tính theo ngày). */
    public java.util.Optional<LocalDate> deathDate(long resident) {
        var state = states.get(BillingResidentState.KIND, resident).orElseGet(BillingResidentState::empty);
        return java.util.Optional.ofNullable(state.deathAt()).map(d -> LocalDate.ofInstant(d, BusinessTime.ZONE));
    }

    public boolean afterDeath(long resident, LocalDate date, Instant occurred, boolean dayOnly) {
        var state = states.get(BillingResidentState.KIND, resident).orElseGet(BillingResidentState::empty);
        if (state.deathAt() == null) return false;
        return dayOnly
                ? date.isAfter(LocalDate.ofInstant(state.deathAt(), BusinessTime.ZONE))
                : occurred.isAfter(state.deathAt());
    }

    public boolean advanceAllowed(long resident, LocalDate date) {
        var state = states.get(BillingResidentState.KIND, resident).orElseGet(BillingResidentState::empty);
        return state.finalStatementId() != null
                && state.throughDate() != null
                && !date.isAfter(state.throughDate())
                && !afterDeath(resident, date, null, true);
    }
}
