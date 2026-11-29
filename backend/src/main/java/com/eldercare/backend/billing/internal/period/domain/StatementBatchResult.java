package com.eldercare.backend.billing.internal.period.domain;

import java.util.List;

/** Kết quả gửi chốt, chốt nhiều bảng chi phí một lệnh: bảng nào đủ điều kiện thì làm, bảng không đủ thì bỏ qua kèm lý do. */
public record StatementBatchResult(List<Long> succeededIds, List<Skipped> skipped) {
    public StatementBatchResult {
        succeededIds = List.copyOf(succeededIds);
        skipped = List.copyOf(skipped);
    }

    public record Skipped(long statementId, String errorCode, String reason) {}
}
