package com.eldercare.backend.staffing.internal.swap.domain;

/** FR-019: chỉ hiển thị thông tin cần để chọn đồng nghiệp khác ca. */
public record SwapRecipient(long id, String fullName, String position) {}
