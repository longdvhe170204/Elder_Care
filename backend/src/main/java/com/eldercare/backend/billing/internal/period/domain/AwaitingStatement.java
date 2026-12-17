package com.eldercare.backend.billing.internal.period.domain;

import java.time.Instant;
import java.time.YearMonth;

/** Bảng chi phí Chờ chốt, cho "Việc của tôi" của Quản lý viện (000 FR-075b, Q-542). */
public record AwaitingStatement(
        long id,
        long periodId,
        long residentId,
        YearMonth month,
        String statementType,
        boolean finalPeriod,
        Instant submittedAt) {}
