package com.eldercare.backend.family.internal.feedback.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.family.internal.feedback.domain.Feedback;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** 000 FR-075b (BF-12 bước 16): phản hồi người dùng nhận xử lý hoặc trả lời được; không xem được thì không có việc. */
class FeedbackWorkItemsTest {

    private static FeedbackService.FeedbackView view(long id, List<String> commands) {
        var f = mock(Feedback.class);
        when(f.id()).thenReturn(id);
        when(f.residentId()).thenReturn(9109L);
        when(f.submittedAt()).thenReturn(Instant.parse("2026-11-28T03:00:00Z"));
        var v = mock(FeedbackService.FeedbackView.class);
        when(v.feedback()).thenReturn(f);
        when(v.allowedCommands()).thenReturn(commands);
        return v;
    }

    @Test
    @SuppressWarnings("unchecked")
    void FR_075b_assignedFeedback_inWork_deniedRoleEmpty() {
        var service = mock(FeedbackService.class);
        var mine = view(1, List.of("start-handling", "add-note"));
        var other = view(2, List.of("add-note"));
        when(service.list(null, null)).thenReturn(List.of(mine, other));
        var residents = mock(ResidentApi.class);
        when(residents.identity(9109L))
                .thenReturn(new IdentityView(9109L, "NCT-2026-009109", "Đặng Văn Long", Optional.empty()));
        ObjectProvider<CurrentUser> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(FakePermissions.user(3, Role.NURSING_STAFF));

        assertThat(new FeedbackWorkItems(service, residents, provider).items())
                .singleElement()
                .satisfies(i -> {
                    assertThat(i.subject().id()).isEqualTo(1);
                    assertThat(i.steps()).containsExactly(WorkStep.HANDLE_FEEDBACK);
                });

        when(service.list(null, null)).thenThrow(new PermissionDeniedException("Không có quyền"));
        assertThat(new FeedbackWorkItems(service, residents, provider).items()).isEmpty();
    }
}
