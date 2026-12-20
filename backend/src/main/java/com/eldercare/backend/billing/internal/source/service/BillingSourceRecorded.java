package com.eldercare.backend.billing.internal.source.service;

import java.time.LocalDate;

/** Một nguồn tính phí theo sự kiện vừa vào chỉ mục (Q-570: lập khoản ngay). */
record BillingSourceRecorded(long residentId, String sourceType, LocalDate date) {}
