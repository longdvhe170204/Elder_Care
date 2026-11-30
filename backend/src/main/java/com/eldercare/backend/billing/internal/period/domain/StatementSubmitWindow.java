package com.eldercare.backend.billing.internal.period.domain;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

/**
 * Khi nào bảng chi phí được Gửi chốt (spec 010 bảng trạng thái bảng chi phí; góp ý demo BF-10 2026-11-29, E): bảng thường
 * khi đã qua ngày cuối tháng, hoặc từ mốc dừng (ngày kết thúc dự kiến, ngày qua đời) của người có kỳ cuối; bảng kỳ cuối
 * chỉ từ mốc dừng, không chốt trước; bảng bổ sung bất kỳ lúc nào.
 */
public final class StatementSubmitWindow {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private StatementSubmitWindow() {}

    /**
     * @param stop mốc dừng tính phí của người cao tuổi ({@code BillingResidentState.throughDate}), {@code null} khi chưa có
     * @return lý do chưa gửi chốt được, {@code null} khi được
     */
    public static String blockedReason(
            String statementType, boolean finalPeriod, YearMonth month, LocalDate stop, LocalDate today) {
        if (!"REGULAR".equals(statementType)) return null;
        boolean reachedStop = stop != null && !today.isBefore(stop);
        if (finalPeriod)
            return reachedStop || stop == null ? null : "Chưa tới ngày kết thúc dự kiến " + stop.format(DATE);
        return today.isAfter(month.atEndOfMonth()) || reachedStop ? null : "Chưa qua ngày cuối của bảng";
    }
}
