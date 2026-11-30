package com.eldercare.backend.admission.api.events;

/**
 * Hợp đồng được Ghi nhận đã ký, chuyển Hiệu lực (004 FR-021, Q-482); {@code depositRequired} khi hợp đồng có yêu cầu đặt
 * cọc (Q-466 bước 2: báo Kế toán thu cọc).
 */
public record ContractSigned(long contractId, long residentId, boolean depositRequired) {}
