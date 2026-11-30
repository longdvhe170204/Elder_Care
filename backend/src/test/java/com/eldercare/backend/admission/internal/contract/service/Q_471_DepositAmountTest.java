package com.eldercare.backend.admission.internal.contract.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent.ArrivalLine;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent.ServiceLine;
import com.eldercare.backend.admission.internal.contract.domain.ServiceKind;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * Q-471 (chủ dự án chốt 2026-11-30; 004 FR-030): khoản cần đặt cọc = CFG-M02-19 tháng × phí cố định một tháng (phí lưu trú
 * hoặc buổi bán trú, chăm sóc theo mức, phụ phí chăm sóc). Giá ngày × 30 hoặc × số ngày của hợp đồng ngắn ngày dưới 30 ngày;
 * giá buổi × số buổi một tuần theo lịch đến × 4; dịch vụ đi kèm không vào cọc; thiếu đơn giá thì chưa tính được.
 */
class Q_471_DepositAmountTest {

    private static final long CARE = 1;
    private static final long ROOM = 2;
    private static final long SUPPLEMENT = 3;
    private static final long REHAB = 4;
    private static final long ROOM_DAY = 5;
    private static final long SESSION = 6;

    private static final Map<Long, ServiceKind> KINDS = Map.of(
            CARE, new ServiceKind("CARE", CareLevel.BASIC, null, BillingPeriod.MONTH, true),
            ROOM, new ServiceKind("RESIDENCY_FEE", null, 101L, BillingPeriod.MONTH, true),
            SUPPLEMENT, new ServiceKind("CARE_SUPPLEMENT", null, null, BillingPeriod.MONTH, true),
            REHAB, new ServiceKind("REHABILITATION", null, null, BillingPeriod.OCCURRENCE, true),
            ROOM_DAY, new ServiceKind("RESIDENCY_FEE", null, 101L, BillingPeriod.DAY, true),
            SESSION, new ServiceKind("DAY_CARE_SESSION", null, null, BillingPeriod.SESSION, true));

    private static final Map<Long, BigDecimal> PRICES = Map.of(
            CARE, money(5_000_000),
            ROOM, money(4_000_000),
            SUPPLEMENT, money(1_500_000),
            REHAB, money(300_000),
            ROOM_DAY, money(200_000),
            SESSION, money(250_000));

    @Test
    void monthlyContract_sumsFixedFees_withoutAccompanyingServices() {
        ContractContent c = content(
                ResidenceType.LONG_TERM_RESIDENTIAL,
                null,
                List.of(line(CARE), line(ROOM), line(SUPPLEMENT), line(REHAB)),
                List.of());

        assertThat(DepositAmount.of(c, 1, KINDS::get, Q_471_DepositAmountTest::price))
                .isEqualByComparingTo("10500000");
        assertThat(DepositAmount.of(c, 2, KINDS::get, Q_471_DepositAmountTest::price))
                .isEqualByComparingTo("21000000");
    }

    @Test
    void customUnitPrice_isUsedInsteadOfStandardPrice() {
        ServiceLine room = new ServiceLine(ROOM, false, BigDecimal.ONE, money(3_000_000));
        ContractContent c = content(ResidenceType.LONG_TERM_RESIDENTIAL, null, List.of(line(CARE), room), List.of());

        assertThat(DepositAmount.of(c, 1, KINDS::get, Q_471_DepositAmountTest::price))
                .isEqualByComparingTo("8000000");
    }

    @Test
    void dailyShortStay_usesThirtyDays_orTheContractDaysWhenShorter() {
        ContractContent month = content(
                ResidenceType.SHORT_TERM_RESIDENTIAL, LocalDate.of(2026, 12, 31), List.of(line(ROOM_DAY)), List.of());
        ContractContent tenDays = content(
                ResidenceType.SHORT_TERM_RESIDENTIAL, LocalDate.of(2026, 12, 10), List.of(line(ROOM_DAY)), List.of());

        assertThat(DepositAmount.of(month, 1, KINDS::get, Q_471_DepositAmountTest::price))
                .isEqualByComparingTo("6000000");
        assertThat(DepositAmount.of(tenDays, 1, KINDS::get, Q_471_DepositAmountTest::price))
                .isEqualByComparingTo("2000000");
    }

    @Test
    void sessionDayCare_usesWeeklySessionsTimesFour() {
        List<ArrivalLine> schedule = List.of(arrival(1), arrival(3), arrival(5));
        ContractContent c = content(ResidenceType.DAY_CARE, null, List.of(line(SESSION)), schedule);

        assertThat(DepositAmount.of(c, 1, KINDS::get, Q_471_DepositAmountTest::price))
                .isEqualByComparingTo("3000000");
    }

    @Test
    void missingPrice_cannotBeComputed() {
        ContractContent c =
                content(ResidenceType.LONG_TERM_RESIDENTIAL, null, List.of(line(CARE), line(ROOM)), List.of());

        assertThat(DepositAmount.of(
                        c, 1, KINDS::get, id -> id == ROOM ? Optional.empty() : Optional.of(PRICES.get(id))))
                .isNull();
    }

    @Test
    void addendumSnapshot_usesRecordedPrices_beforeTodaysPrice() {
        String json = """
                {"startDate":"2026-12-01","endDate":null,
                 "services":[{"serviceId":1,"quantity":1,"customUnitPrice":null,"recordedUnitPrice":4500000},
                               {"serviceId":2,"quantity":1,"customUnitPrice":null,"recordedUnitPrice":null},
                               {"serviceId":4,"quantity":1,"customUnitPrice":null,"recordedUnitPrice":300000}],
                 "arrivalSchedule":[]}""";

        assertThat(DepositAmount.ofSnapshot(
                        JsonMapper.builder().build().readTree(json), 1, KINDS::get, Q_471_DepositAmountTest::price))
                .isEqualByComparingTo("8500000");
    }

    private static ContractContent content(
            ResidenceType type, LocalDate endDate, List<ServiceLine> services, List<ArrivalLine> schedule) {
        return new ContractContent(
                type,
                LocalDate.of(2026, 12, 1),
                endDate,
                CareLevel.BASIC,
                101L,
                null,
                BillingPeriod.MONTH,
                services,
                false,
                null,
                null,
                schedule,
                null);
    }

    private static ServiceLine line(long serviceId) {
        return new ServiceLine(serviceId, false, BigDecimal.ONE, null);
    }

    private static ArrivalLine arrival(int dayOfWeek) {
        return new ArrivalLine(dayOfWeek, null, LocalTime.of(7, 30), LocalTime.of(16, 30));
    }

    private static Optional<BigDecimal> price(long serviceId) {
        return Optional.ofNullable(PRICES.get(serviceId));
    }

    private static BigDecimal money(long value) {
        return BigDecimal.valueOf(value);
    }
}
