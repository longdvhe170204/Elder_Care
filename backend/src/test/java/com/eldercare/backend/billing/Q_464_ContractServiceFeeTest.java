package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.api.dto.ServiceType;
import com.eldercare.backend.admission.api.dto.ServiceView;
import com.eldercare.backend.billing.api.dto.CostType;
import com.eldercare.backend.billing.internal.pricing.service.CostPricingService;
import com.eldercare.backend.billing.internal.pricing.service.SourceCostPricing;
import com.eldercare.backend.billing.internal.source.domain.ContractServiceFees;
import com.eldercare.backend.billing.internal.source.domain.CostSourceCandidate;
import com.eldercare.backend.billing.internal.source.domain.ResidencyMonthFee;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Q-464: phí chăm sóc theo mức, phụ phí chăm sóc là phí tháng của hợp đồng, đi kèm nguồn ngày lưu trú, tính như phí lưu
 * trú: dài hạn trọn tháng khi dòng có hiệu lực cả tháng; dòng thêm giữa tháng chia theo ngày; dấu "thuộc gói" không làm
 * khoản bằng 0.
 */
class Q_464_ContractServiceFeeTest {

    private static final ServiceView CARE =
            new ServiceView(9, ServiceType.CARE, "Chăm sóc cơ bản", "tháng", BillingPeriod.MONTH, true, null);
    private static final ServiceView SONDE = new ServiceView(
            11, ServiceType.CARE_SUPPLEMENT, "Nuôi ăn qua sonde", "tháng", BillingPeriod.MONTH, true, null);

    private static CostSourceCandidate residencyDay(LocalDate date, String residenceType) {
        return new CostSourceCandidate(
                42,
                "RESIDENCY_DAY",
                "42:" + date,
                "DAY",
                date,
                Instant.EPOCH,
                5L,
                CostType.RESIDENCY_FEE,
                "ngày",
                "Phí lưu trú",
                BigDecimal.ONE,
                new BigDecimal("100"),
                Set.of(),
                null,
                null,
                null,
                Map.of("residenceType", residenceType, "billingPeriod", "DAY"));
    }

    private static CostPricingService.PriceQuote quote(String price, boolean inPackage) {
        return new CostPricingService.PriceQuote(
                new BigDecimal(price),
                inPackage ? BigDecimal.ZERO : new BigDecimal(price),
                inPackage,
                new CostPricingService.PriceBasis(CostPricingService.BasisKind.CONTRACT, 1L, 1, null, null));
    }

    @Test
    void Q_464_derive_sameSourceId_serviceUnit_ownBillingPeriod() {
        var host = residencyDay(LocalDate.of(2026, 11, 3), "SHORT_TERM_RESIDENTIAL");

        var fee = ContractServiceFees.derive(host, "DAY", SONDE, 77L, null, null);

        assertThat(fee.sourceId()).isEqualTo("42:2026-11-03");
        assertThat(fee.billingUnit()).isEqualTo("DAY:11");
        assertThat(fee.serviceId()).isEqualTo(11L);
        assertThat(fee.costType()).isEqualTo(CostType.SERVICE);
        assertThat(fee.description()).isEqualTo("Phụ phí chăm sóc: Nuôi ăn qua sonde");
        assertThat(fee.facts()).containsEntry("billingPeriod", "MONTH");
        assertThat(fee.existingItemId()).isEqualTo(77L);
        assertThat(ContractServiceFees.baseUnit("MONTH:11")).isEqualTo("MONTH");
        assertThat(ContractServiceFees.isServiceUnit("DAY")).isFalse();
    }

    @Test
    void Q_464_longTermLineCoveringWholeMonth_isOneMonthItem_otherwiseDaily() {
        var month = YearMonth.of(2026, 11);
        var days = new ArrayList<CostSourceCandidate>();
        for (var d = month.atDay(1); !d.isAfter(month.atEndOfMonth()); d = d.plusDays(1))
            days.add(ContractServiceFees.derive(
                    residencyDay(d, "LONG_TERM_RESIDENTIAL"), "DAY", CARE, null, null, null));

        var whole = ResidencyMonthFee.select(
                month, days, days, null, null, "MONTH:9", "Phí chăm sóc: Chăm sóc cơ bản", true);
        assertThat(whole).singleElement().satisfies(c -> {
            assertThat(c.sourceId()).isEqualTo("42:2026-11");
            assertThat(c.billingUnit()).isEqualTo("MONTH:9");
            assertThat(c.description()).isEqualTo("Phí chăm sóc: Chăm sóc cơ bản tháng 11/2026");
        });

        // Dòng thêm từ ngày 21 (phụ lục): không phủ cả tháng thì giữ nguồn theo ngày
        List<CostSourceCandidate> partial = days.subList(20, days.size());
        assertThat(ResidencyMonthFee.select(month, partial, partial, null, null, "MONTH:9", "x", false))
                .hasSize(10)
                .allSatisfy(c -> assertThat(c.billingUnit()).isEqualTo("DAY:9"));
    }

    @Test
    void Q_464_dailyServiceUnit_splitsMonthlyPrice_andIgnoresPackageFlag() {
        var prices = mock(CostPricingService.class);
        when(prices.event(eq(42L), eq(9L), any(), eq(BigDecimal.ONE))).thenReturn(quote("3000000", true));
        var day = ContractServiceFees.derive(
                residencyDay(LocalDate.of(2026, 11, 3), "SHORT_TERM_RESIDENTIAL"), "DAY", CARE, null, null, null);

        var cost = new SourceCostPricing(prices).calculate(day);

        assertThat(cost.amount()).isEqualByComparingTo("100000");
        assertThat(cost.flags()).doesNotContain("INCLUDED_IN_PACKAGE");
    }

    @Test
    void Q_464_residencyFee_withPackageFlag_isStillCharged() {
        var prices = mock(CostPricingService.class);
        when(prices.event(eq(42L), eq(5L), any(), eq(BigDecimal.ONE))).thenReturn(quote("3000000", true));
        var day = residencyDay(LocalDate.of(2026, 11, 3), "SHORT_TERM_RESIDENTIAL");
        var monthly = new CostSourceCandidate(
                day.residentId(),
                day.sourceType(),
                day.sourceId(),
                day.billingUnit(),
                day.date(),
                day.occurredAt(),
                day.serviceId(),
                day.costType(),
                day.unit(),
                day.description(),
                day.quantity(),
                day.factor(),
                day.flags(),
                null,
                null,
                null,
                Map.of("residenceType", "SHORT_TERM_RESIDENTIAL", "billingPeriod", "MONTH"));

        var cost = new SourceCostPricing(prices).calculate(monthly);

        assertThat(cost.amount()).isEqualByComparingTo("100000");
        assertThat(cost.flags()).doesNotContain("INCLUDED_IN_PACKAGE");
    }

    @Test
    void Q_464_monthServiceUnit_chargesFullMonthlyPrice() {
        var prices = mock(CostPricingService.class);
        when(prices.event(eq(42L), eq(9L), any(), eq(BigDecimal.ONE))).thenReturn(quote("3000000", false));
        var month = ResidencyMonthFee.select(
                        YearMonth.of(2026, 11),
                        List.of(ContractServiceFees.derive(
                                residencyDay(LocalDate.of(2026, 11, 1), "LONG_TERM_RESIDENTIAL"),
                                "DAY",
                                CARE,
                                null,
                                null,
                                null)),
                        List.of(),
                        null,
                        null,
                        "MONTH:9",
                        "Phí chăm sóc",
                        true)
                .getFirst();

        assertThat(new SourceCostPricing(prices).calculate(month).amount()).isEqualByComparingTo("3000000");
    }
}
