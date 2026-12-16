package com.eldercare.backend.billing.web.request;

import com.eldercare.backend.billing.internal.procurement.domain.ProcurementCommandInput;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/** 019 T008: thân {@code ProcurementRequestCommand} của api-019 (glossary 25.3); trường dùng theo từng lệnh. */
public record ProcurementRequestCommandWrite(
        String reason,
        Long approvedAmount,
        Long actualAmount,
        LocalDate purchasedOn,
        String supplier,
        List<Long> receiptFileIds,
        Long advanceAmount,
        LocalDate advancedOn,

        @Schema(
                allowableValues = {"CASH", "BANK_TRANSFER"},
                description = "record-advance; confirm-match khi có phần chênh")
        String method,

        @Schema(description = "confirm-match: ngày trả thêm cho người mua hoặc bộ phận hoàn lại (Q-543)")
        LocalDate settledOn,

        @Schema(
                description =
                        "confirm-match: viện đã trả thẳng nhà cung cấp; chỉ khi không tạm ứng, không mua gấp (Q-543)")
        Boolean supplierPaidDirectly) {

    public ProcurementCommandInput input() {
        return new ProcurementCommandInput(
                reason,
                approvedAmount,
                actualAmount,
                purchasedOn,
                supplier,
                receiptFileIds,
                advanceAmount,
                advancedOn,
                method,
                settledOn,
                supplierPaidDirectly);
    }
}
