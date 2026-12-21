package com.eldercare.backend.admission.internal.change.domain;

import com.eldercare.backend.admission.api.dto.BillingPeriod;
import java.math.BigDecimal;

/** Một loại phòng chọn được khi đề nghị đổi loại phòng (Q-548); {@code unitPrice} rỗng khi chưa có đơn giá. */
public record RoomTypeOption(
        long roomTypeId,
        String name,
        boolean current,
        BigDecimal unitPrice,
        BillingPeriod billingPeriod,
        boolean hasFreeBed,
        boolean transferPending) {}
