package com.eldercare.backend.administration.account.internal.scope.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.spi.*;
import com.eldercare.backend.administration.parameter.api.*;
import com.eldercare.backend.administration.parameter.api.dto.*;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.databind.json.JsonMapper;

/**
 * FR-033: phạm vi theo phân công áp từ thao tác kế tiếp; trong cùng một yêu cầu đọc (GET) chỉ đọc phân công của người
 * xem một lần, vì danh sách kiểm phạm vi cho từng dòng (đo 2026-12-02: Trưởng tầng {@code GET /shift-schedules} 243 lần
 * đọc, 2.236 câu SQL).
 */
class AssignmentsPerRequestTest {
    private static final Instant AT = Instant.parse("2026-11-01T08:00:00Z");

    private final AssignmentApi api = mock(AssignmentApi.class);
    private final ActiveAssignments active;

    @SuppressWarnings("unchecked")
    AssignmentsPerRequestTest() {
        ObjectProvider<AssignmentApi> source = mock(ObjectProvider.class);
        when(source.getIfAvailable()).thenReturn(api);
        var parameters = mock(ParameterApi.class);
        when(parameters.read(ParameterCode.CFG_M15_07))
                .thenReturn(new ParameterValue(
                        ParameterCode.CFG_M15_07,
                        ParameterKind.DURATION,
                        JsonMapper.builder().build().readTree("{\"value\":2,\"unit\":\"HOURS\"}")));
        active = new ActiveAssignments(source, mock(ObjectProvider.class), parameters);
        // Phân công Trưởng tầng (không gắn ca) hết hiệu lực 1 ms sau AT
        when(api.history(anyLong(), any(), any()))
                .thenReturn(List.of(new AssignmentView(
                        AssignmentKind.FLOOR_MANAGER, 10L, null, null, null, AT.minusSeconds(3600), AT.plusMillis(1))));
    }

    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    private static void inRequest(String method) {
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(new MockHttpServletRequest(method, "/api/v1/residents")));
    }

    @Test
    void FR_033_oneAssignmentReadPerReadRequest_stillFilteredAtEachInstant() {
        inRequest("GET");
        assertThat(active.at(1, AT)).hasSize(1);
        assertThat(active.at(1, AT.plusMillis(5))).isEmpty();
        verify(api, times(1)).history(eq(1L), any(), any());

        // Yêu cầu kế tiếp đọc lại
        inRequest("GET");
        active.at(1, AT);
        verify(api, times(2)).history(eq(1L), any(), any());
    }

    @Test
    void FR_033_commandRequestAndJobsStillReadEveryTime() {
        inRequest("POST");
        active.at(1, AT);
        active.at(1, AT);
        verify(api, times(2)).history(eq(1L), any(), any());

        RequestContextHolder.resetRequestAttributes();
        active.at(1, AT);
        verify(api, times(3)).history(eq(1L), any(), any());
    }
}
