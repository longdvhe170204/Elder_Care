package com.eldercare.backend.billing.api.dto;

/** Tiến độ xử lý bảng chi phí (số khoản theo trạng thái và việc xuất kế toán). */
public record CostStatementProgress(
        int draftItems,
        int checkedItems,
        int checkedItemsNeedingOwnApproval,
        int approvedItems,
        int unpricedItems,
        boolean exported) {}
