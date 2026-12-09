package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.billing.api.dto.CostType;
import com.eldercare.backend.billing.internal.source.domain.CostSourceCandidate;
import com.eldercare.backend.billing.internal.source.domain.ResidencyMonthFee;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Q-459: nội trú dài hạn giá tháng thu một khoản mỗi tháng; ngắn ngày, giá ngày và tháng có ngày ngắn ngày theo ngày. */
class ResidencyMonthFeeTest {
    private static final YearMonth MONTH = YearMonth.of(2026, 11);

    private CostSourceCandidate day(int day, String type, String period, String blocked, Long existing) {
        LocalDate date = MONTH.atDay(day);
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
                blocked,
                blocked == null ? null : "lý do",
                Map.of("residenceType", type, "billingPeriod", period));
    }

    private CostSourceCandidate day(YearMonth month, int day, String blocked) {
        LocalDate date = month.atDay(day);
        var c = longTerm(1, blocked);
        return new CostSourceCandidate(
                c.residentId(),
                c.sourceType(),
                "42:" + date,
                c.billingUnit(),
                date,
                c.occurredAt(),
                c.serviceId(),
                c.costType(),
                c.unit(),
                c.description(),
                c.quantity(),
                c.factor(),
                c.flags(),
                c.existingItemId(),
                c.blockedCode(),
                c.blockedReason(),
                c.facts());
    }

    /** Ngày {@code from} → {@code to} của tháng; từ ngày sau {@code lastBillable} là ngoài thời gian tính phí. */
    private List<CostSourceCandidate> days(YearMonth month, int from, int to, int lastBillable) {
        return java.util.stream.IntStream.rangeClosed(from, to)
                .mapToObj(d -> day(month, d, d > lastBillable ? "OUTSIDE_BILLING_PERIOD" : null))
                .toList();
    }

    private CostSourceCandidate longTerm(int day, String blocked) {
        return day(day, "LONG_TERM_RESIDENTIAL", "MONTH", blocked, null);
    }

    @Test
    void longTermMonthly_oneItemForTheMonth_datedFirstBillableDay_evenWhenRangeIsPartial() {
        var whole = List.of(longTerm(10, "OUTSIDE_BILLING_PERIOD"), longTerm(11, null), longTerm(12, null));

        var selected = ResidencyMonthFee.select(MONTH, whole, whole.subList(2, 3), null, null);

        assertThat(selected).singleElement().satisfies(c -> {
            assertThat(c.sourceId()).isEqualTo("42:2026-11");
            assertThat(c.billingUnit()).isEqualTo("MONTH");
            assertThat(c.date()).isEqualTo(MONTH.atDay(11));
            assertThat(c.unit()).isEqualTo("tháng");
            assertThat(c.description()).isEqualTo("Phí lưu trú tháng 11/2026");
            assertThat(c.blockedCode()).isNull();
            assertThat(c.existingItemId()).isNull();
        });
    }

    @Test
    void bedReleasedPartway_monthStillCharged_wholeMonthReleased_blocked() {
        var partly = List.of(longTerm(1, null), longTerm(2, "NOT_A_BILLABLE_EVENT"));
        assertThat(ResidencyMonthFee.select(MONTH, partly, partly, 9L, null))
                .singleElement()
                .satisfies(c -> {
                    assertThat(c.blockedCode()).isNull();
                    assertThat(c.existingItemId()).isEqualTo(9L);
                });

        var all = List.of(longTerm(1, "NOT_A_BILLABLE_EVENT"), longTerm(2, "NOT_A_BILLABLE_EVENT"));
        assertThat(ResidencyMonthFee.select(MONTH, all, all, null, null))
                .singleElement()
                .satisfies(c -> assertThat(c.blockedCode()).isEqualTo("NOT_A_BILLABLE_EVENT"));
    }

    @Test
    void shortTermAnyDay_orDayPrice_staysDaily() {
        var mixed = List.of(day(1, "SHORT_TERM_RESIDENTIAL", "MONTH", null, null), longTerm(2, null));
        assertThat(ResidencyMonthFee.select(MONTH, mixed, mixed, null, null)).isEqualTo(mixed);

        var daily = List.of(day(1, "LONG_TERM_RESIDENTIAL", "DAY", null, null));
        assertThat(ResidencyMonthFee.select(MONTH, daily, daily, null, null)).isEqualTo(daily);
    }

    @Test
    void monthWithExistingDailyItems_staysDaily() {
        var whole = List.of(day(1, "LONG_TERM_RESIDENTIAL", "MONTH", null, 7L), longTerm(2, null));

        assertThat(ResidencyMonthFee.select(MONTH, whole, whole, null, null)).isEqualTo(whole);
    }

    @Test
    void monthSwitchedToDaily_afterMonthItem_cancelsMonthSourceAndHoldsDailyOnes() {
        var mixed = List.of(longTerm(1, null), day(2, "SHORT_TERM_RESIDENTIAL", "MONTH", null, null));

        var selected = ResidencyMonthFee.select(MONTH, mixed, mixed, 9L, null);

        assertThat(selected).hasSize(3);
        assertThat(selected.getFirst().billingUnit()).isEqualTo("MONTH");
        assertThat(selected.getFirst().blockedCode()).isEqualTo("NOT_A_BILLABLE_EVENT");
        assertThat(selected.subList(1, 3))
                .allSatisfy(c -> assertThat(c.blockedCode()).isEqualTo("COST_ITEM_ALREADY_EXISTS"));
    }

    private static final YearMonth DEC = YearMonth.of(2026, 12);

    @Test
    void Q_472_stopInMonth_monthItemCarriesChargedDays_untilStop() {
        var nov = days(MONTH, 1, 30, 23);

        assertThat(ResidencyMonthFee.select(MONTH, nov, nov, null, MONTH.atDay(23)))
                .singleElement()
                .satisfies(c -> {
                    assertThat(c.blockedCode()).isNull();
                    assertThat(c.facts()).containsEntry("chargedDays", 23).containsEntry("daysInMonth", 30);
                });
    }

    @Test
    void Q_472_monthAfterStop_blocked_noChargedDays() {
        var dec = days(DEC, 1, 7, 0);

        assertThat(ResidencyMonthFee.select(DEC, dec, dec, null, MONTH.atDay(23)))
                .singleElement()
                .satisfies(c -> {
                    assertThat(c.blockedCode()).isEqualTo("OUTSIDE_BILLING_PERIOD");
                    assertThat(c.facts()).doesNotContainKey("chargedDays");
                });
    }

    @Test
    void Q_472_stopOnContractExpiry_previousMonthFull_stopMonthByDays() {
        var nov = days(MONTH, 1, 30, 30);
        var dec = days(DEC, 1, 7, 7);

        assertThat(ResidencyMonthFee.select(MONTH, nov, nov, null, DEC.atDay(7)))
                .singleElement()
                .satisfies(c -> assertThat(c.facts()).doesNotContainKey("chargedDays"));
        assertThat(ResidencyMonthFee.select(DEC, dec, dec, null, DEC.atDay(7)))
                .singleElement()
                .satisfies(c ->
                        assertThat(c.facts()).containsEntry("chargedDays", 7).containsEntry("daysInMonth", 31));
    }

    @Test
    void Q_472_startAndStopInSameMonth_countsFromFirstBillableDay() {
        // Hợp đồng bắt đầu 05/11, qua đời 20/11: ngày trước 05/11 không thuộc hợp đồng nên không có trong tháng.
        var nov = days(MONTH, 5, 30, 20);

        assertThat(ResidencyMonthFee.select(MONTH, nov, nov, null, MONTH.atDay(20)))
                .singleElement()
                .satisfies(c -> {
                    assertThat(c.date()).isEqualTo(MONTH.atDay(5));
                    assertThat(c.facts()).containsEntry("chargedDays", 16).containsEntry("daysInMonth", 30);
                });
    }

    /**
     * Chạy thử BF-10 (2026-12-07): qua đời trước ngày hết hạn hợp đồng cùng tháng, các ngày sau ngày hết hạn không còn nội
     * dung hợp đồng; khoản tháng vẫn giữ một khoản, không hủy để lập lại theo ngày.
     */
    @Test
    void Q_472_deathBeforeContractEndInSameMonth_daysWithoutContract_keepOneMonthItem() {
        var nov = new java.util.ArrayList<>(days(MONTH, 1, 13, 7));
        for (int d = 14; d <= 30; d++) {
            var c = day(MONTH, d, "OUTSIDE_BILLING_PERIOD");
            nov.add(new CostSourceCandidate(
                    c.residentId(),
                    c.sourceType(),
                    c.sourceId(),
                    c.billingUnit(),
                    c.date(),
                    c.occurredAt(),
                    null,
                    c.costType(),
                    c.unit(),
                    c.description(),
                    c.quantity(),
                    c.factor(),
                    c.flags(),
                    null,
                    c.blockedCode(),
                    c.blockedReason(),
                    Map.of()));
        }

        assertThat(ResidencyMonthFee.select(MONTH, nov, nov, 9L, MONTH.atDay(7)))
                .singleElement()
                .satisfies(c -> {
                    assertThat(c.existingItemId()).isEqualTo(9L);
                    assertThat(c.blockedCode()).isNull();
                    assertThat(c.facts()).containsEntry("chargedDays", 7);
                });
    }

    @Test
    void Q_472_stopOnLastDayOfMonth_afterMidMonthStart_stillByDays() {
        var nov = days(MONTH, 15, 30, 30);

        assertThat(ResidencyMonthFee.select(MONTH, nov, nov, null, MONTH.atDay(30)))
                .singleElement()
                .satisfies(c -> assertThat(c.facts()).containsEntry("chargedDays", 16));
    }
}
