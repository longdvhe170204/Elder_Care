package com.eldercare.backend.admission.internal.death.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.PermissionResult;
import com.eldercare.backend.admission.api.dto.PostDeathItemCode;
import com.eldercare.backend.admission.api.dto.PostDeathItemStatus;
import com.eldercare.backend.admission.api.dto.PostDeathItemStatusView;
import com.eldercare.backend.admission.internal.death.domain.DeathRecord;
import com.eldercare.backend.admission.internal.death.persistence.DeathStore;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/**
 * 000 FR-075b (BF-10, qua đời; Q-542): danh sách việc sau qua đời còn mục Chưa hoàn thành vào việc của đúng vai trò như hồ
 * sơ kết thúc; mục Hoàn thành, Không áp dụng không vào. Cảnh báo, sự cố do người xử lý từng bản ghi đóng nên không vào.
 */
class PostDeathWorkItemsTest {

    private static final PermissionResult ALLOWED =
            new PermissionResult(true, Optional.empty(), Optional.empty(), Optional.empty());
    private static final Instant DEATH_AT = Instant.parse("2026-12-15T02:00:00Z");

    private static Map<PostDeathItemCode, PostDeathItemStatusView> statuses(PostDeathItemStatus all) {
        Map<PostDeathItemCode, PostDeathItemStatusView> map = new EnumMap<>(PostDeathItemCode.class);
        for (PostDeathItemCode code : PostDeathItemCode.values()) map.put(code, new PostDeathItemStatusView(all, null));
        return map;
    }

    @SuppressWarnings("unchecked")
    private static List<WorkItem> itemsFor(CurrentUser user, Map<PostDeathItemCode, PostDeathItemStatusView> current) {
        var record = new DeathRecord(21, 9041, DEATH_AT, "Phòng 201", "Hà", 5, null, null, 1, 1, DEATH_AT);
        var store = mock(DeathStore.class);
        when(store.open()).thenReturn(List.of(record));
        var tasks = mock(PostDeathTaskService.class);
        when(tasks.current(9041)).thenReturn(current);
        var residents = mock(ResidentApi.class);
        when(residents.identity(9041L))
                .thenReturn(new IdentityView(9041L, "NCT-2026-009041", "Trịnh Văn Giáp", Optional.empty()));
        var permissions = mock(PermissionApi.class);
        when(permissions.hasPermission(any(), any(), any())).thenReturn(ALLOWED);
        ObjectProvider<CurrentUser> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(user);
        return new PostDeathWorkItems(store, tasks, residents, permissions, provider).items();
    }

    @Test
    void FR_075b_unfinishedPostDeathItems_goToTheirRoles() {
        var current = statuses(PostDeathItemStatus.NOT_COMPLETED);

        var office = itemsFor(FakePermissions.user(1, Role.OFFICE_STAFF), current);
        assertThat(office).hasSize(1);
        assertThat(office.getFirst().flow()).isEqualTo(WorkFlow.POST_DEATH);
        assertThat(office.getFirst().subject()).isEqualTo(new WorkSubject(WorkSubjectType.DEATH_RECORD, 21));
        assertThat(office.getFirst().residentId()).isEqualTo(9041L);
        assertThat(office.getFirst().title()).isEqualTo("Trịnh Văn Giáp · NCT-2026-009041");
        assertThat(office.getFirst().since()).isEqualTo(DEATH_AT);
        assertThat(office.getFirst().steps())
                .containsExactly(WorkStep.ENDING_COSTS, WorkStep.ENDING_BELONGINGS, WorkStep.ENDING_MEDICATION);
        assertThat(itemsFor(FakePermissions.user(2, Role.NURSING_STAFF), current)
                        .getFirst()
                        .steps())
                .containsExactly(WorkStep.ENDING_BELONGINGS, WorkStep.ENDING_MEDICATION);
        assertThat(itemsFor(FakePermissions.user(3, Role.ACCOUNTANT), current)
                        .getFirst()
                        .steps())
                .containsExactly(WorkStep.ENDING_SETTLEMENT);
        assertThat(itemsFor(FakePermissions.user(4, Role.CAREGIVER), current)).isEmpty();
    }

    @Test
    void FR_075b_doneOrNotApplicableItems_doNotShow() {
        var current = statuses(PostDeathItemStatus.NOT_APPLICABLE);
        current.put(
                PostDeathItemCode.FINAL_PERIOD_COSTS, new PostDeathItemStatusView(PostDeathItemStatus.COMPLETED, null));
        current.put(PostDeathItemCode.SETTLEMENT, new PostDeathItemStatusView(PostDeathItemStatus.NOT_COMPLETED, null));
        current.put(
                PostDeathItemCode.ALERTS_INCIDENTS,
                new PostDeathItemStatusView(PostDeathItemStatus.NOT_COMPLETED, null));

        assertThat(itemsFor(FakePermissions.user(1, Role.OFFICE_STAFF), current))
                .isEmpty();
        assertThat(itemsFor(FakePermissions.user(3, Role.ACCOUNTANT), current)
                        .getFirst()
                        .steps())
                .containsExactly(WorkStep.ENDING_SETTLEMENT);
    }
}
