package com.eldercare.backend.billing.internal.source.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Q-472 (FR-009): nội trú ngắn ngày giá tháng thu một khoản cho mỗi gói 1 tháng (đơn vị {@code PACKAGE}, mã
 * {@code người:P:yyyy-MM-dd}, ngày phát sinh là ngày bắt đầu gói). Gói thứ k bắt đầu ngày bắt đầu hợp đồng + k tháng.
 * Ngày quá hạn hợp đồng và gói đã có khoản theo ngày lập trước thì giữ nguồn theo ngày.
 */
public final class ResidencyPackageFee {
    public static final String UNIT = "PACKAGE";

    private static final DateTimeFormatter LABEL = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private ResidencyPackageFee() {}

    /** Thời hạn hợp đồng; {@code end} rỗng khi không có ngày kết thúc. */
    public record Term(LocalDate start, LocalDate end) {}

    /** Khoản gói hiện hành và việc gói đã có khoản theo ngày lập trước Q-472. */
    public record Package(Long itemId, boolean hasDailyItems) {}

    public static LocalDate packageStart(LocalDate contractStart, LocalDate day) {
        long k = ChronoUnit.MONTHS.between(contractStart, day);
        if (!contractStart.plusMonths(k + 1).isAfter(day)) k++;
        return contractStart.plusMonths(k);
    }

    public static LocalDate packageEnd(LocalDate contractStart, LocalDate packageStart) {
        long k = ChronoUnit.MONTHS.between(contractStart, packageStart);
        if (!contractStart.plusMonths(k).equals(packageStart)) k++;
        return contractStart.plusMonths(k + 1).minusDays(1);
    }

    /** Ngày cuối của gói còn trong thời hạn hợp đồng; khoản theo ngày sau đó là ngày quá hạn, không thuộc gói. */
    public static LocalDate lastDayInTerm(Term term, LocalDate packageStart) {
        var end = packageEnd(term.start(), packageStart);
        return term.end() != null && term.end().isBefore(end) ? term.end() : end;
    }

    /**
     * Thay nguồn ngày của ngắn ngày giá tháng trong thời hạn hợp đồng bằng nguồn gói ở ngày bắt đầu gói; các ngày khác
     * của gói không còn là nguồn riêng.
     *
     * @param death ngày qua đời; trong gói thì khoản tính theo số ngày tới ngày đó
     */
    public static List<CostSourceCandidate> group(
            List<CostSourceCandidate> sources,
            Function<Long, Term> terms,
            BiFunction<Long, LocalDate, Package> packages,
            LocalDate death) {
        var result = new ArrayList<CostSourceCandidate>();
        for (var c : sources) {
            if (!"SHORT_TERM_RESIDENTIAL".equals(c.facts().get("residenceType"))
                    || !"MONTH".equals(c.facts().get("billingPeriod"))
                    || !"DAY".equals(c.billingUnit())
                    || !(c.facts().get("contractId") instanceof Number contractId)) {
                result.add(c);
                continue;
            }
            var term = terms.apply(contractId.longValue());
            if (term == null || term.end() != null && c.date().isAfter(term.end())) {
                result.add(c);
                continue;
            }
            var start = packageStart(term.start(), c.date());
            var pkg = packages.apply(contractId.longValue(), start);
            if (pkg.hasDailyItems()) result.add(c);
            else if (c.date().equals(start)) result.add(source(c, start, packageEnd(term.start(), start), pkg, death));
        }
        return result;
    }

    private static CostSourceCandidate source(
            CostSourceCandidate first, LocalDate start, LocalDate end, Package pkg, LocalDate death) {
        var facts = new LinkedHashMap<>(first.facts());
        facts.put("packageStart", start.toString());
        facts.put("packageEnd", end.toString());
        if (death != null && !death.isBefore(start) && death.isBefore(end)) {
            facts.put("chargedDays", (int) ChronoUnit.DAYS.between(start, death) + 1);
            facts.put("packageDays", (int) ChronoUnit.DAYS.between(start, end) + 1);
        }
        return new CostSourceCandidate(
                first.residentId(),
                first.sourceType(),
                first.residentId() + ":P:" + start,
                UNIT,
                start,
                first.occurredAt(),
                first.serviceId(),
                first.costType(),
                "gói",
                "Phí lưu trú gói " + start.format(LABEL) + " – " + end.format(LABEL),
                BigDecimal.ONE,
                first.factor(),
                first.flags(),
                pkg.itemId(),
                first.blockedCode(),
                first.blockedReason(),
                facts);
    }
}
