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
                description = "record-advance; confirm-settlement")
        String method,

        @Schema(
                description =
                        "confirm-settlement: ngày Kế toán trả người mua phần chênh hoặc bộ phận nộp lại phần tạm ứng"
                                + " thừa (Q-543)")
        LocalDate settledOn) {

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
                settledOn);
    }
}
