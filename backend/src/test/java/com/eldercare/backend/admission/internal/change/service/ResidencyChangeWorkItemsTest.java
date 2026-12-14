package com.eldercare.backend.admission.internal.change.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestDetails;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.admission.internal.change.domain.Addendum;
import com.eldercare.backend.admission.internal.change.domain.ChangeConfirmationRequest;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** 000 FR-075b BF-08: việc của Hành chính ở yêu cầu điều chỉnh hợp đồng (bổ sung 2026-12-14). */
class ResidencyChangeWorkItemsTest {

    private static final Instant CREATED = Instant.parse("2026-12-10T02:00:00Z");
    private static final Instant DECIDED = Instant.parse("2026-12-11T03:00:00Z");
    private static final Instant RESPONDED = Instant.parse("2026-12-12T04:00:00Z");

    private ResidencyChangeService changes;
    private CurrentUser user;
    private ResidencyChangeWorkItems source;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        changes = mock(ResidencyChangeService.class);
        ResidentApi residents = mock(ResidentApi.class);
        when(residents.identity(20L)).thenReturn(new IdentityView(20, "NCT-1", "Nguyễn Văn A", Optional.empty()));
        user = mock(CurrentUser.class);
        when(user.type()).thenReturn(AccountType.STAFF);
        when(user.roles()).thenReturn(Set.of(Role.OFFICE_STAFF));
        ObjectProvider<CurrentUser> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(user);
        source = new ResidencyChangeWorkItems(changes, residents, provider);
    }

    @Test
    void items_eachWaitingStateGivesItsStep_awaitingRepresentativeIsNotOfficeWork() {
        // Dựng mock trước, không lồng vào when(...) (Mockito UnfinishedStubbing)
        List<ResidencyChangeService.View> views = List.of(
                view(1, "APPROVED", null, addendum(Addendum.Status.PENDING_SIGNATURE)),
                view(2, "APPROVED", null, addendum(Addendum.Status.PENDING_EFFECTIVE)),
                view(3, "DRAFT", confirmation(ChangeConfirmationRequest.DECLINED), null),
                view(4, "DRAFT", confirmation(ChangeConfirmationRequest.AWAITING), null),
                view(5, "DRAFT", null, null));
        when(changes.list(any(), any())).thenReturn(views);

        List<WorkItem> items = source.items();

        assertThat(items).extracting(i -> i.subject().id()).containsExactly(1L, 3L, 5L);
        assertThat(items).allSatisfy(i -> {
            assertThat(i.flow()).isEqualTo(WorkFlow.RESIDENCY_CHANGE);
            assertThat(i.subject().type()).isEqualTo(WorkSubjectType.RESIDENCY_CHANGE_REQUEST);
            assertThat(i.residentId()).isEqualTo(20L);
            assertThat(i.title()).isEqualTo("Nguyễn Văn A · NCT-1");
        });
        assertThat(items.get(0).steps()).containsExactly(WorkStep.SIGN_ADDENDUM);
        assertThat(items.get(0).since()).isEqualTo(DECIDED);
        assertThat(items.get(1).steps()).containsExactly(WorkStep.REVISE_CHANGE_REQUEST);
        assertThat(items.get(1).since()).isEqualTo(RESPONDED);
        assertThat(items.get(2).steps()).containsExactly(WorkStep.COMPLETE_CHANGE_REQUEST);
        assertThat(items.get(2).since()).isEqualTo(CREATED);
    }

    @Test
    void items_onlyOfficeStaffHaveThisWork() {
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        assertThat(source.items()).isEmpty();
    }

    private static ResidencyChangeService.View view(
            long id, String status, SimpleRecord<ChangeConfirmationRequest> confirmation, Addendum addendum) {
        Target target = new Target("M02.CONTRACT", "9", 20L, null);
        var request = new ApprovalRequestView(
                id,
                "YC-" + id,
                ResidencyChangeHandler.TYPE,
                status,
                null,
                target,
                50,
                CREATED,
                null,
                null,
                null,
                null,
                null,
                "APPROVED".equals(status) ? DECIDED : null,
                null,
                false,
                null,
                null,
                false,
                null,
                null,
                null,
                1);
        return new ResidencyChangeService.View(
                new ApprovalRequestDetails(request, List.of()),
                null,
                addendum == null ? null : addendum.id(),
                null,
                true,
                target,
                true,
                Optional.empty(),
                null,
                Optional.ofNullable(confirmation),
                Optional.ofNullable(addendum),
                Optional.empty(),
                Optional.empty(),
                false,
                List.of());
    }

    private static Addendum addendum(Addendum.Status status) {
        Addendum a = mock(Addendum.class);
        when(a.status()).thenReturn(status);
        when(a.createdAt()).thenReturn(DECIDED);
        return a;
    }

    @SuppressWarnings("unchecked")
    private static SimpleRecord<ChangeConfirmationRequest> confirmation(String status) {
        ChangeConfirmationRequest content =
                new ChangeConfirmationRequest(1, 50, CREATED, 7L, 70L, RESPONDED, "lý do", null);
        SimpleRecord<ChangeConfirmationRequest> record = mock(SimpleRecord.class);
        when(record.status()).thenReturn(status);
        when(record.content()).thenReturn(content);
        return record;
    }
}
