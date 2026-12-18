package com.eldercare.backend.billing.internal.period.domain;

import com.eldercare.backend.administration.shared.api.dto.SharedKind;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Trạng thái M11 theo người: mốc kỳ cuối hiện hành và hoàn tất sau qua đời (FR-034/036). {@code fullLastMonth} (Q-505):
 * hồ sơ kết thúc là chấm dứt hợp đồng trước hạn thì tháng chứa mốc dừng thu đủ giá tháng; giữ sau khi kết thúc lưu trú
 * (lúc đó 004 không còn hồ sơ Đang chuẩn bị để đọc lại trường hợp). {@code gatheredFrom} (Q-556): lúc bắt đầu lần gom
 * chi phí kết thúc lưu trú (lập hồ sơ kết thúc hoặc ghi nhận qua đời), giữ khi đổi ngày kết thúc; trạng thái ghi trước
 * Q-556 không có (null).
 */
public record BillingResidentState(
        Instant finalCostCompletedFrom,
        Long finalStatementId,
        LocalDate throughDate,
        Instant deathAt,
        long revision,
        Boolean fullLastMonth,
        Instant gatheredFrom) {
    public BillingResidentState(
            Instant finalCostCompletedFrom,
            Long finalStatementId,
            LocalDate throughDate,
            Instant deathAt,
            long revision,
            Boolean fullLastMonth) {
        this(finalCostCompletedFrom, finalStatementId, throughDate, deathAt, revision, fullLastMonth, null);
    }

    public BillingResidentState(Instant finalCostCompletedFrom) {
        this(finalCostCompletedFrom, null, null, null, 0, null);
    }

    public static final SharedKind<BillingResidentState> KIND =
            SharedKind.of("M11.RESIDENT_COST_STATE", BillingResidentState.class);

    public static BillingResidentState empty() {
        return new BillingResidentState(null);
    }
}
