package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.billing.api.dto.CostType;
import com.eldercare.backend.billing.internal.pricing.service.CostPricingService;
import com.eldercare.backend.billing.internal.pricing.service.CostPricingService.PriceQuote;
import com.eldercare.backend.billing.internal.pricing.service.SourceCostPricing;
import com.eldercare.backend.billing.internal.source.domain.CostSourceCandidate;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** FR-008, FR-009, FR-012 (010), Q-459, Q-464, Q-472: nhánh tính tiền của khoản phát sinh từ nguồn. */
class SourceCostPricingBranchTest {
    private final CostPricingService pricing = mock(CostPricingService.class);
    private SourceCostPricing calculator;

    @BeforeEach
    void setUp() {
        calculator = new SourceCostPricing(pricing);
    }

    private static CostSourceCandidate source(
            String sourceType, String billingUnit, Long serviceId, LocalDate date, Map<String, Object> facts) {
        return new CostSourceCandidate(
                5,
                sourceType,
                "key",
                billingUnit,
                date,
                Instant.parse("2026-11-15T01:00:00Z"),
                serviceId,
                CostType.SERVICE,
                "ngày",
                "mô tả",
                new BigDecimal("2"),
                new BigDecimal("100"),
                Set.of("KEEP"),
                null,
                null,
                null,
                new HashMap<>(facts));
    }

    private void quote(String price, boolean inPackage) {
        var unit = price == null ? null : new BigDecimal(price);
        var quote = new PriceQuote(unit, unit == null ? null : unit.multiply(new BigDecimal("2")), inPackage, null);
        when(pricing.event(anyLong(), anyLong(), any(), any())).thenReturn(quote);
        when(pricing.catalog(anyLong(), any(), any())).thenReturn(quote);
    }

    private static final LocalDate MID = LocalDate.of(2026, 11, 15);
    private static final LocalDate LAST_DAY = LocalDate.of(2026, 11, 30);

    // ---- chung ---------------------------------------------------------------------------------------------------

    @Test
    void calculate_aSourceWithoutAServiceHasNoAmountAndMissesTheUnitPrice() {
        var result = calculator.calculate(source("MEAL", "UNIT", null, MID, Map.of()));

        assertThat(result.amount()).isNull();
        assertThat(result.unitPrice()).isNull();
        assertThat(result.flags()).containsExactlyInAnyOrder("KEEP", "MISSING_UNIT_PRICE");
    }

    @Test
    void calculate_anAdHocSessionUsesTheCatalogPriceOtherwiseTheResidentsPrice() {
        quote("1000", false);

        calculator.calculate(source("MEAL", "UNIT", 9L, MID, Map.of("adHocSession", true)));
        verify(pricing).catalog(9L, MID, new BigDecimal("2"));

        calculator.calculate(source("MEAL", "UNIT", 9L, MID, Map.of("adHocSession", false)));
        verify(pricing).event(5L, 9L, MID, new BigDecimal("2"));
    }

    @Test
    void calculate_anOrdinarySourceTakesTheQuoteAmountAndItsFlags() {
        quote("1000", false);
        var normal = calculator.calculate(source("MEAL", "UNIT", 9L, MID, Map.of("x", 1)));
        quote(null, false);
        var noPrice = calculator.calculate(source("MEAL", "UNIT", 9L, MID, Map.of()));
        quote("1000", true);
        var inPackage = calculator.calculate(source("MEAL", "UNIT", 9L, MID, Map.of()));

        assertThat(normal.amount()).isEqualByComparingTo("2000");
        assertThat(normal.unitPrice()).isEqualByComparingTo("1000");
        assertThat(normal.factor()).isEqualByComparingTo("100");
        assertThat(normal.sourceValues()).containsEntry("x", 1);
        assertThat(normal.flags()).containsExactly("KEEP");
        assertThat(noPrice.flags()).contains("MISSING_UNIT_PRICE");
        assertThat(noPrice.amount()).isNull();
        assertThat(inPackage.flags()).contains("INCLUDED_IN_PACKAGE");
        assertThat(inPackage.amount()).isEqualByComparingTo("2000");
    }

    // ---- phí cố định của hợp đồng ---------------------------------------------------------------------------------

    @Test
    void calculate_aFixedContractFeeIsChargedEvenWhenTheQuoteSaysInPackage() {
        quote("1000", true);

        var residency = calculator.calculate(source("RESIDENCY_DAY", "DAY", 9L, MID, Map.of("billingPeriod", "DAY")));
        var careFee = calculator.calculate(source("MEAL", "DAY:77", 9L, MID, Map.of()));

        assertThat(residency.flags()).doesNotContain("INCLUDED_IN_PACKAGE");
        assertThat(residency.amount()).isEqualByComparingTo("1000");
        assertThat(careFee.flags()).doesNotContain("INCLUDED_IN_PACKAGE");
        assertThat(careFee.amount()).isEqualByComparingTo("2000");
    }

    @Test
    void calculate_aFixedContractFeeWithoutAPriceStaysMissingItsPrice() {
        quote(null, true);

        var result = calculator.calculate(source("MEAL", "DAY:77", 9L, MID, Map.of()));

        assertThat(result.amount()).isNull();
        assertThat(result.flags()).contains("MISSING_UNIT_PRICE");
    }

    // ---- phí lưu trú
    // -------------------------------------------------------------------------------------------------

    private static Map<String, Object> residency(String period, Object... more) {
        var facts = new HashMap<String, Object>();
        if (period != null) facts.put("billingPeriod", period);
        for (int i = 0; i < more.length; i += 2) facts.put((String) more[i], more[i + 1]);
        return facts;
    }

    @Test
    void calculate_residencyNeedsAMonthOrDayBillingPeriod() {
        quote("3000010", false);

        assertThatThrownBy(() -> calculator.calculate(source("RESIDENCY_DAY", "DAY", 9L, MID, residency(null))))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> calculator.calculate(source("RESIDENCY_DAY", "DAY", 9L, MID, residency("SESSION"))))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void calculate_aMonthlyPriceOnADailyLineIsSplitOverTheDaysOfTheMonth() {
        quote("3000010", false);

        var ordinaryDay = calculator.calculate(source("RESIDENCY_DAY", "DAY", 9L, MID, residency("MONTH")));
        var lastDay = calculator.calculate(source("RESIDENCY_DAY", "DAY", 9L, LAST_DAY, residency("MONTH")));

        assertThat(ordinaryDay.amount()).isEqualByComparingTo("100000");
        assertThat(lastDay.amount()).isEqualByComparingTo("100010");
    }

    @Test
    void calculate_aMonthLineIsChargedWholeOrProratedByTheChargedDays() {
        quote("3000000", false);

        var whole = calculator.calculate(source("RESIDENCY_DAY", "MONTH", 9L, MID, residency("MONTH")));
        var prorated = calculator.calculate(
                source("RESIDENCY_DAY", "MONTH", 9L, MID, residency("MONTH", "chargedDays", 10, "daysInMonth", 30)));
        var packageLine = calculator.calculate(
                source("RESIDENCY_DAY", "PACKAGE", 9L, MID, residency("MONTH", "chargedDays", 5, "packageDays", 30)));
        var packageWhole = calculator.calculate(source("RESIDENCY_DAY", "PACKAGE", 9L, MID, residency("MONTH")));

        assertThat(whole.amount()).isEqualByComparingTo("3000000");
        assertThat(prorated.amount()).isEqualByComparingTo("1000000");
        assertThat(packageLine.amount()).isEqualByComparingTo("500000");
        assertThat(packageWhole.amount()).isEqualByComparingTo("3000000");
    }

    @Test
    void calculate_aDailyPeriodUsesTheDailyPriceAndSkipsAMissingPrice() {
        quote("120000", false);
        var daily = calculator.calculate(source("RESIDENCY_DAY", "DAY", 9L, MID, residency("DAY")));
        quote(null, false);
        var missing = calculator.calculate(source("RESIDENCY_DAY", "DAY", 9L, MID, residency("DAY")));

        assertThat(daily.amount()).isEqualByComparingTo("120000");
        assertThat(missing.amount()).isNull();
        assertThat(missing.flags()).contains("MISSING_UNIT_PRICE");
    }

    // ---- phí bán trú
    // -------------------------------------------------------------------------------------------------

    private static Map<String, Object> dayCare(String period, Object... more) {
        return residency(period, more);
    }

    @Test
    void calculate_aMonthlyDayCareFeeIsSplitOverTheScheduledSessions() {
        quote("1000000", false);

        var ordinary = calculator.calculate(source(
                "DAY_CARE_SESSION",
                "SESSION",
                9L,
                MID,
                dayCare("MONTH", "scheduledSessionCount", 8, "lastScheduledSession", false)));
        var last = calculator.calculate(source(
                "DAY_CARE_SESSION",
                "SESSION",
                9L,
                MID,
                dayCare("MONTH", "scheduledSessionCount", 3, "lastScheduledSession", true)));

        // đơn giá 1.000.000 chia 8 buổi, hệ số 100%
        assertThat(ordinary.amount()).isEqualByComparingTo("125000");
        // buổi cuối nhận phần còn lại để cộng đủ giá tháng
        assertThat(last.amount()).isEqualByComparingTo("333334");
    }

    @Test
    void calculate_aSessionPeriodOrAnAdHocSessionIsChargedPerSessionWithTheFactor() {
        quote("200000", false);
        var half = new HashMap<String, Object>(dayCare("SESSION"));
        var session = source("DAY_CARE_SESSION", "SESSION", 9L, MID, half);
        var adHoc = source("DAY_CARE_SESSION", "SESSION", 9L, MID, dayCare("MONTH", "adHocSession", true));
        var halfFactor = new CostSourceCandidate(
                5,
                "DAY_CARE_SESSION",
                "key",
                "SESSION",
                MID,
                Instant.parse("2026-11-15T01:00:00Z"),
                9L,
                CostType.SERVICE,
                "buổi",
                "mô tả",
                BigDecimal.ONE,
                new BigDecimal("50"),
                Set.of(),
                null,
                null,
                null,
                dayCare("SESSION"));

        assertThat(calculator.calculate(session).amount()).isEqualByComparingTo("200000");
        assertThat(calculator.calculate(adHoc).amount()).isEqualByComparingTo("200000");
        assertThat(calculator.calculate(halfFactor).amount()).isEqualByComparingTo("100000");
    }

    @Test
    void calculate_dayCareNeedsASessionOrMonthPeriodUnlessPackagedOrUnpriced() {
        quote("200000", false);
        assertThatThrownBy(() -> calculator.calculate(source("DAY_CARE_SESSION", "SESSION", 9L, MID, dayCare("DAY"))))
                .isInstanceOf(IllegalStateException.class);

        quote("200000", true);
        var packaged = calculator.calculate(source("DAY_CARE_SESSION", "SESSION", 9L, MID, dayCare("DAY")));
        quote(null, false);
        var unpriced = calculator.calculate(source("DAY_CARE_SESSION", "SESSION", 9L, MID, dayCare("DAY")));

        assertThat(packaged.flags()).contains("INCLUDED_IN_PACKAGE");
        assertThat(packaged.amount()).isEqualByComparingTo("400000");
        assertThat(unpriced.amount()).isNull();
    }
}
