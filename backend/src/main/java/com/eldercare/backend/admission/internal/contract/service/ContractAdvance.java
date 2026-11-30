package com.eldercare.backend.admission.internal.contract.service;

import com.eldercare.backend.admission.api.UnitPriceApi;
import com.eldercare.backend.admission.api.dto.UnitPriceView;
import com.eldercare.backend.admission.internal.contract.domain.Contract;
import com.eldercare.backend.admission.internal.contract.persistence.ContractStore;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Ứng trước tháng đầu của hợp đồng (Q-484, 004 FR-004 (c)): một tháng phí cố định không gồm phụ phí chăm sóc, đơn giá riêng
 * của dòng hoặc đơn giá chuẩn tại ngày bắt đầu ({@link DepositAmount#advance}). Rỗng khi không có hợp đồng hoặc thiếu đơn giá.
 */
@Component
public class ContractAdvance {

    private final ContractStore store;
    private final UnitPriceApi prices;

    ContractAdvance(ContractStore store, UnitPriceApi prices) {
        this.store = store;
        this.prices = prices;
    }

    public Optional<BigDecimal> of(long contractId) {
        return store.find(contractId).map(this::of);
    }

    private BigDecimal of(Contract contract) {
        var content = contract.content();
        return DepositAmount.advance(
                content,
                id -> store.serviceKind(id).orElseThrow(),
                id -> prices.unitPriceAt(id, content.startDate(), false).map(UnitPriceView::unitPrice));
    }
}
