package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.billing.api.dto.CostType;
import com.eldercare.backend.billing.internal.pricing.service.*;
import com.eldercare.backend.billing.internal.source.domain.CostSourceCandidate;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class SourceCostPricingTest {

    private static CostSourceCandidate session(Long serviceId, String factor, Map<String, Object> facts) {
        var date = LocalDate.of(2026, 10, 14);
        return new CostSourceCandidate(
                42,
                "DAY_CARE_SESSION",
                "42:" + date + ":1",
                "SESSION",
                date,
                Instant.EPOCH,
                serviceId,
                CostType.DAY_CARE_SESSION_FEE,
                "buổi",
                "Phí buổi bán trú",
                BigDecimal.ONE,
                new BigDecimal(factor),
                Set.of(),
                null,
                null,
                null,
                facts);
    }

    private static CostPricingService.PriceQuote quote(String price) {
        return new CostPricingService.PriceQuote(
                new BigDecimal(price),
                new BigDecimal(price),
                false,
                new CostPricingService.PriceBasis(CostPricingService.BasisKind.CONTRACT, 1L, 1, null, null));
    }

    @Test
    void FR_009_dayCareMonthlyPrice_isSplitOverScheduledSessions_timesAttendanceFactor() {
        var prices = mock(CostPricingService.class);
        when(prices.event(eq(42L), eq(7L), any(), eq(BigDecimal.ONE))).thenReturn(quote("3100000"));
        var facts = Map.<String, Object>of(
                "billingPeriod", "MONTH", "scheduledSessionCount", 20, "lastScheduledSession", false);

        assertThat(new SourceCostPricing(prices)
                        .calculate(session(7L, "100", facts))
                        .amount())
                .isEqualByComparingTo("155000");
        assertThat(new SourceCostPricing(prices)
                        .calculate(session(7L, "50", facts))
                        .amount())
                .isEqualByComparingTo("77500");
    }

    @Test
    void FR_009_sessionPrice_timesAttendanceFactor() {
        var prices = mock(CostPricingService.class);
        when(prices.event(eq(42L), eq(7L), any(), eq(BigDecimal.ONE))).thenReturn(quote("200000"));

        var cost = new SourceCostPricing(prices).calculate(session(7L, "50", Map.of("billingPeriod", "SESSION")));

        assertThat(cost.amount()).isEqualByComparingTo("100000");
        assertThat(cost.unitPrice()).isEqualByComparingTo("200000");
    }

    @Test
    void FR_005b_adHocSession_usesPriceVersion_notMonthlyContractPrice() {
        var prices = mock(CostPricingService.class);
        when(prices.catalog(eq(7L), any(), eq(BigDecimal.ONE))).thenReturn(quote("180000"));

        var cost = new SourceCostPricing(prices)
                .calculate(session(7L, "100", Map.of("billingPeriod", "SESSION", "adHocSession", true)));

        assertThat(cost.amount()).isEqualByComparingTo("180000");
        verify(prices, never()).event(anyLong(), anyLong(), any(), any());
    }

    private static CostSourceCandidate residencyMonth(LocalDate date, Map<String, Object> facts) {
        return new CostSourceCandidate(
                42,
                "RESIDENCY_DAY",
                "42:" + java.time.YearMonth.from(date),
                "MONTH",
                date,
                Instant.EPOCH,
                5L,
                CostType.RESIDENCY_FEE,
                "tháng",
                "Phí lưu trú tháng",
                BigDecimal.ONE,
                new BigDecimal("100"),
                Set.of(),
                null,
                null,
                null,
                facts);
    }

    @Test
    void Q_472_longTermStopMonth_monthlyPriceTimesChargedDays_overDaysInMonth() {
        var prices = mock(CostPricingService.class);
        when(prices.event(eq(42L), eq(5L), any(), eq(BigDecimal.ONE))).thenReturn(quote("9000000"));
        var pricing = new SourceCostPricing(prices);

        assertThat(pricing.calculate(residencyMonth(
                                LocalDate.of(2026, 11, 1),
                                Map.of("billingPeriod", "MONTH", "chargedDays", 23, "daysInMonth", 30)))
                        .amount())
                .isEqualByComparingTo("6900000");
        assertThat(pricing.calculate(residencyMonth(
                                LocalDate.of(2026, 12, 1),
                                Map.of("billingPeriod", "MONTH", "chargedDays", 7, "daysInMonth", 31)))
                        .amount())
                .isEqualByComparingTo("2032258");
        assertThat(pricing.calculate(residencyMonth(
                                LocalDate.of(2026, 12, 1),
                                Map.of("billingPeriod", "MONTH", "chargedDays", 5, "daysInMonth", 31)))
                        .amount())
                .isEqualByComparingTo("1451613");
        assertThat(pricing.calculate(residencyMonth(LocalDate.of(2026, 11, 1), Map.of("billingPeriod", "MONTH")))
                        .amount())
                .isEqualByComparingTo("9000000");
    }

    @Test
    void Q_472_shortTermPackage_fullMonthlyPrice_orByDaysUntilDeath() {
        var prices = mock(CostPricingService.class);
        when(prices.event(eq(42L), eq(5L), any(), eq(BigDecimal.ONE))).thenReturn(quote("6000000"));
        var pricing = new SourceCostPricing(prices);
        var start = LocalDate.of(2026, 11, 1);

        assertThat(pricing.calculate(residencyUnit(start, "PACKAGE", Map.of("billingPeriod", "MONTH")))
                        .amount())
                .isEqualByComparingTo("6000000");
        assertThat(pricing.calculate(residencyUnit(
                                start,
                                "PACKAGE",
                                Map.of("billingPeriod", "MONTH", "chargedDays", 10, "packageDays", 30)))
                        .amount())
                .isEqualByComparingTo("2000000");
    }

    private static CostSourceCandidate residencyUnit(LocalDate date, String unit, Map<String, Object> facts) {
        var c = residencyMonth(date, facts);
        return new CostSourceCandidate(
                c.residentId(),
                c.sourceType(),
                c.sourceId(),
                unit,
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
                c.blockedCode(),
                c.blockedReason(),
                c.facts());
    }
}
