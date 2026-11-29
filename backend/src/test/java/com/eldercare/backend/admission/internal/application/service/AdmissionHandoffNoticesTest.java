package com.eldercare.backend.admission.internal.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.eldercare.backend.admission.api.dto.DepositStatus;
import com.eldercare.backend.admission.api.events.AdmissionHandoffNotice;
import com.eldercare.backend.admission.api.events.ContractSentForSignature;
import com.eldercare.backend.admission.api.events.DepositStatusChanged;
import com.eldercare.backend.admission.internal.application.domain.AdmissionApplication;
import com.eldercare.backend.admission.internal.application.persistence.AdmissionApplicationStore;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.IdentityView;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import com.eldercare.backend.resident.api.events.InitialAssessmentConfirmed;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/**
 * Q-466 (004 FR-004c) bước 2 → 4: gửi ký có cọc báo Kế toán; đánh giá đầu vào xác nhận, cọc đạt báo Hành chính; chỉ khi
 * người cao tuổi còn Đang tiếp nhận và có lượt đăng ký mở.
 */
class AdmissionHandoffNoticesTest {

    private final List<Object> published = new ArrayList<>();

    private AdmissionHandoffNotices notices(ResidentStatus status) {
        var application = mock(AdmissionApplication.class);
        when(application.id()).thenReturn(7L);
        when(application.residentId()).thenReturn(9111L);
        var store = mock(AdmissionApplicationStore.class);
        when(store.findOpen(9111L)).thenReturn(Optional.of(application));
        var residents = mock(ResidentApi.class);
        when(residents.status(9111L)).thenReturn(status);
        when(residents.identity(9111L))
                .thenReturn(new IdentityView(9111L, "NCT-2026-009111", "Trần Văn Thử Nghiệm", Optional.empty()));
        var events = mock(ApplicationEventPublisher.class);
        doAnswer(i -> published.add(i.getArgument(0))).when(events).publishEvent(any(Object.class));
        var time = mock(BusinessTime.class);
        when(time.now()).thenReturn(Instant.parse("2026-11-29T02:00:00Z"));
        return new AdmissionHandoffNotices(store, residents, events, time);
    }

    private AdmissionHandoffNotice only() {
        assertThat(published).hasSize(1);
        return (AdmissionHandoffNotice) published.getFirst();
    }

    @Test
    void Q_466_sentWithDeposit_notifiesAccountant_withoutDeposit_nothing() {
        var n = notices(ResidentStatus.ADMISSION_IN_PROGRESS);
        n.onSent(new ContractSentForSignature(3, 9111, false));
        assertThat(published).isEmpty();

        n.onSent(new ContractSentForSignature(3, 9111, true));
        var notice = only();
        assertThat(notice.kind()).isEqualTo(AdmissionHandoffNotice.Kind.DEPOSIT_NEEDED);
        assertThat(notice.subjectId()).isEqualTo(7);
        assertThat(notice.notificationRequests().getFirst().recipientGroups())
                .containsExactly(new RecipientGroup.FacilityRole(Role.ACCOUNTANT));
        assertThat(notice.notificationRequests().getFirst().shortContent().orElseThrow())
                .contains("Trần Văn Thử Nghiệm · NCT-2026-009111")
                .doesNotContainPattern("[0-9]+([.][0-9]{3})+ đ");
    }

    @Test
    void Q_466_assessmentConfirmed_and_depositSatisfied_notifyOffice() {
        var n = notices(ResidentStatus.ADMISSION_IN_PROGRESS);
        n.onAssessment(new InitialAssessmentConfirmed(9111, 1, CareLevel.BASIC));
        assertThat(only().kind()).isEqualTo(AdmissionHandoffNotice.Kind.ASSESSMENT_CONFIRMED);
        published.clear();

        n.onDeposit(new DepositStatusChanged(3, 9111, DepositStatus.NOT_SATISFIED, null, null, Instant.now()));
        assertThat(published).isEmpty();
        n.onDeposit(new DepositStatusChanged(3, 9111, DepositStatus.SATISFIED, 5L, 9L, Instant.now()));
        assertThat(only().kind()).isEqualTo(AdmissionHandoffNotice.Kind.DEPOSIT_SATISFIED);
        assertThat(only().notificationRequests().getFirst().recipientGroups())
                .containsExactly(new RecipientGroup.FacilityRole(Role.OFFICE_STAFF));
    }

    @Test
    void Q_466_residentAlreadyInResidence_noNotice() {
        var n = notices(ResidentStatus.IN_RESIDENCE);
        n.onSent(new ContractSentForSignature(3, 9111, true));
        n.onDeposit(new DepositStatusChanged(3, 9111, DepositStatus.SATISFIED, 5L, 9L, Instant.now()));
        assertThat(published).isEmpty();
    }
}
