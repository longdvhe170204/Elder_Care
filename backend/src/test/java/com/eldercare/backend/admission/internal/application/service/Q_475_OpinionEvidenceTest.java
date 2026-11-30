package com.eldercare.backend.admission.internal.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.admission.internal.application.domain.AdmissionApplication;
import com.eldercare.backend.admission.internal.application.domain.AdmissionOpinion;
import com.eldercare.backend.admission.internal.application.domain.ApplicationStatus;
import com.eldercare.backend.admission.internal.application.domain.OpinionChoice;
import com.eldercare.backend.admission.internal.application.persistence.AdmissionApplicationStore;
import com.eldercare.backend.admission.internal.transition.service.ResidencyLock;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.file.FileApi;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.OpinionSourceApi;
import com.eldercare.backend.resident.api.dto.OpinionSource;
import com.eldercare.backend.resident.api.dto.OpinionSourceType;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Q-475 (chủ dự án chốt 2026-11-29; 004 FR-004a): ý kiến về việc vào ở có bằng chứng theo nguồn. Nguồn là chính người cao
 * tuổi và ý kiến Đồng ý, Không đồng ý thì bắt buộc tệp bản ký hoặc điểm chỉ; nguồn khác hoặc Không bày tỏ được thì bắt
 * buộc ghi chú hoàn cảnh và người chứng kiến. Tệp gắn vào ý kiến trong cùng lệnh.
 */
class Q_475_OpinionEvidenceTest {

    private static final OpinionSource RESIDENT = new OpinionSource(OpinionSourceType.RESIDENT, null);
    private static final OpinionSource FAMILY = new OpinionSource(OpinionSourceType.FAMILY_MEMBER, 3L);

    private final AdmissionApplicationStore store = mock(AdmissionApplicationStore.class);
    private final FileApi files = mock(FileApi.class);
    private AdmissionOpinionService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        CurrentUser user = mock(CurrentUser.class);
        when(user.roles()).thenReturn(Set.of(Role.OFFICE_STAFF));
        when(user.accountId()).thenReturn(8L);
        ObjectProvider<CurrentUser> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(user);
        BusinessTime time = mock(BusinessTime.class);
        when(time.now()).thenReturn(Instant.parse("2026-11-29T03:00:00Z"));

        AdmissionApplication application = mock(AdmissionApplication.class);
        when(application.status()).thenReturn(ApplicationStatus.IN_PROGRESS);
        when(application.residentId()).thenReturn(5L);
        when(store.find(7L)).thenReturn(Optional.of(application));
        when(store.lock(7L)).thenReturn(Optional.of(application));
        when(store.insertOpinion(anyLong(), any(), any(), any(), any(), anyLong(), any()))
                .thenReturn(21L);
        when(store.findActiveOpinion(7L)).thenReturn(Optional.of(mock(AdmissionOpinion.class)));

        service = new AdmissionOpinionService(
                store,
                mock(ResidencyLock.class),
                mock(OpinionSourceApi.class),
                mock(AuditLogApi.class),
                time,
                provider,
                files);
    }

    private String rejected(OpinionChoice opinion, OpinionSource source, String note, Long fileId) {
        BusinessException error = catchThrowableOfType(
                BusinessException.class, () -> service.record(null, 7L, opinion, source, note, fileId));
        assertThat(error).isNotNull();
        return error.errorCode();
    }

    @Test
    void Q_475_residentAgreesOrDisagrees_withoutSignedCopy_isRejected() {
        assertThat(rejected(OpinionChoice.AGREE, RESIDENT, "Đồng ý vào ở", null))
                .isEqualTo("OPINION_EVIDENCE_REQUIRED");
        assertThat(rejected(OpinionChoice.DISAGREE, RESIDENT, null, null)).isEqualTo("OPINION_EVIDENCE_REQUIRED");
        verify(store, never()).insertOpinion(anyLong(), any(), any(), any(), any(), anyLong(), any());
    }

    @Test
    void Q_475_otherSourceOrUnableToExpress_withoutNote_isRejected() {
        assertThat(rejected(OpinionChoice.AGREE, FAMILY, "  ", null)).isEqualTo("OPINION_NOTE_REQUIRED");
        assertThat(rejected(OpinionChoice.UNABLE_TO_EXPRESS, RESIDENT, null, 9L))
                .isEqualTo("OPINION_NOTE_REQUIRED");
        verify(store, never()).insertOpinion(anyLong(), any(), any(), any(), any(), anyLong(), any());
    }

    @Test
    void Q_475_signedCopy_isStoredAndAttachedToTheOpinion() {
        service.record(null, 7L, OpinionChoice.DISAGREE, RESIDENT, null, 9L);

        verify(store)
                .insertOpinion(
                        7L, OpinionChoice.DISAGREE, RESIDENT, null, 9L, 8L, Instant.parse("2026-11-29T03:00:00Z"));
        verify(files).attach(9L, AdmissionOpinionService.EVIDENCE_OWNER_TYPE, 21L);
    }

    @Test
    void Q_475_familySourceWithNote_needsNoFile() {
        service.record(null, 7L, OpinionChoice.AGREE, FAMILY, "Con gái kể lại, có Hành chính chứng kiến", null);

        verify(files, never()).attach(anyLong(), any(), anyLong());
    }
}
