package com.eldercare.backend.resident.internal.assessment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.spi.CareLevelChangeRequestApi;
import com.eldercare.backend.resident.api.spi.CareRiskAgreementPort;
import com.eldercare.backend.resident.internal.assessment.domain.Assessment;
import com.eldercare.backend.resident.internal.assessment.domain.CareLevelChangeDecision.Decision;
import com.eldercare.backend.resident.internal.assessment.persistence.AssessmentRepository;
import com.eldercare.backend.resident.internal.assessment.persistence.CareLevelChangeDecisionStore;
import com.eldercare.backend.resident.internal.assessment.persistence.CareLevelHistoryStore;
import com.eldercare.backend.resident.internal.status.service.ProfileOpenGuard;
import java.time.Clock;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;

/**
 * 001 FR-036b: nhận đúng lần đánh giá gần nhất với mọi mã. So hai {@code Long} bằng {@code !=} chỉ đúng tới 127 (bộ nhớ
 * Long của JVM), từ 128 Hành chính không ghi được quyết định nào (2026-12-16).
 */
class CareLevelChangeDecisionLatestTest {

    private static final long RESIDENT = 7;

    @ParameterizedTest
    @ValueSource(longs = {1, 127, 128, 100_000})
    void FR_036b_latestAssessmentIsRecognisedForEveryId(long id) {
        // Qua được bước kiểm lần gần nhất thì dừng ở yêu cầu đổi mức đang mở
        assertThat(errorCode(id, id)).isEqualTo("CHANGE_REQUEST_EXISTS");
    }

    @Test
    void FR_036b_olderAssessmentIsRefused() {
        assertThat(errorCode(1001, 1000)).isEqualTo("NOT_LATEST_ASSESSMENT");
    }

    private static String errorCode(long latestId, long inputId) {
        var latest = mock(Assessment.class);
        when(latest.getId()).thenReturn(latestId);
        var assessments = mock(AssessmentRepository.class);
        when(assessments.findFirstByResidentIdAndStatusOrderByConfirmedAtDescIdDesc(anyLong(), any()))
                .thenReturn(Optional.of(latest));
        var history = mock(CareLevelHistoryStore.class);
        when(history.current(RESIDENT)).thenReturn(Optional.empty());
        var openRequests = mock(CareLevelChangeRequestApi.class);
        when(openRequests.hasOpenRequest(RESIDENT)).thenReturn(true);
        var user = mock(CurrentUser.class);
        when(user.type()).thenReturn(AccountType.STAFF);
        when(user.roles()).thenReturn(Set.of(Role.OFFICE_STAFF));
        ObjectProvider<CareLevelChangeRequestApi> requests = provider(openRequests);
        ObjectProvider<CareRiskAgreementPort> risks = provider(null);
        ObjectProvider<CurrentUser> currentUser = provider(user);
        var service = new CareLevelChangeDecisionService(
                mock(CareLevelChangeDecisionStore.class),
                assessments,
                mock(AssessmentContents.class, RETURNS_DEEP_STUBS),
                history,
                requests,
                risks,
                currentUser,
                mock(ApplicationEventPublisher.class),
                new BusinessTime(Clock.systemUTC()),
                mock(ProfileOpenGuard.class));
        var code = new String[1];
        assertThatThrownBy(() -> service.record(
                        null,
                        RESIDENT,
                        new CareLevelChangeDecisionService.Input(inputId, Decision.LEAVE_FACILITY, null, null, null)))
                .isInstanceOfSatisfying(BusinessException.class, e -> code[0] = e.errorCode());
        return code[0];
    }

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> provider(T value) {
        ObjectProvider<T> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(value);
        when(provider.getObject()).thenReturn(value);
        return provider;
    }
}
