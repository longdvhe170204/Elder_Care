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
import com.eldercare.backend.admission.internal.change.domain.Addendum;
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
    private ResidencyChangeHandler handler;
    private CurrentUser user;
    private ResidencyChangeWorkItems source;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        changes = mock(ResidencyChangeService.class);
        handler = mock(ResidencyChangeHandler.class);
        ResidentApi residents = mock(ResidentApi.class);
        when(residents.identity(20L)).thenReturn(new IdentityView(20, "NCT-1", "Nguyễn Văn A", Optional.empty()));
        user = mock(CurrentUser.class);
        when(user.type()).thenReturn(AccountType.STAFF);
        when(user.roles()).thenReturn(Set.of(Role.OFFICE_STAFF));
        ObjectProvider<CurrentUser> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(user);
        source = new ResidencyChangeWorkItems(changes, handler, residents, provider);
    }

    @Test
    void items_eachWaitingStateGivesItsStep() {
        // Dựng mock trước, không lồng vào when(...) (Mockito UnfinishedStubbing)
        List<ResidencyChangeService.View> views = List.of(
                view(1, "APPROVED", addendum(Addendum.Status.PENDING_SIGNATURE)),
                view(2, "APPROVED", addendum(Addendum.Status.PENDING_EFFECTIVE)),
                view(5, "DRAFT", null));
        when(changes.list(any(), any())).thenReturn(views);

        List<WorkItem> items = source.items();

        assertThat(items).extracting(i -> i.subject().id()).containsExactly(1L, 5L);
        assertThat(items).allSatisfy(i -> {
            assertThat(i.flow()).isEqualTo(WorkFlow.RESIDENCY_CHANGE);
            assertThat(i.subject().type()).isEqualTo(WorkSubjectType.RESIDENCY_CHANGE_REQUEST);
            assertThat(i.residentId()).isEqualTo(20L);
            assertThat(i.title()).isEqualTo("Nguyễn Văn A · NCT-1");
        });
        assertThat(items.get(0).steps()).containsExactly(WorkStep.SIGN_ADDENDUM);
        assertThat(items.get(0).since()).isEqualTo(DECIDED);
        // Q-557: nháp chỉ còn việc hoàn thiện rồi gửi duyệt, không chờ người đại diện xác nhận
        assertThat(items.get(1).steps()).containsExactly(WorkStep.COMPLETE_CHANGE_REQUEST);
        assertThat(items.get(1).since()).isEqualTo(CREATED);
    }

    @Test
    void items_doctorWithoutAReassessmentDraftHasNoWork() {
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        List<ResidencyChangeService.View> views =
                List.of(view(1, "APPROVED", addendum(Addendum.Status.PENDING_SIGNATURE)), view(5, "DRAFT", null));
        when(changes.list(any(), any())).thenReturn(views);
        assertThat(source.items()).isEmpty();
    }

    @Test
    void items_Q564_careLevelDraftAwaitingAssessmentIsTheDoctorsReassessment() {
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        List<ResidencyChangeService.View> views =
                List.of(view(5, "DRAFT", null, ResidencyChangeHandler.CareLevelReview.AWAITING_ASSESSMENT));
        when(changes.list(any(), any())).thenReturn(views);

        List<WorkItem> items = source.items();

        assertThat(items).singleElement().satisfies(i -> {
            assertThat(i.subject().id()).isEqualTo(5L);
            assertThat(i.steps()).containsExactly(WorkStep.REASSESS_CARE_LEVEL);
            assertThat(i.since()).isEqualTo(CREATED);
        });
    }

    @Test
    void items_Q564_officeWaitsForTheReassessmentBeforeCompleting() {
        List<ResidencyChangeService.View> views =
                List.of(view(5, "DRAFT", null, ResidencyChangeHandler.CareLevelReview.AWAITING_ASSESSMENT));
        when(changes.list(any(), any())).thenReturn(views);
        assertThat(source.items()).isEmpty();
    }

    @Test
    void items_Q565_awaitingTheFamilysDecisionStaysWithTheDoctor() {
        when(user.roles()).thenReturn(Set.of(Role.OFFICE_STAFF, Role.DOCTOR));
        List<ResidencyChangeService.View> views =
                List.of(view(5, "DRAFT", null, ResidencyChangeHandler.CareLevelReview.AWAITING_FAMILY_DECISION));
        when(changes.list(any(), any())).thenReturn(views);
        assertThat(source.items())
                .singleElement()
                .satisfies(i -> assertThat(i.steps()).containsExactly(WorkStep.DECIDE_CARE_LEVEL));
    }

    @Test
    void items_Q564_matchedAssessmentTellsTheOfficeTheDoctorHasAssessed() {
        List<ResidencyChangeService.View> views =
                List.of(view(5, "DRAFT", null, ResidencyChangeHandler.CareLevelReview.MATCHED));
        when(changes.list(any(), any())).thenReturn(views);
        assertThat(source.items())
                .singleElement()
                .satisfies(i -> assertThat(i.steps()).containsExactly(WorkStep.CARE_LEVEL_ASSESSED));
    }

    /** D yêu cầu 2026-12-19: lập tại quầy, Bác sĩ đánh giá khác mức đề nghị thì Hành chính mở phiếu báo gia đình. */
    @Test
    void items_Q564_requestedAtFacilityAndAssessedDifferentlyIsTheOfficesWork() {
        List<ResidencyChangeService.View> views =
                List.of(view(5, "DRAFT", null, ResidencyChangeHandler.CareLevelReview.AWAITING_FAMILY_DECISION, true));
        when(changes.list(any(), any())).thenReturn(views);
        assertThat(source.items()).singleElement().satisfies(i -> {
            assertThat(i.steps()).containsExactly(WorkStep.CARE_LEVEL_ASSESSED);
            assertThat(i.since()).isEqualTo(CREATED);
        });
    }

    @Test
    void items_Q565_doctorDecidesEvenWhenRequestedAtFacility() {
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        List<ResidencyChangeService.View> views =
                List.of(view(5, "DRAFT", null, ResidencyChangeHandler.CareLevelReview.AWAITING_FAMILY_DECISION, true));
        when(changes.list(any(), any())).thenReturn(views);
        assertThat(source.items())
                .singleElement()
                .satisfies(x -> assertThat(x.steps()).containsExactly(WorkStep.DECIDE_CARE_LEVEL));
    }

    @Test
    void items_otherStaffHaveNoWork() {
        when(user.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        assertThat(source.items()).isEmpty();
    }

    private static ResidencyChangeService.View view(long id, String status, Addendum addendum) {
        return view(id, status, addendum, null);
    }

    private static ResidencyChangeService.View view(
            long id, String status, Addendum addendum, ResidencyChangeHandler.CareLevelReview review) {
        return view(id, status, addendum, review, false);
    }

    private static ResidencyChangeService.View view(
            long id,
            String status,
            Addendum addendum,
            ResidencyChangeHandler.CareLevelReview review,
            boolean requestedAtFacility) {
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
                requestedAtFacility,
                review,
                true,
                target,
                Optional.ofNullable(addendum),
                Optional.empty(),
                Optional.empty(),
                false,
                List.of(),
                null,
                null);
    }

    private static Addendum addendum(Addendum.Status status) {
        Addendum a = mock(Addendum.class);
        when(a.status()).thenReturn(status);
        when(a.createdAt()).thenReturn(DECIDED);
        return a;
    }
}
