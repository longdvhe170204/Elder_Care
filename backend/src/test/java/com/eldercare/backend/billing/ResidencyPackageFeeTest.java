package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.billing.api.dto.CostType;
import com.eldercare.backend.billing.internal.source.domain.CostSourceCandidate;
import com.eldercare.backend.billing.internal.source.domain.ResidencyPackageFee;
import com.eldercare.backend.billing.internal.source.domain.ResidencyPackageFee.Package;
import com.eldercare.backend.billing.internal.source.domain.ResidencyPackageFee.Term;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** Q-472: nội trú ngắn ngày giá tháng thu một khoản cho mỗi gói 1 tháng. */
class ResidencyPackageFeeTest {
    private static final LocalDate START = LocalDate.of(2026, 11, 15);
    private static final Term TERM = new Term(START, LocalDate.of(2026, 12, 14));

    private CostSourceCandidate day(LocalDate date, String type, String period, Long existing) {
        return new CostSourceCandidate(
                42,
                "RESIDENCY_DAY",
                "42:" + date,
                "DAY",
                date,
                null,
                5L,
                CostType.RESIDENCY_FEE,
                "ngày",
                "Phí lưu trú",
                BigDecimal.ONE,
                new BigDecimal("100"),
                Set.of(),
                existing,
                null,
                null,
                Map.of("residenceType", type, "billingPeriod", period, "contractId", 7L));
    }

    private CostSourceCandidate shortTerm(LocalDate date) {
        return day(date, "SHORT_TERM_RESIDENTIAL", "MONTH", null);
    }

    private List<CostSourceCandidate> shortTermDays(LocalDate from, LocalDate to) {
        return IntStream.rangeClosed(0, (int) (to.toEpochDay() - from.toEpochDay()))
                .mapToObj(i -> shortTerm(from.plusDays(i)))
                .toList();
    }

    private static List<CostSourceCandidate> group(List<CostSourceCandidate> days, Package pkg, LocalDate death) {
        return ResidencyPackageFee.group(days, contract -> TERM, (contract, start) -> pkg, death);
    }

    @Test
    void packageStart_isContractStartPlusWholeMonths() {
        assertThat(ResidencyPackageFee.packageStart(START, LocalDate.of(2026, 11, 20)))
                .isEqualTo(START);
        assertThat(ResidencyPackageFee.packageStart(START, LocalDate.of(2026, 12, 14)))
                .isEqualTo(START);
        assertThat(ResidencyPackageFee.packageStart(START, LocalDate.of(2026, 12, 15)))
                .isEqualTo(LocalDate.of(2026, 12, 15));
        var endOfJanuary = LocalDate.of(2027, 1, 31);
        assertThat(ResidencyPackageFee.packageStart(endOfJanuary, LocalDate.of(2027, 2, 27)))
                .isEqualTo(endOfJanuary);
        assertThat(ResidencyPackageFee.packageStart(endOfJanuary, LocalDate.of(2027, 2, 28)))
                .isEqualTo(LocalDate.of(2027, 2, 28));
    }

    @Test
    void shortTermMonthly_oneSourceForThePackage_datedPackageStart() {
        var days = shortTermDays(START, LocalDate.of(2026, 11, 30));

        assertThat(group(days, new Package(null, false), null)).singleElement().satisfies(c -> {
            assertThat(c.sourceId()).isEqualTo("42:P:2026-11-15");
            assertThat(c.billingUnit()).isEqualTo("PACKAGE");
            assertThat(c.date()).isEqualTo(START);
            assertThat(c.unit()).isEqualTo("gói");
            assertThat(c.description()).isEqualTo("Phí lưu trú gói 15/11/2026 – 14/12/2026");
            assertThat(c.facts()).containsEntry("packageEnd", "2026-12-14").doesNotContainKey("chargedDays");
        });
    }

    @Test
    void rangeStartingMidPackage_returnsNothingForThatPackage() {
        var december = shortTermDays(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 14));

        assertThat(group(december, new Package(null, false), null)).isEmpty();
    }

    @Test
    void existingPackageItem_isCarried() {
        assertThat(group(List.of(shortTerm(START)), new Package(9L, false), null))
                .singleElement()
                .satisfies(c -> assertThat(c.existingItemId()).isEqualTo(9L));
    }

    @Test
    void deathInsidePackage_chargedDaysUntilDeath_overPackageDays() {
        assertThat(group(List.of(shortTerm(START)), new Package(null, false), LocalDate.of(2026, 11, 24)))
                .singleElement()
                .satisfies(c ->
                        assertThat(c.facts()).containsEntry("chargedDays", 10).containsEntry("packageDays", 30));
    }

    @Test
    void packageWithDailyItemsFromBefore_staysDaily() {
        var days = List.of(day(START, "SHORT_TERM_RESIDENTIAL", "MONTH", 3L), shortTerm(START.plusDays(1)));

        assertThat(group(days, new Package(null, true), null)).isEqualTo(days);
    }

    /** Chạy thử BF-10 (2026-12-07): khoản ngày quá hạn hợp đồng không làm gói bị coi là đã tính theo ngày. */
    @Test
    void lastDayInTerm_stopsAtContractEnd() {
        assertThat(ResidencyPackageFee.lastDayInTerm(TERM, START)).isEqualTo(LocalDate.of(2026, 12, 14));
        assertThat(ResidencyPackageFee.lastDayInTerm(new Term(START, LocalDate.of(2026, 12, 20)), START.plusMonths(1)))
                .isEqualTo(LocalDate.of(2026, 12, 20));
        assertThat(ResidencyPackageFee.lastDayInTerm(new Term(START, null), START))
                .isEqualTo(LocalDate.of(2026, 12, 14));
    }

    @Test
    void overdueDays_dayPrice_andLongTerm_untouched() {
        var overdue = shortTerm(LocalDate.of(2026, 12, 15));
        var dayPrice = day(START, "SHORT_TERM_RESIDENTIAL", "DAY", null);
        var longTerm = day(START, "LONG_TERM_RESIDENTIAL", "MONTH", null);

        assertThat(group(List.of(overdue, dayPrice, longTerm), new Package(null, false), null))
                .containsExactly(overdue, dayPrice, longTerm);
    }
}
