package com.eldercare.backend.billing.internal.finalperiod.persistence;

import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class FinalPeriodStore {
    private final JdbcTemplate jdbc;

    public FinalPeriodStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void mark(long id, LocalDate through) {
        jdbc.update(
                "UPDATE cost_statement SET final_period=?,through_date=?,version=version+1 WHERE id=? AND status<>'FINALIZED'",
                through != null,
                through,
                id);
    }

    /**
     * Ngày đã có phí lưu trú trong bảng đã chốt; khoản cả tháng (Q-459) phủ mọi ngày của tháng, khoản gói (Q-472) phủ
     * mọi ngày của gói.
     */
    public Set<LocalDate> covered(long resident) {
        var days = new HashSet<LocalDate>();
        jdbc.query(
                """
                SELECT i.incurred_on, i.billing_unit, JSON_UNQUOTE(JSON_EXTRACT(i.source_values,'$.packageEnd')),
                  JSON_EXTRACT(i.source_values,'$.chargedDays')
                FROM cost_item i JOIN cost_statement s ON s.id=i.statement_id
                WHERE i.resident_id=? AND i.source_type='RESIDENCY_DAY' AND i.status='FINALIZED'
                  AND s.status='FINALIZED' AND (i.origin='EVENT_BASED' OR i.adjustment_type='LATE_ADDITION')
                """,
                row -> {
                    var date = row.getObject(1, LocalDate.class);
                    // Q-464: khoản cả tháng của dòng phí dịch vụ có đơn vị MONTH:<dịch vụ>. Q-472: tháng thu theo số
                    // ngày (chargedDays) chỉ phủ các ngày đã thu, tính từ ngày ghi khoản (demo BF-10 2026-12-06: đổi
                    // ngày
                    // kết thúc sau khi chốt kỳ cuối thì ngày mới phải có khoản)
                    if (row.getString(2).equals("MONTH") || row.getString(2).startsWith("MONTH:")) {
                        var charged = row.getObject(4) == null ? null : Integer.valueOf(row.getString(4));
                        date.withDayOfMonth(1)
                                .datesUntil(
                                        charged == null ? date.withDayOfMonth(1).plusMonths(1) : date.plusDays(charged))
                                .forEach(days::add);
                    } else if ("PACKAGE".equals(row.getString(2)) && row.getString(3) != null)
                        date.datesUntil(LocalDate.parse(row.getString(3)).plusDays(1))
                                .forEach(days::add);
                    else days.add(date);
                },
                resident);
        // Demo BF-10 (2026-12-06): khoản điều chỉnh đã chốt lập từ biến động của khoản cả tháng (đổi ngày kết thúc sau
        // khi chốt kỳ cuối) phủ tới số ngày sau biến động; không còn chargedDays là trọn tháng
        jdbc.query(
                """
                SELECT o.incurred_on, JSON_EXTRACT(a.source_values,'$.chargedDays')
                FROM cost_item a JOIN cost_statement s ON s.id=a.statement_id
                  JOIN cost_item o ON o.id=a.original_item_id
                WHERE a.resident_id=? AND a.origin='ADJUSTMENT' AND a.source_values IS NOT NULL
                  AND a.status='FINALIZED' AND s.status='FINALIZED' AND o.source_type='RESIDENCY_DAY'
                  AND (o.billing_unit='MONTH' OR o.billing_unit LIKE 'MONTH:%')
                """,
                row -> {
                    var date = row.getObject(1, LocalDate.class);
                    date.withDayOfMonth(1)
                            .datesUntil(
                                    row.getObject(2) == null
                                            ? date.withDayOfMonth(1).plusMonths(1)
                                            : date.plusDays(Integer.parseInt(row.getString(2))))
                            .forEach(days::add);
                },
                resident);
        return days;
    }

    /** Ngày có khoản phí buổi bán trú thuộc bảng đã chốt (chạy thử BF-10, 2026-12-01; mỗi ngày một buổi theo lịch). */
    public Set<LocalDate> coveredDayCareSessions(long resident) {
        return new HashSet<>(jdbc.query("""
                SELECT i.incurred_on
                FROM cost_item i JOIN cost_statement s ON s.id=i.statement_id
                WHERE i.resident_id=? AND i.source_type='DAY_CARE_SESSION' AND i.status='FINALIZED'
                  AND s.status='FINALIZED' AND (i.origin='EVENT_BASED' OR i.adjustment_type='LATE_ADDITION')
                """, (row, i) -> row.getObject(1, LocalDate.class), resident));
    }

    public boolean pendingAdjustment(long resident) {
        return jdbc.queryForObject("""
                SELECT COUNT(*) FROM cost_item WHERE resident_id=? AND status NOT IN ('FINALIZED','CANCELLED')
                  AND FIND_IN_SET('AFFECTS_TERMINATION',flags)>0
                """, Long.class, resident) > 0;
    }

    public List<Long> trackedResidents() {
        return jdbc.queryForList("""
                SELECT DISTINCT resident_id FROM cost_statement WHERE kind='STATEMENT'
                ORDER BY resident_id
                """, Long.class);
    }

    public Optional<Instant> lastSupplementReminder(long statement) {
        return jdbc.queryForList("""
                SELECT MAX(marked_at) FROM reminder_marker
                WHERE kind='M11.COST_REMINDER' AND entity_type='M11.COST_STATEMENT' AND entity_id=?
                  AND marker LIKE 'SUPPLEMENTARY:%'
                """, LocalDateTime.class, statement).stream()
                .filter(Objects::nonNull)
                .map(t -> t.toInstant(ZoneOffset.UTC))
                .findFirst();
    }
}
