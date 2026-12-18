package com.eldercare.backend.roombedallocation.internal.bed.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.roombedallocation.api.dto.BedStatus;
import com.eldercare.backend.roombedallocation.api.dto.LocationView;
import com.eldercare.backend.roombedallocation.internal.bed.domain.BedDetails;
import com.eldercare.backend.roombedallocation.internal.bed.persistence.BedReadinessStore;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** Kiểm thử 2026-12-15 (BF-05): giường Chờ sẵn sàng vào việc của người xác nhận. */
class BedReadinessWorkItemsTest {

    @SuppressWarnings("unchecked")
    private static ObjectProvider<CurrentUser> provider(CurrentUser user) {
        ObjectProvider<CurrentUser> p = mock(ObjectProvider.class);
        when(p.getObject()).thenReturn(user);
        return p;
    }

    @Test
    void BF05_floorManagerSeesAwaitingBed_othersNothing() {
        Instant since = Instant.parse("2026-12-15T02:00:00Z");
        var location = new LocationView(1L, "Khu A", 2L, "Tầng 3", 3L, "Phòng 301", 9107L, "G1");
        var bed = new BedDetails(
                9107, 3, "G1", BedStatus.AWAITING_READY, 1, location, null, null, null, null, false, null, List.of());
        var readiness = mock(BedReadinessService.class);
        when(readiness.awaitingReadyBeds(null)).thenReturn(List.of(bed));
        var store = mock(BedReadinessStore.class);
        when(store.awaitingSince()).thenReturn(Map.of(9107L, since));
        CurrentUser floorManager = FakePermissions.user(1, Role.FLOOR_MANAGER);

        assertThat(new BedReadinessWorkItems(readiness, store, provider(floorManager)).items())
                .singleElement()
                .satisfies(i -> {
                    assertThat(i.subject().id()).isEqualTo(9107);
                    assertThat(i.title()).isEqualTo("Giường G1 · Phòng 301 · Tầng 3");
                    assertThat(i.since()).isEqualTo(since);
                    assertThat(i.steps()).containsExactly(WorkStep.CONFIRM_BED_READY);
                });
        assertThat(new BedReadinessWorkItems(readiness, store, provider(FakePermissions.user(2, Role.OFFICE_STAFF)))
                        .items())
                .isEmpty();

        // Trưởng tầng không được giao tầng nào: service ném lỗi quyền, danh sách rỗng
        when(readiness.awaitingReadyBeds(null)).thenThrow(new PermissionDeniedException("x"));
        assertThat(new BedReadinessWorkItems(readiness, store, provider(floorManager)).items())
                .isEmpty();
    }
}
