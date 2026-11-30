package com.eldercare.backend.admission.api.dto;

/** Trạng thái hợp đồng (FR-019 → FR-029); không còn Chờ ký (Q-482). */
public enum ContractStatus {
    DRAFT,
    ACTIVE,
    ENDED,
    TERMINATED,
    CANCELLED;
}
