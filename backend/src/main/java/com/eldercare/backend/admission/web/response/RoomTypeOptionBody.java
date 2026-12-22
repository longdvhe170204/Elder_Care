package com.eldercare.backend.admission.web.response;

import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.internal.change.domain.RoomTypeOption;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

/**
 * Loại phòng chọn được khi người đại diện đề nghị đổi loại phòng (api-004 {@code RoomTypeOption}; Q-548). {@code
 * unitPrice} là phí lưu trú theo {@code billingPeriod} của hợp đồng, rỗng khi chưa có đơn giá; {@code current} là loại
 * phòng của hợp đồng hiện hành.
 */
@Schema(name = "RoomTypeOption")
public record RoomTypeOptionBody(
        long roomTypeId,
        String name,
        boolean current,
        BigDecimal unitPrice,
        BillingPeriod billingPeriod,
        boolean hasFreeBed,
        boolean transferPending) {

    public static RoomTypeOptionBody of(RoomTypeOption option) {
        return new RoomTypeOptionBody(
                option.roomTypeId(),
                option.name(),
                option.current(),
                option.unitPrice(),
                option.billingPeriod(),
                option.hasFreeBed(),
                option.transferPending());
    }
}
