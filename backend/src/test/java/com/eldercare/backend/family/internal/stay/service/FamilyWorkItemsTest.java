package com.eldercare.backend.family.internal.stay.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.family.internal.stay.domain.FamilyStay;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** 000 FR-075b (BF-12 bước 12): lượt ở lại Chờ xác nhận vào việc của người xác nhận; vai trò khác không gọi danh sách. */
class FamilyWorkItemsTest {

    @Test
    @SuppressWarnings("unchecked")
    void FR_075b_floorManagerSeesStayToConfirm_caregiverNothing() {
        SimpleRecord<FamilyStay> stay = mock(SimpleRecord.class);
        when(stay.id()).thenReturn(8L);
        when(stay.residentId()).thenReturn(9109L);
        when(stay.createdAt()).thenReturn(Instant.parse("2026-11-29T01:00:00Z"));
        var stays = mock(FamilyStayService.class);
        when(stays.awaitingMyConfirmation()).thenReturn(List.of(stay));
        var residents = mock(ResidentApi.class);
        when(residents.identity(9109L))
                .thenReturn(new IdentityView(9109L, "NCT-2026-009109", "Đặng Văn Long", Optional.empty()));
        ObjectProvider<CurrentUser> provider = mock(ObjectProvider.class);

        when(provider.getObject()).thenReturn(FakePermissions.user(3, Role.FLOOR_MANAGER));
        assertThat(new StayWorkItems(stays, residents, provider).items())
                .singleElement()
                .satisfies(i -> {
                    assertThat(i.steps()).containsExactly(WorkStep.CONFIRM_STAY);
                    assertThat(i.title()).isEqualTo("Đặng Văn Long · NCT-2026-009109");
                });

        when(provider.getObject()).thenReturn(FakePermissions.user(4, Role.CAREGIVER));
        assertThat(new StayWorkItems(stays, residents, provider).items()).isEmpty();
        verify(stays, times(1)).awaitingMyConfirmation();
    }
}
