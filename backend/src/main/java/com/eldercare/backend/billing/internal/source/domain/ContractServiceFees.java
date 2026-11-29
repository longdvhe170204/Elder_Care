package com.eldercare.backend.billing.internal.source.domain;

import com.eldercare.backend.admission.api.dto.ContractContentView;
import com.eldercare.backend.admission.api.dto.ServiceType;
import com.eldercare.backend.admission.api.dto.ServiceView;
import com.eldercare.backend.billing.api.dto.CostType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Q-464: phí dịch vụ tháng theo hợp đồng (phí chăm sóc theo mức {@code CARE}, phụ phí chăm sóc {@code CARE_SUPPLEMENT}) đi
 * kèm nguồn ngày lưu trú hoặc buổi bán trú có lịch, cùng mã nguồn, đơn vị {@code <đơn vị nguồn>:<mã dịch vụ>} ({@code
 * DAY:12}, {@code MONTH:12}, {@code SESSION:12}). Tính như phí lưu trú: kỳ tính của dịch vụ (tháng) chia theo ngày, theo
 * buổi có lịch, hoặc trọn tháng với nội trú dài hạn (Q-459).
 */
public final class ContractServiceFees {

    public static final Set<ServiceType> TYPES = Set.of(ServiceType.CARE, ServiceType.CARE_SUPPLEMENT);

    private ContractServiceFees() {}

    /** Dòng phí chăm sóc theo mức, phụ phí chăm sóc trong nội dung hợp đồng, theo mã dịch vụ. */
    public static List<ServiceView> lines(ContractContentView contract, Function<Long, Optional<ServiceView>> service) {
        var result = new ArrayList<ServiceView>();
        for (var line : contract.content().path("services")) {
            service.apply(line.path("serviceId").asLong())
                    .filter(v -> TYPES.contains(v.type()))
                    .ifPresent(result::add);
        }
        result.sort(Comparator.comparingLong(ServiceView::id));
        return result;
    }

    public static String unit(String baseUnit, long serviceId) {
        return baseUnit + ":" + serviceId;
    }

    /** Đơn vị nguồn gốc ({@code DAY}, {@code MONTH}, {@code SESSION}) của một đơn vị tính phí. */
    public static String baseUnit(String billingUnit) {
        int colon = billingUnit.indexOf(':');
        return colon < 0 ? billingUnit : billingUnit.substring(0, colon);
    }

    /** Đơn vị của một dòng phí dịch vụ tháng theo hợp đồng (không phải phí lưu trú, phí buổi). */
    public static boolean isServiceUnit(String billingUnit) {
        return billingUnit.indexOf(':') >= 0;
    }

    /**
     * Nguồn phí dịch vụ của dòng {@code service} trong hợp đồng, cùng ngày, cùng mã nguồn với {@code host} (nguồn phí lưu
     * trú hoặc phí buổi). Lý do chặn riêng của phí lưu trú, phí buổi (thiếu dịch vụ của chính nó) không áp cho dòng này:
     * caller truyền lý do chặn áp chung ({@code code}, {@code reason}).
     */
    public static CostSourceCandidate derive(
            CostSourceCandidate host,
            String baseUnit,
            ServiceView service,
            Long existingItemId,
            String code,
            String reason) {
        var facts = new LinkedHashMap<>(host.facts());
        facts.put("billingPeriod", service.billingPeriod().name());
        facts.put("contractService", service.id());
        return new CostSourceCandidate(
                host.residentId(),
                host.sourceType(),
                host.sourceId(),
                unit(baseUnit, service.id()),
                host.date(),
                host.occurredAt(),
                service.id(),
                CostType.SERVICE,
                host.unit(),
                (service.type() == ServiceType.CARE ? "Phí chăm sóc: " : "Phụ phí chăm sóc: ") + service.name(),
                host.quantity(),
                host.factor(),
                host.flags(),
                existingItemId,
                code,
                reason,
                facts);
    }
}
