package com.eldercare.backend.billing.internal.purchase.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.billing.internal.purchase.domain.PurchaseDetails;
import com.eldercare.backend.common.Role;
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

/** Kiểm thử 2026-12-15 (BF-09): đề nghị mua hộ Chờ đồng ý chỉ có thông báo, "Việc của tôi" của Quản lý viện trống. */
class PurchaseAssistanceWorkItemsTest {

    @SuppressWarnings("unchecked")
    private static ObjectProvider<CurrentUser> provider(CurrentUser user) {
        ObjectProvider<CurrentUser> p = mock(ObjectProvider.class);
        when(p.getObject()).thenReturn(user);
        return p;
    }

    private static ResidentApi residents() {
        var residents = mock(ResidentApi.class);
        when(residents.identity(9105L))
                .thenReturn(new IdentityView(9105L, "NCT-2026-009105", "Vũ Văn Hải", Optional.empty()));
        return residents;
    }

    @Test
    @SuppressWarnings("unchecked")
    void BF09_managerSeesRequestAwaitingConsent_officeDoesNot() {
        Instant sent = Instant.parse("2026-12-15T09:00:00Z");
        SimpleRecord<PurchaseDetails> row = mock(SimpleRecord.class);
        PurchaseDetails content = new PurchaseDetails(
                null, "Áo ấm", null, null, "STAFF", 8, null, 1, sent, false, null, null, null, null);
        when(row.id()).thenReturn(81L);
        when(row.residentId()).thenReturn(9105L);
        when(row.content()).thenReturn(content);
        var purchases = mock(PurchaseAssistanceService.class);
        when(purchases.list(null, "AWAITING_CONSENT")).thenReturn(List.of(row));
        var permissions = mock(PermissionApi.class);
        when(permissions.permissions(any()))
                .thenReturn(Set.of(
                        new PermissionKey(Function.PURCHASE_ON_BEHALF, Operation.VIEW),
                        new PermissionKey(Function.PURCHASE_ON_BEHALF, Operation.APPROVE)));

        assertThat(new PurchaseAssistanceWorkItems(
                                purchases,
                                residents(),
                                permissions,
                                provider(FakePermissions.user(1, Role.NURSING_HOME_MANAGER)))
                        .items())
                .singleElement()
                .satisfies(i -> {
                    assertThat(i.subject().id()).isEqualTo(81);
                    assertThat(i.since()).isEqualTo(sent);
                    assertThat(i.steps()).containsExactly(WorkStep.DECIDE_PURCHASE_ASSISTANCE);
                });
        assertThat(new PurchaseAssistanceWorkItems(
                                purchases,
                                residents(),
                                permissions,
                                provider(FakePermissions.user(2, Role.OFFICE_STAFF)))
                        .items())
                .isEmpty();
    }
}
