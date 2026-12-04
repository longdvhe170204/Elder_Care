package com.eldercare.backend.administration.account.internal.permission.service;

import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.internal.permission.persistence.PermissionReads;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Clock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * FR-027: quyền hiện hành kiểm số phiên bản ở mỗi yêu cầu; trong cùng một yêu cầu đọc (GET) chỉ kiểm một lần, vì danh
 * sách gọi kiểm quyền cho từng dòng (đo 2026-12-02: 362 lần kiểm, 1.086 câu SQL cho 20 hồ sơ).
 */
class PermissionCheckPerRequestTest {

    private final PermissionReads reads = mock(PermissionReads.class);
    private final RolePermissionCalculator calculator =
            new RolePermissionCalculator(reads, mock(RoleCatalog.class), new BusinessTime(Clock.systemUTC()));

    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    private static void inRequest(String method) {
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(new MockHttpServletRequest(method, "/api/v1/residents")));
    }

    @Test
    void FR_027_oneVersionCheckPerReadRequest() {
        inRequest("GET");
        calculator.current(7);
        calculator.current(7);
        calculator.current(7);
        verify(reads, times(1)).accountPermissionVersion(7);

        // Yêu cầu kế tiếp kiểm lại
        inRequest("GET");
        calculator.current(7);
        verify(reads, times(2)).accountPermissionVersion(7);
    }

    @Test
    void FR_027_commandRequestAndJobsStillCheckEveryTime() {
        inRequest("POST");
        calculator.current(7);
        calculator.current(7);
        verify(reads, times(2)).accountPermissionVersion(7);

        RequestContextHolder.resetRequestAttributes();
        calculator.current(7);
        verify(reads, times(3)).accountPermissionVersion(7);
    }
}
