package com.eldercare.backend.billing.internal.finalperiod.domain;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

/** FR-034a: chỉ khoản ảnh hưởng kết thúc mới chặn điều kiện ngoài phần ngày bắt buộc. */
public final class FinalPeriodCondition {
    private FinalPeriodCondition() {}

    public static List<String> reasons(
            boolean finalized,
            Set<LocalDate> required,
            Set<LocalDate> covered,
            boolean pendingTerminationAdjustment,
            List<YearMonth> openRegularMonths) {
        return reasons(
                finalized, required, covered, Set.of(), Set.of(), pendingTerminationAdjustment, openRegularMonths);
    }

    /**
     * Chạy thử BF-10 (2026-12-01): thêm buổi bán trú đã điểm danh ({@code requiredSessions}) phải có khoản phí thuộc bảng
     * đã chốt ({@code coveredSessions}), như ngày lưu trú của nội trú; trước đó bán trú kết thúc được mà chưa thu buổi nào.
     */
    public static List<String> reasons(
            boolean finalized,
            Set<LocalDate> required,
            Set<LocalDate> covered,
            Set<LocalDate> requiredSessions,
            Set<LocalDate> coveredSessions,
            boolean pendingTerminationAdjustment,
            List<YearMonth> openRegularMonths) {
        var reasons = new ArrayList<String>();
        if (!finalized) reasons.add("Bảng kỳ cuối chưa chốt");
        if (!covered.containsAll(required)) reasons.add("Còn ngày lưu trú chưa có khoản phí thuộc bảng đã chốt");
        if (!coveredSessions.containsAll(requiredSessions))
            reasons.add("Còn buổi bán trú chưa có khoản phí thuộc bảng đã chốt");
        if (pendingTerminationAdjustment) reasons.add("Còn khoản ảnh hưởng kết thúc lưu trú chưa chốt");
        // Góp ý demo BF-10 (2026-11-29): bảng thường các tháng tới mốc dừng cũng phải chốt
        for (var month : openRegularMonths)
            reasons.add("Bảng chi phí %02d/%d chưa chốt".formatted(month.getMonthValue(), month.getYear()));
        return List.copyOf(reasons);
    }
}
