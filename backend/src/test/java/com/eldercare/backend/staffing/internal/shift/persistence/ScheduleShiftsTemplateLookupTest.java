package com.eldercare.backend.staffing.internal.shift.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.shared.api.RecordEventApi;
import com.eldercare.backend.staffing.internal.persistence.StaffingCatalogStore;
import com.eldercare.backend.staffing.internal.persistence.StaffingHistoryStore;
import java.sql.ResultSet;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

/**
 * Lịch tháng có hàng trăm ca nhưng vài mẫu ca: đổi id mẫu ca sang id logic một lần cho mỗi mẫu trong một lần đọc, không
 * mỗi dòng (đo 2026-12-02: 620 câu đọc danh mục cho 310 ca ở {@code GET /shift-schedules}).
 */
class ScheduleShiftsTemplateLookupTest {

    @Test
    @SuppressWarnings("unchecked")
    void scheduleShifts_looksUpEachTemplateOnce() throws Exception {
        var jdbc = mock(JdbcTemplate.class);
        var catalogs = mock(StaffingCatalogStore.class);
        when(catalogs.templateLogicalId(5)).thenReturn(105L);
        var row = mock(ResultSet.class);
        when(row.getLong("template_id")).thenReturn(5L);
        when(jdbc.query(anyString(), any(RowMapper.class), any(Object[].class))).thenAnswer(call -> {
            RowMapper<Object> mapper = call.getArgument(1);
            var rows = new ArrayList<>();
            for (int i = 0; i < 3; i++) rows.add(mapper.mapRow(row, i));
            return rows;
        });
        var store = new ShiftStore(jdbc, catalogs, mock(StaffingHistoryStore.class), mock(RecordEventApi.class));

        var shifts = store.scheduleShifts(1);

        assertThat(shifts)
                .hasSize(3)
                .allSatisfy(s -> assertThat(s.shiftTemplateId()).isEqualTo(105L));
        verify(catalogs, times(1)).templateLogicalId(5);
    }

    /** Ca của một nhân viên trong khoảng ({@code GET /me/shifts}, lịch sử phân công): cũng tra mỗi mẫu một lần. */
    @Test
    @SuppressWarnings("unchecked")
    void staffRange_looksUpEachTemplateOnce() throws Exception {
        var jdbc = mock(JdbcTemplate.class);
        var catalogs = mock(StaffingCatalogStore.class);
        when(catalogs.templateLogicalId(5)).thenReturn(105L);
        var row = mock(ResultSet.class);
        when(row.getLong("template_id")).thenReturn(5L);
        when(jdbc.query(anyString(), any(RowMapper.class), any(Object[].class))).thenAnswer(call -> {
            RowMapper<Object> mapper = call.getArgument(1);
            var rows = new ArrayList<>();
            for (int i = 0; i < 3; i++) rows.add(mapper.mapRow(row, i));
            return rows;
        });
        var store = new ShiftStore(jdbc, catalogs, mock(StaffingHistoryStore.class), mock(RecordEventApi.class));

        var shifts = store.staffRange(1, java.time.Instant.EPOCH, java.time.Instant.EPOCH.plusSeconds(60), false);

        assertThat(shifts).hasSize(3);
        verify(catalogs, times(1)).templateLogicalId(5);
    }
}
