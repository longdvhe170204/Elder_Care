package com.eldercare.backend.staffing.internal.persistence;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.shared.api.CatalogApi;
import com.eldercare.backend.common.data.TechnicalLocks;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Danh mục bộ phận chỉ đọc một lần trong một yêu cầu đọc (GET) (đo 2026-12-02: Trưởng tầng {@code GET /assets} đọc cả
 * danh mục bộ phận 186 lần, mỗi tài sản một lần để tra Trưởng bộ phận); yêu cầu kế tiếp, transaction ghi thì đọc lại.
 */
class DepartmentsReadOncePerRequestTest {
    private final CatalogApi catalogs = mock(CatalogApi.class);
    private final StaffingCatalogStore store = new StaffingCatalogStore(catalogs, mock(TechnicalLocks.class));

    @AfterEach
    void clear() {
        RequestContextHolder.resetRequestAttributes();
        if (TransactionSynchronizationManager.isSynchronizationActive())
            TransactionSynchronizationManager.clearSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(false);
        TransactionSynchronizationManager.setCurrentTransactionReadOnly(false);
    }

    private static void request(String method) {
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(new MockHttpServletRequest(method, "/api/v1/assets")));
    }

    @Test
    void readRequest_readsDepartmentsOnce_writeTransactionReadsAgain() {
        when(catalogs.list(any(), any(), anyBoolean())).thenReturn(List.of());
        request("GET");
        store.department(1);
        store.department(2);
        store.departments();
        verify(catalogs, times(1)).list(any(), any(), anyBoolean());

        request("GET");
        store.department(1);
        verify(catalogs, times(2)).list(any(), any(), anyBoolean());

        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        store.department(1);
        store.department(1);
        verify(catalogs, times(4)).list(any(), any(), anyBoolean());
    }
}
