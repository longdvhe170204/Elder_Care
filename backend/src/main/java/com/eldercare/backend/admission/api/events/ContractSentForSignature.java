package com.eldercare.backend.admission.api.events;

/** Hợp đồng chuyển Chờ ký (004 FR-025); {@code depositRequired} khi hợp đồng có yêu cầu đặt cọc (Q-466 bước 2). */
public record ContractSentForSignature(long contractId, long residentId, boolean depositRequired) {}
