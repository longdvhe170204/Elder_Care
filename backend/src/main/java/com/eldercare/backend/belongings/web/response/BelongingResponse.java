package com.eldercare.backend.belongings.web.response;

import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.belongings.api.dto.BelongingStatus;
import com.eldercare.backend.belongings.api.dto.BelongingView;
import com.eldercare.backend.belongings.internal.belonging.domain.BelongingDetail;
import com.eldercare.backend.belongings.internal.belonging.domain.HandoverView;
import com.eldercare.backend.belongings.internal.belonging.service.BelongingPeople;
import com.eldercare.backend.belongings.internal.consent.domain.SelfCustodyConsent;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Schema {@code Belonging} của api-013; {@code holder} là loại người giữ ({@code STAFF}, {@code RESIDENT}).
 * {@code residentName}, {@code unit}, {@code holderName}, {@code conditionLevelId} bổ sung 2026-12-04 (FR-033 (c), Q-503);
 * tên chỉ có khi đọc kèm {@link BelongingPeople.Names}.
 */
public record BelongingResponse(
        long id,
        long residentId,
        String residentName,
        long typeId,
        String description,
        BigDecimal quantity,

        @Schema(
                types = {"integer"},
                format = "int64")
        BigDecimal cashAmount,

        String unit,
        BelongingStatus status,
        String holder,
        String holderName,
        Long storageLocationId,
        Long conditionLevelId,
        Long originalBelongingId,
        Instant lastHandoverAt,
        int version) {

    public static BelongingResponse of(BelongingView b) {
        return of(b, null);
    }

    public static BelongingResponse of(BelongingView b, BelongingPeople.Names names) {
        return new BelongingResponse(
                b.belongingId(),
                b.residentId(),
                names == null ? null : names.resident(b.residentId()),
                b.typeId(),
                b.description(),
                b.quantity(),
                b.cashAmount(),
                b.unit(),
                b.status(),
                b.holderType() == null ? null : b.holderType().name(),
                names == null ? null : names.holder(b),
                b.storageLocationId(),
                b.conditionLevelId(),
                b.originalBelongingId(),
                b.lastHandoverAt(),
                b.version());
    }

    /** Chi tiết đồ gửi và lịch sử bàn giao ({@code GET /belongings/{id}}; hợp đồng không khai schema). */
    public record Detail(
            BelongingResponse belonging, List<HandoverView> handovers, SelfCustodyConsentResponse selfCustodyConsent) {

        public static Detail of(
                BelongingDetail detail, SimpleRecord<SelfCustodyConsent> consent, BelongingPeople.Names names) {
            return new Detail(
                    BelongingResponse.of(detail.belonging(), names),
                    detail.handovers(),
                    SelfCustodyConsentResponse.of(consent));
        }
    }
}
