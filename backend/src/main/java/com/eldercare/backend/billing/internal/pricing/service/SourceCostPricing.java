package com.eldercare.backend.billing.internal.pricing.service;

import com.eldercare.backend.billing.internal.pricing.domain.*;
import com.eldercare.backend.billing.internal.source.domain.ContractServiceFees;
import com.eldercare.backend.billing.internal.source.domain.CostSourceCandidate;
import com.eldercare.backend.billing.internal.source.domain.ResidencyMonthFee;
import com.eldercare.backend.billing.internal.source.domain.ResidencyPackageFee;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

/** FR-008/009/012: dùng chung bộ chọn giá, riêng công thức phân bổ phí theo ngày. */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class SourceCostPricing {
    private final CostPricingService pricing;

    public SourceCostPricing(CostPricingService pricing) {
        this.pricing = pricing;
    }

    public CalculatedCost calculate(CostSourceCandidate source) {
        if (source.serviceId() == null) {
            // FR-012, Q3: chưa xác định được dịch vụ thì khoản thiếu đơn giá, không có số tiền.
            var flags = new LinkedHashSet<>(source.flags());
            flags.add("MISSING_UNIT_PRICE");
            return new CalculatedCost(source.quantity(), null, source.factor(), null, null, source.facts(), flags);
        }
        boolean adHoc = Boolean.TRUE.equals(source.facts().get("adHocSession"));
        var quote = adHoc
                ? pricing.catalog(source.serviceId(), source.date(), source.quantity())
                : pricing.event(source.residentId(), source.serviceId(), source.date(), source.quantity());
        // Q-464: phí lưu trú, phí chăm sóc theo mức, phụ phí chăm sóc là phí cố định của hợp đồng, luôn thu; dấu "thuộc
        // gói"
        // của các dòng này (dòng chăm sóc gói tự gắn, dữ liệu cũ) không làm khoản bằng 0
        boolean fixedContractFee =
                source.sourceType().equals("RESIDENCY_DAY") || ContractServiceFees.isServiceUnit(source.billingUnit());
        if (fixedContractFee && quote.inPackage())
            quote = new CostPricingService.PriceQuote(
                    quote.unitPrice(),
                    quote.unitPrice() == null
                            ? null
                            : DongRounding.round(quote.unitPrice().multiply(source.quantity())),
                    false,
                    quote.basis());
        var flags = new LinkedHashSet<>(source.flags());
        if (quote.missingUnitPrice()) flags.add("MISSING_UNIT_PRICE");
        if (quote.inPackage()) flags.add("INCLUDED_IN_PACKAGE");
        var amount = quote.amount();
        if (amount != null && !quote.inPackage() && source.sourceType().equals("RESIDENCY_DAY")) {
            String period = (String) source.facts().get("billingPeriod");
            if (!"MONTH".equals(period) && !"DAY".equals(period))
                throw new IllegalStateException("Chưa có kỳ tính phí lưu trú hợp lệ từ hợp đồng");
            // Q-459: khoản cả tháng (đơn vị MONTH) thu đúng giá tháng; khoản ngày của giá tháng chia theo số ngày
            // Q-472: khoản gói ngắn ngày (PACKAGE) thu đủ giá tháng; khoản tháng chứa mốc dừng, gói có ngày qua đời
            // mang
            // số ngày tính tiền trên số ngày của tháng hoặc của gói
            String base = ContractServiceFees.baseUnit(source.billingUnit());
            amount = period.equals("MONTH")
                            && !ResidencyMonthFee.UNIT.equals(base)
                            && !ResidencyPackageFee.UNIT.equals(base)
                    ? ResidencyDayFee.monthly(quote.unitPrice(), source.date())
                    : source.facts().get("chargedDays") instanceof Number days
                            ? ResidencyDayFee.prorated(
                                    quote.unitPrice(),
                                    days.intValue(),
                                    ((Number) source.facts()
                                                    .getOrDefault(
                                                            "daysInMonth",
                                                            source.facts().get("packageDays")))
                                            .intValue())
                            : ResidencyDayFee.direct(quote.unitPrice());
        }
        if (amount != null && !quote.inPackage() && source.sourceType().equals("DAY_CARE_SESSION")) {
            Object period = source.facts().get("billingPeriod");
            if ("MONTH".equals(period) && !adHoc) {
                amount = DayCareSessionFee.monthly(
                        quote.unitPrice(),
                        ((Number) source.facts().get("scheduledSessionCount")).intValue(),
                        Boolean.TRUE.equals(source.facts().get("lastScheduledSession")),
                        source.factor());
            } else if ("SESSION".equals(period) || adHoc) {
                amount = DayCareSessionFee.direct(quote.unitPrice(), source.factor());
            } else throw new IllegalStateException("Chưa có kỳ tính phí bán trú hợp lệ từ hợp đồng");
        }
        return new CalculatedCost(
                source.quantity(), quote.unitPrice(), source.factor(), amount, quote.basis(), source.facts(), flags);
    }
}
