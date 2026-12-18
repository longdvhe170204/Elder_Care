package com.eldercare.backend.billing.web.request;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

/** api-010 RecordPurchased; {@code urgentPurchase} không bắt buộc, thiếu là mua thường. */
public record RecordPurchasedRequest(
        @NotNull @Min(0) @Max(999999999999999L) Long actualAmount,
        @NotNull LocalDate purchasedOn,
        @NotNull @Positive Long receiptFileId,
        Boolean urgentPurchase,
        @Positive Long urgentPurchaseRequesterId) {}
