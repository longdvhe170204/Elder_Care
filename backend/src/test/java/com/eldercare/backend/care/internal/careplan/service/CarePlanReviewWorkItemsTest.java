package com.eldercare.backend.care.internal.careplan.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.care.internal.careplan.service.CarePlanReviews.QueueRow;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** BF-06 (2026-12-11): người trong hàng chờ kế hoạch chăm sóc hiện ở Việc của tôi của Bác sĩ, vai trò khác không thấy. */
class CarePlanReviewWorkItemsTest {
    private final CarePlanReviews reviews = mock(CarePlanReviews.class);
    private final ResidentApi residents = mock(ResidentApi.class);
    private final CurrentUser user = mock(CurrentUser.class);

    @SuppressWarnings("unchecked")
    private CarePlanReviewWorkItems source() {
        ObjectProvider<CurrentUser> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(user);
        return new CarePlanReviewWorkItems(reviews, residents, provider);
    }

    @Test
    void doctorSeesOneItemPerQueuedResidentLinkedToTheirCarePlan() {
        var since = Instant.parse("2026-12-09T18:45:00Z");
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        when(reviews.queue()).thenReturn(List.of(new QueueRow(9109, List.of(), Optional.empty(), since)));
        var identity = mock(IdentityView.class);
        when(identity.fullName()).thenReturn("Nguyễn Văn Sơn");
        when(identity.profileCode()).thenReturn("NCT-2026-009109");
        when(residents.identity(9109)).thenReturn(identity);

        var items = source().items();

        assertThat(items).hasSize(1);
        var item = items.getFirst();
        assertThat(item.flow()).isEqualTo(WorkFlow.CARE_PLAN_REVIEW);
        assertThat(item.subject().type()).isEqualTo(WorkSubjectType.CARE_PLAN);
        assertThat(item.subject().id()).isEqualTo(9109);
        assertThat(item.residentId()).isEqualTo(9109L);
        assertThat(item.title()).isEqualTo("Nguyễn Văn Sơn · NCT-2026-009109");
        assertThat(item.steps()).containsExactly(WorkStep.REVIEW_CARE_PLAN);
        assertThat(item.since()).isEqualTo(since);
    }

    @Test
    void otherRolesSeeNothing() {
        when(user.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        assertThat(source().items()).isEmpty();
    }
}
