package com.eldercare.backend.administration.approval.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.administration.approval.api.spi.RequestTypeHandler;
import com.eldercare.backend.administration.approval.internal.persistence.ApprovalRequestStore;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** 000 T119 (FR-075a): một yêu cầu có loại không đăng ký không được làm mất các việc duyệt còn lại. */
class ApprovalWorkItemsTest {

    @Test
    @SuppressWarnings("unchecked")
    void T119_requestOfUnregisteredType_isSkipped_othersRemain() {
        ApprovalRequestStore store = mock(ApprovalRequestStore.class);
        ApproverDirectory directory = mock(ApproverDirectory.class);
        ObjectProvider<CurrentUser> users = mock(ObjectProvider.class);
        CurrentUser user = mock(CurrentUser.class);
        when(user.type()).thenReturn(AccountType.STAFF);
        when(users.getObject()).thenReturn(user);
        ApprovalRequestView unknown = request(1, "M15.UNKNOWN");
        ApprovalRequestView known = request(2, "M15.KNOWN");
        when(store.query(anyString(), any(Object[].class))).thenReturn(List.of(unknown, known));
        RequestTypeHandler handler = mock(RequestTypeHandler.class);
        when(directory.findHandler("M15.UNKNOWN")).thenReturn(Optional.empty());
        when(directory.findHandler("M15.KNOWN")).thenReturn(Optional.of(handler));
        when(directory.canDecide(user, known, handler)).thenReturn(true);

        assertThat(new ApprovalWorkItems(store, directory, users).items())
                .extracting(item -> item.subject().id())
                .containsExactly(2L);
    }

    private static ApprovalRequestView request(long id, String type) {
        ApprovalRequestView request = mock(ApprovalRequestView.class);
        when(request.id()).thenReturn(id);
        when(request.type()).thenReturn(type);
        when(request.displayCode()).thenReturn("YC-" + id);
        when(request.submittedAt()).thenReturn(Instant.EPOCH);
        return request;
    }
}
