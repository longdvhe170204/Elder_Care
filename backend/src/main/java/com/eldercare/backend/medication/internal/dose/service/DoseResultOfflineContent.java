package com.eldercare.backend.medication.internal.dose.service;

import com.eldercare.backend.medication.internal.dose.domain.DoseResultType;
import java.time.Instant;

/**
 * Payload content for offline dose result synchronization (M07.DOSE_RESULT; research D-11). {@code receivedAt}: lúc
 * Nhận thuốc trên thiết bị (Q-463), bắt buộc với Đã dùng, Từ chối.
 */
public record DoseResultOfflineContent(
        String doseKey,
        Long residentId,
        DoseResultType resultType,
        Instant administeredAt,
        String reason,
        String adverseReaction,
        String note,
        Long leaveHandoverId,
        java.util.List<com.eldercare.backend.medication.api.dto.DoseMeasurement> measurements,
        Instant receivedAt) {

    public DoseResultOfflineContent(
            String doseKey,
            Long residentId,
            DoseResultType resultType,
            Instant administeredAt,
            String reason,
            String adverseReaction,
            String note,
            Long leaveHandoverId) {
        this(
                doseKey,
                residentId,
                resultType,
                administeredAt,
                reason,
                adverseReaction,
                note,
                leaveHandoverId,
                null,
                null);
    }

    public DoseResultOfflineContent(
            String doseKey,
            Long residentId,
            DoseResultType resultType,
            Instant administeredAt,
            String reason,
            String adverseReaction,
            String note,
            Long leaveHandoverId,
            java.util.List<com.eldercare.backend.medication.api.dto.DoseMeasurement> measurements) {
        this(
                doseKey,
                residentId,
                resultType,
                administeredAt,
                reason,
                adverseReaction,
                note,
                leaveHandoverId,
                measurements,
                null);
    }
}
