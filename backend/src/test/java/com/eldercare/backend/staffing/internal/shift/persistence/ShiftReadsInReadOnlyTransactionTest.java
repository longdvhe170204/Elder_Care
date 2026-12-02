package com.eldercare.backend.staffing.internal.shift.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.shared.api.RecordEventApi;
import com.eldercare.backend.staffing.internal.persistence.StaffingCatalogStore;
import com.eldercare.backend.staffing.internal.persistence.StaffingHistoryStore;
import com.eldercare.backend.staffing.internal.shift.domain.WorkShift;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Trong một transaction chỉ đọc (MySQL REPEATABLE READ: đọc lại trả cùng kết quả), ca và nhân viên của ca chỉ đọc một
 * lần (đo 2026-12-02: {@code GET /me/shifts} đọc lại cùng ca, cùng danh sách nhân viên 2–4 lần mỗi ca).
 */
class ShiftReadsInReadOnlyTransactionTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final StaffingHistoryStore histories = mock(StaffingHistoryStore.class);
    private final ShiftStore store =
            new ShiftStore(jdbc, mock(StaffingCatalogStore.class), histories, mock(RecordEventApi.class));

    @SuppressWarnings("unchecked")
    ShiftReadsInReadOnlyTransactionTest() {
        when(jdbc.query(anyString(), any(RowMapper.class), any(Object[].class))).thenReturn(List.of());
    }

    @AfterEach
    void endTransaction() {
        RequestContextHolder.resetRequestAttributes();
        if (TransactionSynchronizationManager.isSynchronizationActive())
            TransactionSynchronizationManager.clearSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(false);
        TransactionSynchronizationManager.setCurrentTransactionReadOnly(false);
    }

    private static void begin(boolean readOnly) {
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        TransactionSynchronizationManager.setCurrentTransactionReadOnly(readOnly);
    }

    @SuppressWarnings("unchecked")
    private int reads(String sql) {
        return (int) mockingDetails(jdbc).getInvocations().stream()
                .filter(i -> i.getMethod().getName().equals("query")
                        && i.getArgument(0).toString().startsWith(sql))
                .count();
    }

    @Test
    void readOnlyTransaction_readsEachShiftAndMembersOnce() {
        begin(true);
        store.find(5);
        store.find(5);
        store.members(5);
        store.members(5);
        store.find(6);

        assertThat(reads("SELECT * FROM work_shift WHERE id=?")).isEqualTo(2);
        assertThat(reads("SELECT * FROM shift_staff WHERE shift_id=?")).isEqualTo(1);
    }

    @Test
    void writeTransactionLocksAndNoTransaction_readEveryTime() {
        store.members(5);
        store.members(5);
        begin(false);
        store.members(5);
        endTransaction();
        begin(true);
        store.members(5, true);

        assertThat(reads("SELECT * FROM shift_staff WHERE shift_id=?")).isEqualTo(4);
    }

    /**
     * Yêu cầu đọc (GET) gồm nhiều transaction chỉ đọc nhỏ và phần ghi JSON ngoài transaction (kiểm quyền xem trường):
     * ca, nhân viên ca, lịch sử người phụ trách ca cũng chỉ đọc một lần trong yêu cầu (đo 2026-12-02: Trưởng tầng
     * {@code GET /staff} 831 lần đọc lịch sử người phụ trách cho 35 nhân viên); transaction ghi trong yêu cầu đọc mỗi lần.
     */
    @Test
    void readRequest_readsEachShiftMembersAndLeadsOnce() {
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(new MockHttpServletRequest("GET", "/api/v1/staff")));
        store.members(5);
        begin(true);
        store.members(5);
        endTransaction();
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(new MockHttpServletRequest("GET", "/api/v1/staff")));
        store.members(5);
        assertThat(reads("SELECT * FROM shift_staff WHERE shift_id=?")).isEqualTo(2);

        begin(false);
        store.members(5);
        assertThat(reads("SELECT * FROM shift_staff WHERE shift_id=?")).isEqualTo(3);
    }

    /**
     * {@code GET /staff}: mỗi nhân viên đọc ca và người phụ trách của các ca mình làm; đọc gộp các ca chưa có trong bộ
     * nhớ của yêu cầu bằng một câu (đo 2026-12-02: 189 câu đọc ca theo id, 189 câu đọc người phụ trách cho 35 nhân viên).
     */
    @Test
    @SuppressWarnings("unchecked")
    void readRequest_prefetchReadsMissingShiftsAndLeadsInOneQuery() {
        Instant t0 = Instant.parse("2026-12-01T00:00:00Z");
        var floorShift =
                new WorkShift(5, 1, 1, t0, t0.plusSeconds(28800), "FLOOR", 10L, false, "PUBLISHED", null, false, 0);
        var otherShift =
                new WorkShift(6, 1, 1, t0, t0.plusSeconds(28800), "FLOOR", 11L, false, "PUBLISHED", null, false, 0);
        when(jdbc.query(startsWith("SELECT * FROM work_shift WHERE id IN"), any(RowMapper.class), any(Object[].class)))
                .thenReturn(List.of(floorShift, otherShift));
        when(histories.shiftLeads(anyCollection())).thenReturn(Map.of());
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(new MockHttpServletRequest("GET", "/api/v1/staff")));

        store.prefetch(List.of(5L, 6L, 7L));
        store.prefetch(List.of(5L, 6L, 7L));

        assertThat(store.find(5)).contains(floorShift);
        assertThat(store.find(7)).isEmpty();
        assertThat(store.leadStaffAt(6, t0.plusSeconds(60))).isEmpty();
        assertThat(reads("SELECT * FROM work_shift WHERE id IN")).isEqualTo(1);
        assertThat(reads("SELECT * FROM work_shift WHERE id=?")).isZero();
        verify(histories, times(1)).shiftLeads(anyCollection());
        verify(histories, never()).shiftLeads(anyLong());
    }
}
