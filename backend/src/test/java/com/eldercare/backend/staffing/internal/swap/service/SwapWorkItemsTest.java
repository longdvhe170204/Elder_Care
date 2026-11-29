package com.eldercare.backend.staffing.internal.swap.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.staffing.internal.swap.domain.SwapDetail;
import com.eldercare.backend.staffing.internal.swap.domain.SwapStatus;
import com.eldercare.backend.support.FakePermissions;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** 000 FR-075b (BF-13 bước 5): yêu cầu đổi ca Chờ người nhận đồng ý chỉ vào việc của chính người nhận. */
class SwapWorkItemsTest {

    @SuppressWarnings("unchecked")
    private static SimpleRecord<SwapDetail> swap(long id, long recipient) {
        var detail = mock(SwapDetail.class);
        when(detail.recipientStaffId()).thenReturn(recipient);
        SimpleRecord<SwapDetail> row = mock(SimpleRecord.class);
        when(row.id()).thenReturn(id);
        when(row.content()).thenReturn(detail);
        when(row.createdAt()).thenReturn(Instant.parse("2026-11-28T02:00:00Z"));
        return row;
    }

    @Test
    @SuppressWarnings("unchecked")
    void FR_075b_onlyRecipient_seesAcceptStep() {
        var records = mock(SwapRecords.class);
        var rows = List.of(swap(1, 5), swap(2, 6));
        when(records.swaps(Set.of(SwapStatus.AWAITING_RECIPIENT))).thenReturn(rows);
        CurrentUser me = FakePermissions.user(5, Role.CAREGIVER);
        ObjectProvider<CurrentUser> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(me);

        var items = new SwapWorkItems(records, provider).items();

        assertThat(items).singleElement().satisfies(i -> {
            assertThat(i.subject().id()).isEqualTo(1);
            assertThat(i.steps()).containsExactly(WorkStep.ACCEPT_SWAP);
        });
    }
}
