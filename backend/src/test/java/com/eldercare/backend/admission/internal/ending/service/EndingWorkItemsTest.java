package com.eldercare.backend.admission.internal.ending.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.PermissionResult;
import com.eldercare.backend.admission.api.dto.ConditionListView;
import com.eldercare.backend.admission.api.dto.ConditionStatus;
import com.eldercare.backend.admission.api.dto.ConditionView;
import com.eldercare.backend.admission.internal.ending.domain.EndingStatus;
import com.eldercare.backend.admission.internal.ending.domain.ResidencyEnding;
import com.eldercare.backend.admission.internal.ending.persistence.ResidencyEndingStore;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** 000 FR-075b (BF-10): mỗi điều kiện kết thúc chưa đạt vào việc của đúng vai trò; đạt hết thì Hành chính kết thúc. */
class EndingWorkItemsTest {

    private static final PermissionResult ALLOWED =
            new PermissionResult(true, Optional.empty(), Optional.empty(), Optional.empty());

    private static ConditionView line(String code, ConditionStatus status) {
        return new ConditionView(code, code, status, null, null, null);
    }

    @SuppressWarnings("unchecked")
    private static List<WorkItem> itemsFor(CurrentUser user, List<ConditionView> lines) {
        var ending = mock(ResidencyEnding.class);
        when(ending.id()).thenReturn(4L);
        when(ending.residentId()).thenReturn(9110L);
        when(ending.createdAt()).thenReturn(Instant.parse("2026-11-25T02:00:00Z"));
        var store = mock(ResidencyEndingStore.class);
        when(store.list(null, Set.of(EndingStatus.PREPARING))).thenReturn(List.of(ending));
        var conditions = mock(EndingConditionService.class);
        when(conditions.of(4L)).thenReturn(new ConditionListView(lines, List.of()));
        var residents = mock(ResidentApi.class);
        when(residents.identity(9110L))
                .thenReturn(new IdentityView(9110L, "NCT-2026-009110", "Người thử", Optional.empty()));
        var permissions = mock(PermissionApi.class);
        when(permissions.hasPermission(any(), any(), any())).thenReturn(ALLOWED);
        ObjectProvider<CurrentUser> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(user);
        return new EndingWorkItems(store, conditions, residents, permissions, provider).items();
    }

    @Test
    void FR_075b_unmetConditions_goToTheirRoles() {
        var lines = List.of(
                line("END_A_COSTS", ConditionStatus.NOT_MET),
                line("END_B_BELONGINGS", ConditionStatus.NOT_MET),
                line("END_E_HANDOVER", ConditionStatus.MET),
                line("END_H_SETTLEMENT", ConditionStatus.NOT_MET));

        assertThat(itemsFor(FakePermissions.user(1, Role.OFFICE_STAFF), lines)
                        .getFirst()
                        .steps())
                .containsExactly(WorkStep.ENDING_COSTS, WorkStep.ENDING_BELONGINGS);
        assertThat(itemsFor(FakePermissions.user(2, Role.NURSING_STAFF), lines)
                        .getFirst()
                        .steps())
                .containsExactly(WorkStep.ENDING_BELONGINGS);
        assertThat(itemsFor(FakePermissions.user(3, Role.ACCOUNTANT), lines)
                        .getFirst()
                        .steps())
                .containsExactly(WorkStep.ENDING_SETTLEMENT);
        assertThat(itemsFor(FakePermissions.user(4, Role.CAREGIVER), lines)).isEmpty();
    }

    @Test
    void FR_075b_allMet_officeCompletesEnding() {
        var lines =
                List.of(line("END_A_COSTS", ConditionStatus.MET), line("END_F_CONTRACT", ConditionStatus.AUTOMATIC));

        assertThat(itemsFor(FakePermissions.user(1, Role.OFFICE_STAFF), lines)
                        .getFirst()
                        .steps())
                .containsExactly(WorkStep.COMPLETE_ENDING);
        assertThat(itemsFor(FakePermissions.user(3, Role.ACCOUNTANT), lines)).isEmpty();
    }
}
