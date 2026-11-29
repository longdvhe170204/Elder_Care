package com.eldercare.backend.billing.web.request;

import com.eldercare.backend.common.Reason;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Schema(name = "ManualCostItem")
public record ManualCostItemRequest(
        @NotNull @Positive Long residentId,
        @NotBlank String description,
        @NotNull LocalDate incurredOn,
        @NotNull @Positive BigDecimal quantity,
        @NotBlank String unit,

        @Schema(description = "Bắt buộc khi không có depositPercent") @PositiveOrZero
        Long unitPrice,

        @Schema(
                description = "Q-472, FR-021b: phạt theo % tiền cọc đang giữ, chỉ khi có hồ sơ kết thúc lưu trú"
                        + " hoặc danh sách việc sau qua đời; không gửi cùng unitPrice")
        BigDecimal depositPercent,

        @NotNull @Valid Reason reason,
        List<@NotNull @Positive Long> fileIds) {}
