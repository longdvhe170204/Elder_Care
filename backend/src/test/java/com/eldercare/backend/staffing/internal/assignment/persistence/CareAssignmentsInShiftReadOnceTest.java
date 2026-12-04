package com.eldercare.backend.staffing.internal.assignment.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.common.data.TechnicalLocks;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Phân công chăm sóc của một ca chỉ đọc một lần trong một yêu cầu đọc (GET) (đo 2026-12-02:
 * {@code GET /shifts/{id}/source-data} đọc lại 22 lần, mỗi người cao tuổi một lần); đọc có khóa thì đọc mỗi lần.
 */
class CareAssignmentsInShiftReadOnceTest {

    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    @SuppressWarnings("unchecked")
    void readRequest_inShiftReadOnce_lockReadsEveryTime() {
        var jdbc = mock(JdbcTemplate.class);
        when(jdbc.query(anyString(), any(RowMapper.class), any(Object[].class))).thenReturn(List.of());
        var store = new AssignmentStore(jdbc, mock(TechnicalLocks.class));
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(new MockHttpServletRequest("GET", "/api/v1/shifts/17/source-data")));

        assertThat(store.inShift(17, false)).isEmpty();
        store.inShift(17, false);
        store.inShift(18, false);
        verify(jdbc, times(2)).query(anyString(), any(RowMapper.class), any(Object[].class));

        store.inShift(17, true);
        verify(jdbc, times(3)).query(anyString(), any(RowMapper.class), any(Object[].class));
    }
}
