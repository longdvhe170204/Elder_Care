package com.eldercare.backend.resident.internal.assessment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** Kiểm thử 2026-12-17: đánh giá lại ra mức khác mà chưa có yêu cầu đổi mức thì vào "Việc của tôi" của Hành chính. */
class CareLevelChangeWorkItemsTest {

    private static final Instant CONFIRMED = Instant.parse("2026-12-17T01:10:00Z");

    private CareLevelChangeRequestReminderService reminders;
    private CurrentUser user;
    private CareLevelChangeWorkItems source;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        reminders = mock(CareLevelChangeRequestReminderService.class);
        ResidentApi residents = mock(ResidentApi.class);
        when(residents.identity(20L)).thenReturn(new IdentityView(20, "NCT-1", "Nguyễn Văn A", Optional.empty()));
        user = mock(CurrentUser.class);
        when(user.type()).thenReturn(AccountType.STAFF);
        when(user.roles()).thenReturn(Set.of(Role.OFFICE_STAFF));
        ObjectProvider<CurrentUser> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(user);
        source = new CareLevelChangeWorkItems(reminders, residents, provider);
    }

    @Test
    void items_pendingChangeIsOfficeWork_titleNamesTheNewLevelInVietnamese() {
        when(reminders.pending())
                .thenReturn(List.of(
                        new CareLevelChangeRequestReminderService.PendingChange(20, 7, CareLevel.SPECIAL, CONFIRMED)));

        List<WorkItem> items = source.items();

        assertThat(items).singleElement().satisfies(i -> {
            assertThat(i.flow()).isEqualTo(WorkFlow.CARE_LEVEL_CHANGE);
            assertThat(i.subject().type()).isEqualTo(WorkSubjectType.CARE_LEVEL_CHANGE);
            assertThat(i.subject().id()).isEqualTo(20L);
            assertThat(i.residentId()).isEqualTo(20L);
            assertThat(i.title()).isEqualTo("Nguyễn Văn A · NCT-1 · Mức mới: Đặc biệt");
            assertThat(i.steps()).containsExactly(WorkStep.CREATE_CARE_LEVEL_CHANGE_REQUEST);
            assertThat(i.since()).isEqualTo(CONFIRMED);
        });
    }

    @Test
    void items_notOfficeStaff_none() {
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));

        assertThat(source.items()).isEmpty();
    }
}
