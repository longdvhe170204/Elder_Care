package com.eldercare.backend.billing.internal.item.persistence;

import com.eldercare.backend.billing.api.dto.CostType;
import com.eldercare.backend.billing.internal.item.domain.*;
import com.eldercare.backend.common.error.NotFoundException;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CostItemStore {
    private final JdbcTemplate jdbc;

    public CostItemStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public CostItemRecord item(long id) {
        return jdbc.query("SELECT * FROM cost_item WHERE id=?", this::map, id).stream()
                .findFirst()
                .orElseThrow(NotFoundException::new);
    }

    public CostItemRecord lockedItem(long id) {
        return jdbc.query("SELECT * FROM cost_item WHERE id=? FOR UPDATE", this::map, id).stream()
                .findFirst()
                .orElseThrow(NotFoundException::new);
    }

    public Long purchaseAllowedAmount(long id) {
        return jdbc.queryForObject(
                "SELECT CAST(JSON_UNQUOTE(JSON_EXTRACT(source_values,'$.allowedAmount')) AS SIGNED) FROM cost_item WHERE id=?",
                Long.class,
                id);
    }

    public List<CostItemRecord> lockItems(long statement) {
        return jdbc.query("SELECT * FROM cost_item WHERE statement_id=? ORDER BY id FOR UPDATE", this::map, statement);
    }

    /**
     * Khoản Đã kiểm tra phải được Quản lý viện duyệt riêng (BR-M11-04): mọi khoản trừ khoản theo sự kiện và khoản bổ sung
     * muộn do gom từ nguồn (có nguồn, không trỏ về khoản gốc). Khoản còn lại của bảng kỳ cuối được duyệt cùng lệnh chốt.
     */
    public List<Long> checkedItemsNeedingOwnApproval(long statement) {
        return jdbc.queryForList("""
                SELECT id FROM cost_item WHERE statement_id=? AND status='CHECKED'
                  AND NOT (origin='EVENT_BASED'
                    OR (adjustment_type='LATE_ADDITION' AND source_id IS NOT NULL AND original_item_id IS NULL))
                """, Long.class, statement);
    }

    public List<CostItemRecord> ofStatement(long id) {
        return jdbc.query("SELECT * FROM cost_item WHERE statement_id=? ORDER BY id", this::map, id);
    }

    public List<CostItemRecord> selected(CostItemSelection selection) {
        if (selection.filter() == null) {
            return selection.itemIds().stream().map(this::item).toList();
        }
        var filter = selection.filter();
        return ofStatement(filter.statementId()).stream()
                .filter(i -> filter.costType() == null || filter.costType() == i.costType())
                .filter(i -> filter.origin() == null || filter.origin().equals(i.origin()))
                .filter(i -> filter.flags() == null
                        || filter.flags().isBlank()
                        || i.flags().contains(filter.flags()))
                .toList();
    }

    public List<CostItemRecord> selectedUnderLock(CostItemSelection selection) {
        if (selection.filter() == null)
            return selection.itemIds().stream().map(this::lockedItem).toList();
        var filter = selection.filter();
        return lockItems(filter.statementId()).stream()
                .filter(i -> filter.costType() == null || filter.costType() == i.costType())
                .filter(i -> filter.origin() == null || filter.origin().equals(i.origin()))
                .filter(i -> filter.flags() == null
                        || filter.flags().isBlank()
                        || i.flags().contains(filter.flags()))
                .toList();
    }

    /** Q-570: khoản theo sự kiện (không phải phí lưu trú, dòng phí theo hợp đồng). */
    public boolean fromEventSource(long id) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT origin='EVENT_BASED' AND source_type<>'RESIDENCY_DAY' FROM cost_item WHERE id=?",
                Boolean.class,
                id));
    }

    public void transition(CostItemRecord item, String status, long actor, Instant at, String reason) {
        jdbc.update(
                """
                UPDATE cost_item SET status=?,version=version+1,
                  checked_by=CASE WHEN ?='CHECKED' THEN ? ELSE checked_by END,
                  checked_at=CASE WHEN ?='CHECKED' THEN ? ELSE checked_at END,
                  approved_by=CASE WHEN ?='APPROVED' THEN ? ELSE approved_by END,
                  approved_at=CASE WHEN ?='APPROVED' THEN ? ELSE approved_at END,
                  excess_approval_reason=CASE WHEN ?='APPROVED' THEN ? ELSE excess_approval_reason END,
                  cancellation_reason=CASE WHEN ?='CANCELLED' THEN ? ELSE cancellation_reason END,
                  cancelled_by=CASE WHEN ?='CANCELLED' THEN ? ELSE cancelled_by END,
                  unique_key=CASE WHEN ?='CANCELLED' THEN NULL ELSE unique_key END,
                  locked_at=CASE WHEN ? IN ('CANCELLED','FINALIZED') THEN ? ELSE NULL END
                WHERE id=?
                """,
                status,
                status,
                actor,
                status,
                Timestamp.from(at),
                status,
                actor,
                status,
                Timestamp.from(at),
                status,
                reason,
                status,
                reason,
                status,
                actor,
                status,
                status,
                Timestamp.from(at),
                item.id());
    }

    private CostItemRecord map(ResultSet r, int row) throws SQLException {
        String flags = r.getString("flags");
        return new CostItemRecord(
                r.getLong("id"),
                r.getLong("statement_id"),
                r.getLong("resident_id"),
                r.getLong("period_id"),
                CostType.valueOf(r.getString("cost_type")),
                r.getString("origin"),
                r.getString("status"),
                r.getObject("amount", Long.class),
                flags.isBlank() ? Set.of() : Set.copyOf(Arrays.asList(flags.split(","))),
                r.getObject("checked_by", Long.class),
                r.getLong("created_by"),
                r.getObject("original_period_id", Long.class));
    }
}
