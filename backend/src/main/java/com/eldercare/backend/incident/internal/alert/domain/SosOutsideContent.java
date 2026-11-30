package com.eldercare.backend.incident.internal.alert.domain;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Một lần cụ bấm SOS khi không ở viện (kind {@code M05.SOS_OUTSIDE}): để người liên hệ chính mở thông báo xem vị trí.
 * {@code latitude}, {@code longitude}, {@code accuracyMeters}, {@code measuredAt} là null khi máy không gửi được vị trí.
 */
public record SosOutsideContent(
        long residentId,
        String residentStatus,
        BigDecimal latitude,
        BigDecimal longitude,
        BigDecimal accuracyMeters,
        Instant measuredAt) {}
