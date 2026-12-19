package com.eldercare.backend.billing.internal.period.service;

import com.eldercare.backend.billing.internal.item.service.CostQueries;
import com.eldercare.backend.billing.internal.period.domain.StatementBatchResult;
import com.eldercare.backend.common.error.BusinessException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * BF-09 (Q-486): gửi chốt, chốt nhiều bảng chi phí một lệnh. Không là một giao dịch chung: mỗi bảng đi qua đúng lệnh của
 * {@link CostStatementService} (quyền, điều kiện, khóa, nhật ký như lệnh từng bảng), bảng không đủ điều kiện được bỏ qua kèm
 * lý do, không chặn các bảng khác (cùng cách duyệt hàng loạt khoản, BR-M11-06). Hệ thống không chọn bảng thay người dùng
 * (Q-306, Q-307).
 */
@Service
public class CostStatementBatch {
    private final CostStatementService statements;
    private final CostQueries queries;

    public CostStatementBatch(CostStatementService statements, CostQueries queries) {
        this.statements = statements;
        this.queries = queries;
    }

    public StatementBatchResult submit(List<Long> statementIds) {
        var succeeded = new ArrayList<Long>();
        var skipped = new ArrayList<StatementBatchResult.Skipped>();
        for (long id : statementIds.stream().distinct().toList()) {
            try {
                statements.submit(id);
                succeeded.add(id);
            } catch (BusinessException e) {
                skipped.add(new StatementBatchResult.Skipped(id, e.errorCode(), e.getMessage()));
            }
        }
        return new StatementBatchResult(succeeded, skipped);
    }

    /**
     * Chốt các bảng kèm tổng người dùng đã thấy; tổng hiện tại khác thì bỏ qua (STATEMENT_CHANGED) như lệnh chốt từng bảng
     * kiểm phiên bản bằng If-Match. {@code excessReason}: lý do chấp nhận phần vượt, dùng cho mọi bảng có khoản mua hộ vượt
     * số đã đồng ý (Q-555); không có thì các bảng đó bị bỏ qua.
     */
    public StatementBatchResult finalizeAll(Map<Long, Long> expectedTotals, String excessReason) {
        var succeeded = new ArrayList<Long>();
        var skipped = new ArrayList<StatementBatchResult.Skipped>();
        for (var entry : new LinkedHashMap<>(expectedTotals).entrySet()) {
            long id = entry.getKey();
            try {
                var current = queries.statement(id);
                if (!entry.getValue().equals(current.value().total())) {
                    skipped.add(new StatementBatchResult.Skipped(
                            id, "STATEMENT_CHANGED", "Tổng bảng đã đổi so với lúc bạn xem, tải lại trước khi chốt"));
                    continue;
                }
                statements.finalizeStatement(id, "\"" + current.version() + "\"", excessReason);
                succeeded.add(id);
            } catch (BusinessException e) {
                skipped.add(new StatementBatchResult.Skipped(id, e.errorCode(), e.getMessage()));
            }
        }
        return new StatementBatchResult(succeeded, skipped);
    }
}
