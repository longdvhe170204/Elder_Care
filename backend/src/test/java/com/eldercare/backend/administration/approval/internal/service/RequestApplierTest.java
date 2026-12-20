package com.eldercare.backend.administration.approval.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.administration.approval.api.events.RequestApplyErrorReported;
import com.eldercare.backend.administration.approval.internal.persistence.ApprovalRequestStore;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.PlatformTransactionManager;

/** Q-569 (D chốt 2026-12-20): lỗi kỹ thuật khi áp dụng liên tiếp 3 lần thì báo Hành chính một lần, yêu cầu vẫn thử lại. */
class RequestApplierTest {

    private final ApplyTransaction transaction = mock(ApplyTransaction.class);
    private final ApprovalRequestStore store = mock(ApprovalRequestStore.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final BusinessTime time = mock(BusinessTime.class);
    private RequestApplier applier;

    @BeforeEach
    void setUp() {
        when(time.now()).thenReturn(Instant.parse("2026-12-20T09:00:00Z"));
        when(store.find(anyLong())).thenReturn(Optional.of(mock(ApprovalRequestView.class)));
        applier = new RequestApplier(
                transaction, mock(AuditLogApi.class), store, events, time, mock(PlatformTransactionManager.class));
    }

    @Test
    void repeatedTechnicalErrors_reportOnceOnTheThirdFailure() {
        when(transaction.apply(anyLong(), anyString())).thenThrow(new IllegalStateException("boom"));

        for (int i = 0; i < 5; i++) {
            assertThat(applier.applySafely(83L, "run")).isFalse();
        }

        ArgumentCaptor<Object> published = ArgumentCaptor.forClass(Object.class);
        verify(events, times(1)).publishEvent(published.capture());
        assertThat(published.getValue()).isInstanceOf(RequestApplyErrorReported.class);
        assertThat(((RequestApplyErrorReported) published.getValue()).attempts())
                .isEqualTo(3);
    }

    @Test
    void aSuccessfulApplyResetsTheCount() {
        when(transaction.apply(anyLong(), anyString()))
                .thenThrow(new IllegalStateException("boom"))
                .thenThrow(new IllegalStateException("boom"))
                .thenReturn(ApplyTransaction.Outcome.APPLIED)
                .thenThrow(new IllegalStateException("boom"))
                .thenThrow(new IllegalStateException("boom"));

        for (int i = 0; i < 5; i++) {
            applier.applySafely(83L, "run");
        }

        verify(events, never()).publishEvent(any(Object.class));
    }
}
