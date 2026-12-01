package com.eldercare.backend.admission.internal.contract.service;

import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent.ArrivalLine;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent.ServiceLine;
import com.eldercare.backend.admission.internal.contract.domain.ServiceKind;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import tools.jackson.databind.JsonNode;

/**
 * Khoản cần đặt cọc do hệ thống tính (Q-479, 004 FR-030): CFG-M02-19 tháng × phí cố định một tháng của hợp đồng. Phí cố định
 * là phí lưu trú hoặc buổi bán trú, phí chăm sóc theo mức, phụ phí chăm sóc; dịch vụ đi kèm không vào cọc. Dòng giá tháng lấy
 * đơn giá; giá ngày × 30, hợp đồng có ngày kết thúc dưới 30 ngày thì × số ngày của hợp đồng; giá buổi × số buổi một tuần theo
 * lịch đến × 4. Đơn giá là đơn giá riêng của dòng nếu có, không thì đơn giá chuẩn tại ngày bắt đầu. Phụ lục đổi phí cố định
 * thì tính lại trên nội dung phiên bản mới ({@link #ofSnapshot}).
 */
public final class DepositAmount {

    static final Set<String> FIXED_TYPES = Set.of("CARE", "RESIDENCY_FEE", "DAY_CARE_SESSION", "CARE_SUPPLEMENT");
    /** Ứng trước tháng đầu (Q-484): phí cố định trừ phụ phí chăm sóc (tính vào bảng chi phí cuối kỳ). */
    static final Set<String> ADVANCE_TYPES = Set.of("CARE", "RESIDENCY_FEE", "DAY_CARE_SESSION");

    static final int DAYS_PER_MONTH = 30;
    static final int WEEKS_PER_MONTH = 4;

    private DepositAmount() {}

    /**
     * Khoản cọc trên nội dung phiên bản hợp đồng dạng JSON (bản chụp của {@code ContractSnapshot}, phụ lục đã dựng): đơn giá
     * của dòng là giá riêng, rồi đơn giá đã ghi lúc ký hoặc lúc áp dụng phụ lục, rồi {@code standardPrice}.
     */
    public static BigDecimal ofSnapshot(
            JsonNode content,
            int months,
            Function<Long, ServiceKind> kinds,
            Function<Long, Optional<BigDecimal>> standardPrice) {
        List<ServiceLine> services = new ArrayList<>();
        for (JsonNode line : content.path("services")) {
            BigDecimal price = decimal(line.get("customUnitPrice"));
            if (price == null) {
                price = decimal(line.get("recordedUnitPrice"));
            }
            BigDecimal quantity = decimal(line.get("quantity"));
            services.add(new ServiceLine(line.get("serviceId").asLong(), false, quantity, price));
        }
        List<ArrivalLine> schedule = new ArrayList<>();
        for (JsonNode line : content.path("arrivalSchedule")) {
            JsonNode day = line.get("dayOfWeek");
            schedule.add(new ArrivalLine(day == null || day.isNull() ? null : day.asInt(), null, null, null));
        }
        ContractContent parsed = new ContractContent(
                null,
                date(content.get("startDate")),
                date(content.get("endDate")),
                null,
                null,
                null,
                null,
                services,
                false,
                null,
                null,
                schedule,
                null);
        return of(parsed, months, kinds, standardPrice);
    }

    private static BigDecimal decimal(JsonNode node) {
        return node == null || node.isNull() ? null : node.decimalValue();
    }

    private static LocalDate date(JsonNode node) {
        return node == null || node.isNull() ? null : LocalDate.parse(node.asString());
    }

    /** Khoản cọc; {@code null} khi một dòng phí cố định chưa có đơn giá tại ngày bắt đầu. */
    static BigDecimal of(
            ContractContent content,
            int months,
            Function<Long, ServiceKind> kinds,
            Function<Long, Optional<BigDecimal>> standardPrice) {
        BigDecimal monthly = monthly(content, FIXED_TYPES, kinds, standardPrice);
        return monthly == null ? null : monthly.multiply(BigDecimal.valueOf(months));
    }

    /**
     * Ứng trước tháng đầu (Q-484): một tháng phí lưu trú hoặc buổi bán trú và phí chăm sóc theo mức, quy đổi giá ngày, giá
     * buổi như khoản cọc; {@code null} khi thiếu đơn giá.
     */
    static BigDecimal advance(
            ContractContent content,
            Function<Long, ServiceKind> kinds,
            Function<Long, Optional<BigDecimal>> standardPrice) {
        return monthly(content, ADVANCE_TYPES, kinds, standardPrice);
    }

    private static BigDecimal monthly(
            ContractContent content,
            Set<String> types,
            Function<Long, ServiceKind> kinds,
            Function<Long, Optional<BigDecimal>> standardPrice) {
        BigDecimal monthly = BigDecimal.ZERO;
        for (ServiceLine line : content.services()) {
            ServiceKind kind = kinds.apply(line.serviceId());
            if (!types.contains(kind.type())) {
                continue;
            }
            BigDecimal price = line.customUnitPrice() != null
                    ? line.customUnitPrice()
                    : standardPrice.apply(line.serviceId()).orElse(null);
            if (price == null) {
                return null;
            }
            BigDecimal quantity = line.quantity() == null ? BigDecimal.ONE : line.quantity();
            monthly = monthly.add(price.multiply(quantity)
                    .multiply(BigDecimal.valueOf(unitsPerMonth(content, kind.billingPeriod()))));
        }
        return monthly;
    }

    private static long unitsPerMonth(ContractContent content, BillingPeriod period) {
        return switch (period) {
            case MONTH -> 1;
            case DAY ->
                content.endDate() == null
                        ? DAYS_PER_MONTH
                        : Math.min(DAYS_PER_MONTH, ChronoUnit.DAYS.between(content.startDate(), content.endDate()) + 1);
            case SESSION ->
                content.arrivalSchedule().stream()
                                .filter(a -> a.dayOfWeek() != null)
                                .count()
                        * WEEKS_PER_MONTH;
            default -> 0;
        };
    }
}
