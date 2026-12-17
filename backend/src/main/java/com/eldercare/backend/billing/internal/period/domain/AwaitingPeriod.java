package com.eldercare.backend.billing.internal.period.domain;

import java.time.Instant;
import java.time.YearMonth;

/** Một kỳ còn bảng Chờ chốt: số bảng và lần gửi chốt sớm nhất. */
public record AwaitingPeriod(long periodId, YearMonth month, int statements, Instant submittedAt) {}
