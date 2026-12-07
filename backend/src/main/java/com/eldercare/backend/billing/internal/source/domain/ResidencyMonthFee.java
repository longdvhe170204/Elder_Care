package com.eldercare.backend.billing.internal.source.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Q-459 (FR-009): nội trú dài hạn giá tháng thu một khoản cho mỗi tháng có ngày tính phí (đơn vị {@code MONTH}, mã
 * {@code người:yyyy-MM}, ngày phát sinh là ngày tính phí đầu tiên). Tháng có ngày nội trú ngắn ngày, hợp đồng giá ngày,
 * hoặc đã có khoản theo ngày thì giữ nguồn theo ngày.
 */
public final class ResidencyMonthFee {
    public static final String UNIT = "MONTH";

    private static final DateTimeFormatter LABEL = DateTimeFormatter.ofPattern("MM/yyyy");

    private ResidencyMonthFee() {}

    /**
     * @param whole nguồn theo ngày của cả tháng, theo thứ tự ngày, không rỗng
     * @param inRange phần của {@code whole} trong khoảng đang tra
     * @param monthItemId khoản cả tháng hiện hành, {@code null} khi chưa lập
     * @param stop mốc dừng tính phí (Q-472), {@code null} khi chưa có
     */
    public static List<CostSourceCandidate> select(
            YearMonth month,
            List<CostSourceCandidate> whole,
            List<CostSourceCandidate> inRange,
            Long monthItemId,
            LocalDate stop) {
        return select(month, whole, inRange, monthItemId, stop, UNIT, "Phí lưu trú", true);
    }

    /**
     * Như trên cho một nhóm đơn vị (phí lưu trú, hoặc một dòng phí dịch vụ tháng của hợp đồng, Q-464).
     *
     * @param monthUnit đơn vị của khoản cả tháng
     * @param label tên khoản, nối thêm "tháng MM/yyyy"
     * @param coversMonth nhóm có nguồn ở mọi ngày tính phí của tháng; dòng thêm hoặc bớt giữa tháng thì chia theo ngày
     */
    public static List<CostSourceCandidate> select(
            YearMonth month,
            List<CostSourceCandidate> whole,
            List<CostSourceCandidate> inRange,
            Long monthItemId,
            LocalDate stop,
            String monthUnit,
            String label,
            boolean coversMonth) {
        // Ngày ngoài thời gian tính phí và ngoài hợp đồng không có nội dung hợp đồng, không xét loại lưu trú
        var typed = whole.stream()
                .filter(c -> !"OUTSIDE_BILLING_PERIOD".equals(c.blockedCode())
                        || c.facts().containsKey("residenceType"))
                .toList();
        boolean longTerm = coversMonth
                && !typed.isEmpty()
                && typed.stream()
                        .allMatch(c -> "LONG_TERM_RESIDENTIAL".equals(c.facts().get("residenceType"))
                                && "MONTH".equals(c.facts().get("billingPeriod")));
        boolean hasDailyItems = whole.stream().anyMatch(c -> c.existingItemId() != null);
        var first =
                whole.stream().filter(c -> c.blockedCode() == null).findFirst().orElse(whole.getFirst());
        if (longTerm && !hasDailyItems)
            return List.of(monthSource(
                    month,
                    first,
                    monthItemId,
                    first.blockedCode(),
                    first.blockedReason(),
                    first.blockedCode() == null ? chargedDays(month, whole, first, stop) : null,
                    monthUnit,
                    label));
        if (monthItemId == null) return inRange;
        // Khoản cả tháng đã lập mà tháng chuyển sang theo ngày: nguồn tháng hết tính phí (tính lại sẽ hủy khoản);
        // chưa hủy thì chưa lập khoản ngày để không thu hai lần.
        var result = new ArrayList<CostSourceCandidate>();
        result.add(monthSource(
                month,
                first,
                monthItemId,
                "NOT_A_BILLABLE_EVENT",
                "Tháng chuyển sang tính phí theo ngày",
                null,
                monthUnit,
                label));
        inRange.forEach(c -> result.add(held(c)));
        return result;
    }

    /**
     * Q-472 (thay phần sửa Q-459 ngày 2026-11-27): tháng chứa mốc dừng (hoặc tháng sau mốc còn ngày quá ngày dự kiến được
     * tính, FR-035) thu theo số ngày từ ngày tính phí đầu tiên tới ngày cuối còn trong thời gian tính phí; tháng khác
     * {@code null} (trọn tháng). Q-505: chấm dứt hợp đồng trước hạn thì nơi gọi không truyền mốc, tháng cuối thu trọn tháng.
     */
    private static Integer chargedDays(
            YearMonth month, List<CostSourceCandidate> whole, CostSourceCandidate first, LocalDate stop) {
        if (stop == null || stop.isAfter(month.atEndOfMonth())) return null;
        LocalDate last = first.date();
        for (var c : whole) if (!"OUTSIDE_BILLING_PERIOD".equals(c.blockedCode())) last = c.date();
        return (int) ChronoUnit.DAYS.between(first.date(), last) + 1;
    }

    private static CostSourceCandidate monthSource(
            YearMonth month,
            CostSourceCandidate first,
            Long itemId,
            String code,
            String reason,
            Integer chargedDays,
            String monthUnit,
            String label) {
        var facts = new LinkedHashMap<>(first.facts());
        facts.put("month", month.toString());
        if (chargedDays != null) {
            facts.put("chargedDays", chargedDays);
            facts.put("daysInMonth", month.lengthOfMonth());
        }
        return new CostSourceCandidate(
                first.residentId(),
                first.sourceType(),
                first.residentId() + ":" + month,
                monthUnit,
                first.date(),
                first.occurredAt(),
                first.serviceId(),
                first.costType(),
                "tháng",
                label + " tháng " + month.format(LABEL),
                BigDecimal.ONE,
                first.factor(),
                first.flags(),
                itemId,
                code,
                reason,
                facts);
    }

    private static CostSourceCandidate held(CostSourceCandidate c) {
        return new CostSourceCandidate(
                c.residentId(),
                c.sourceType(),
                c.sourceId(),
                c.billingUnit(),
                c.date(),
                c.occurredAt(),
                c.serviceId(),
                c.costType(),
                c.unit(),
                c.description(),
                c.quantity(),
                c.factor(),
                c.flags(),
                c.existingItemId(),
                "COST_ITEM_ALREADY_EXISTS",
                "Tháng đang có khoản phí cả tháng; hủy hoặc điều chỉnh khoản đó trước",
                c.facts());
    }
}
