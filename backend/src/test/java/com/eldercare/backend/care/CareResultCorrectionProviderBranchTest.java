package com.eldercare.backend.care;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.FieldVisibilityApi;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.FailedLayer;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.InfoGroup;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionBasis;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.PermissionResult;
import com.eldercare.backend.administration.account.api.dto.Visibility;
import com.eldercare.backend.administration.correction.api.dto.CorrectionType;
import com.eldercare.backend.administration.correction.api.dto.CorrectionView;
import com.eldercare.backend.administration.correction.api.dto.CreationMethod;
import com.eldercare.backend.care.api.dto.Importance;
import com.eldercare.backend.care.api.dto.TaskStatus;
import com.eldercare.backend.care.api.events.BillableCareResultCorrected;
import com.eldercare.backend.care.api.events.SleepResultRecorded;
import com.eldercare.backend.care.api.events.SleepResultVoided;
import com.eldercare.backend.care.internal.qualitycheck.service.QualityCheckTaskVoids;
import com.eldercare.backend.care.internal.result.domain.CareResult;
import com.eldercare.backend.care.internal.result.domain.CareResultInput;
import com.eldercare.backend.care.internal.result.persistence.CareResultStore;
import com.eldercare.backend.care.internal.result.service.CareResultCorrectionProvider;
import com.eldercare.backend.care.internal.result.service.CareResultQueries;
import com.eldercare.backend.care.internal.result.service.CareResultReRecording;
import com.eldercare.backend.care.internal.result.service.CareResultValidation;
import com.eldercare.backend.care.internal.status.persistence.CareLockStore;
import com.eldercare.backend.care.internal.task.domain.CareTask;
import com.eldercare.backend.care.internal.task.domain.CareTaskData;
import com.eldercare.backend.care.internal.task.persistence.CareTaskStore;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** BR-71, Q-446, Q-468, FR-062 (014): các nhánh của callback đính chính kết quả chăm sóc. */
class CareResultCorrectionProviderBranchTest {
    private static final long ID = 31L;
    private static final long RESIDENT = 101L;
    private static final long FLOOR = 7L;
    private static final Instant PLANNED = Instant.parse("2026-11-04T08:00:00Z");
    private static final Instant RECORDED = Instant.parse("2026-11-05T01:00:00Z");

    private final CareResultStore results = mock(CareResultStore.class);
    private final CareTaskStore tasks = mock(CareTaskStore.class);
    private final CareLockStore locks = mock(CareLockStore.class);
    private final PermissionApi permissions = mock(PermissionApi.class);
    private final CareResultValidation validation = mock(CareResultValidation.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final CareResultQueries queries = mock(CareResultQueries.class);
    private final CurrentUser user = mock(CurrentUser.class);
    private final FieldVisibilityApi visibility = mock(FieldVisibilityApi.class);
    private final QualityCheckTaskVoids qualityVoids = mock(QualityCheckTaskVoids.class);
    private final CareResultReRecording reRecording = mock(CareResultReRecording.class);
    private final CareResultCorrectionProvider provider = new CareResultCorrectionProvider(
            results,
            tasks,
            locks,
            permissions,
            validation,
            events,
            queries,
            user,
            visibility,
            qualityVoids,
            reRecording);

    @BeforeEach
    void setUp() {
        writeTransaction();
        when(results.find(ID)).thenReturn(Optional.of(result(RESIDENT)));
    }

    @AfterEach
    void clear() {
        TransactionSynchronizationManager.clear();
    }

    private static void writeTransaction() {
        TransactionSynchronizationManager.setActualTransactionActive(true);
        TransactionSynchronizationManager.setCurrentTransactionReadOnly(false);
        TransactionSynchronizationManager.setCurrentTransactionIsolationLevel(Isolation.READ_COMMITTED.value());
    }

    private static CareResult result(Long residentId) {
        return new CareResult(
                ID, residentId, "PERFORMED", Map.of("k", "v"), PLANNED, PLANNED, null, 77L, false, false, "ROLE", null);
    }

    private static CareTaskData data(String resultType, boolean billable) {
        return new CareTaskData(1, "Loại", "Nội dung", resultType, billable, null, Set.of(), null, null, true);
    }

    private CareTask task(TaskStatus status, String resultType, boolean billable, Long residentId) {
        var task = new CareTask(
                ID,
                residentId,
                null,
                null,
                1L,
                null,
                null,
                null,
                null,
                5L,
                FLOOR,
                PLANNED,
                PLANNED,
                PLANNED.plusSeconds(1800),
                Importance.NORMAL,
                null,
                null,
                status,
                data(resultType, billable),
                1L,
                PLANNED,
                0,
                false,
                null);
        when(tasks.get(ID, false)).thenReturn(task);
        when(tasks.get(ID, true)).thenReturn(task);
        return task;
    }

    private static CorrectionView correction(CorrectionType type, CreationMethod method, Object content) {
        return new CorrectionView(9, "M04.CARE_RESULT", ID, 1, type, content, "Đối chiếu", 2, method, null, RECORDED);
    }

    private <T> List<T> published(Class<T> type) {
        var captor = ArgumentCaptor.forClass(Object.class);
        verify(events, atLeast(0)).publishEvent(captor.capture());
        return captor.getAllValues().stream()
                .filter(type::isInstance)
                .map(type::cast)
                .toList();
    }

    // ---- đọc -------------------------------------------------------------------------------------------------------

    @Test
    void basicReads_returnTheTypeTheRecorderTheFloorAndTheResident() {
        task(TaskStatus.COMPLETED, "PERFORMED", false, RESIDENT);

        assertThat(provider.recordType()).isEqualTo("M04.CARE_RESULT");
        assertThat(provider.originalRecorder(ID)).isEqualTo(77L);
        assertThat(provider.floorArea(ID)).contains(FLOOR);
        assertThat(provider.residentId(ID)).contains(RESIDENT);
    }

    @Test
    void basicReads_anUnknownResultIsNotFoundAndATaskWithoutAResidentHasNoResidentId() {
        when(results.find(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> provider.originalRecorder(99L)).isInstanceOf(NotFoundException.class);

        when(results.find(ID)).thenReturn(Optional.of(result(null)));
        assertThat(provider.residentId(ID)).isEmpty();
    }

    @Test
    void isConfirmed_isTrueOnlyForACompletedTaskThatHasAResult() {
        when(results.find(5L)).thenReturn(Optional.empty());
        assertThat(provider.isConfirmed(5L)).isFalse();

        task(TaskStatus.COMPLETED, "PERFORMED", false, RESIDENT);
        assertThat(provider.isConfirmed(ID)).isTrue();
        task(TaskStatus.COMPLETED_LATE, "PERFORMED", false, RESIDENT);
        assertThat(provider.isConfirmed(ID)).isTrue();
        task(TaskStatus.DUE, "PERFORMED", false, RESIDENT);
        assertThat(provider.isConfirmed(ID)).isFalse();
    }

    @Test
    void originalContent_needsFullVisibilityAndAStoredResult() {
        task(TaskStatus.COMPLETED, "PERFORMED", false, RESIDENT);
        when(visibility.canView(eq(user), eq(InfoGroup.HEALTH), any())).thenReturn(Visibility.FULL);
        when(queries.original(any(), eq(ID))).thenReturn(Optional.of(result(RESIDENT)));

        assertThat(provider.originalContent(ID)).isEqualTo(Map.of("k", "v"));

        when(queries.original(any(), eq(ID))).thenReturn(Optional.empty());
        assertThatThrownBy(() -> provider.originalContent(ID)).isInstanceOf(NotFoundException.class);

        when(visibility.canView(eq(user), eq(InfoGroup.HEALTH), any())).thenReturn(Visibility.PRESENCE_ONLY);
        assertThatThrownBy(() -> provider.originalContent(ID)).isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void canRecord_followsTheTaskConfirmPermission() {
        var key = new PermissionKey(Function.TASK_CHECKLIST, Operation.CONFIRM);
        when(permissions.permissions(user)).thenReturn(Set.of(key));
        assertThat(provider.canRecord(user)).isTrue();

        when(permissions.permissions(user)).thenReturn(Set.of());
        assertThat(provider.canRecord(user)).isFalse();
    }

    // ---- allows ----------------------------------------------------------------------------------------------------

    @Test
    void allows_needsAWriteTransactionWithReadCommittedIsolation() {
        task(TaskStatus.COMPLETED, "PERFORMED", false, RESIDENT);

        TransactionSynchronizationManager.clear();
        assertThatThrownBy(() -> provider.allows(user, CreationMethod.B, ID)).isInstanceOf(BusinessException.class);

        writeTransaction();
        TransactionSynchronizationManager.setCurrentTransactionReadOnly(true);
        assertThatThrownBy(() -> provider.allows(user, CreationMethod.B, ID)).isInstanceOf(BusinessException.class);

        writeTransaction();
        TransactionSynchronizationManager.setCurrentTransactionIsolationLevel(Isolation.REPEATABLE_READ.value());
        assertThatThrownBy(() -> provider.allows(user, CreationMethod.B, ID)).isInstanceOf(BusinessException.class);
    }

    @Test
    void allows_methodCAndMeasuredValuesAreNeverAllowedHere() {
        task(TaskStatus.COMPLETED, "PERFORMED", false, RESIDENT);
        assertThat(provider.allows(user, CreationMethod.C, ID)).isFalse();

        task(TaskStatus.COMPLETED, "MEASURED_VALUE", false, RESIDENT);
        assertThat(provider.allows(user, CreationMethod.B, ID)).isFalse();
    }

    @Test
    void allows_theRecorderCorrectingHimselfNeedsTheShiftStillOngoing() {
        var task = task(TaskStatus.COMPLETED, "PERFORMED", false, RESIDENT);
        when(permissions.hasPermission(eq(user), any(), any()))
                .thenReturn(PermissionResult.allowed(PermissionBasis.ROLE));

        when(reRecording.shiftOngoing(task)).thenReturn(false);
        assertThat(provider.allows(user, CreationMethod.A, ID)).isFalse();

        when(reRecording.shiftOngoing(task)).thenReturn(true);
        assertThat(provider.allows(user, CreationMethod.A, ID)).isTrue();
    }

    @Test
    void allows_theCorrectionNeedsTheConfirmPermissionOnTheTask() {
        task(TaskStatus.COMPLETED, "PERFORMED", false, RESIDENT);
        when(permissions.hasPermission(eq(user), any(), any())).thenReturn(PermissionResult.denied(FailedLayer.ROLE));
        assertThat(provider.allows(user, CreationMethod.B, ID)).isFalse();

        when(permissions.hasPermission(eq(user), any(), any()))
                .thenReturn(PermissionResult.allowed(PermissionBasis.ROLE));
        assertThat(provider.allows(user, CreationMethod.B, ID)).isTrue();
    }

    @Test
    void allows_aBillableResultWithoutAKnownUnitIsUnavailable() {
        task(TaskStatus.COMPLETED, "FREE_TEXT", true, RESIDENT);
        when(permissions.hasPermission(eq(user), any(), any()))
                .thenReturn(PermissionResult.allowed(PermissionBasis.ROLE));

        assertThatThrownBy(() -> provider.allows(user, CreationMethod.B, ID)).isInstanceOf(BusinessException.class);

        task(TaskStatus.COMPLETED, "ITEM_QUANTITY", true, RESIDENT);
        assertThat(provider.allows(user, CreationMethod.B, ID)).isTrue();
    }

    @Test
    void allows_locksTheResidentOnlyWhenTheResultHasOne() {
        task(TaskStatus.COMPLETED, "PERFORMED", false, RESIDENT);
        provider.allows(user, CreationMethod.C, ID);
        verify(locks).lock(List.of(RESIDENT));

        when(results.find(ID)).thenReturn(Optional.of(result(null)));
        provider.allows(user, CreationMethod.C, ID);
        verify(locks, atLeast(1)).lock(any());
    }

    // ---- kiểm nội dung
    // ------------------------------------------------------------------------------------------------

    @Test
    void validateContent_acceptsOnlyTheValueFieldsWithTheRightTypes() {
        var json = new HashMap<String, Object>();
        json.put("a", 1);
        var full = new HashMap<String, Object>();
        full.put("numericValue", 2.5);
        full.put("codeValue", "GOOD");
        full.put("jsonValue", json);
        full.put("upperLimitConfirmed", true);
        full.put("note", "ghi chú");
        provider.validateContent(full);
        provider.validateContent(Map.of());
        var withNulls = new HashMap<String, Object>();
        withNulls.put("numericValue", null);
        withNulls.put("jsonValue", null);
        withNulls.put("codeValue", null);
        withNulls.put("note", null);
        provider.validateContent(withNulls);
    }

    @Test
    void validateContent_rejectsAnythingElse() {
        for (Object bad : new Object[] {
            "text",
            Map.of("performedAt", "x"),
            Map.of("numericValue", "7"),
            Map.of("numericValue", Double.NaN),
            Map.of("codeValue", 5),
            Map.of("note", 5),
            Map.of("upperLimitConfirmed", "yes"),
            Map.of("jsonValue", "text"),
            Map.of("jsonValue", Map.of(1, "x")),
        }) {
            assertThatThrownBy(() -> provider.validateContent(bad)).isInstanceOf(InvalidValueException.class);
        }
        var nullFlag = new HashMap<String, Object>();
        nullFlag.put("upperLimitConfirmed", null);
        assertThatThrownBy(() -> provider.validateContent(nullFlag)).isInstanceOf(InvalidValueException.class);
    }

    // ---- afterCorrection
    // ----------------------------------------------------------------------------------------------

    @Test
    void afterCorrection_methodCMeasuredValuesAndUnsafeIsolationAreRefused() {
        task(TaskStatus.COMPLETED, "PERFORMED", false, RESIDENT);
        assertThatThrownBy(() -> provider.afterCorrection(correction(CorrectionType.VOID, CreationMethod.C, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("cách A hoặc B");

        task(TaskStatus.COMPLETED, "MEASURED_VALUE", false, RESIDENT);
        assertThatThrownBy(() -> provider.afterCorrection(correction(CorrectionType.VOID, CreationMethod.B, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("007");

        task(TaskStatus.COMPLETED, "PERFORMED", false, RESIDENT);
        TransactionSynchronizationManager.setCurrentTransactionIsolationLevel(Isolation.REPEATABLE_READ.value());
        assertThatThrownBy(() -> provider.afterCorrection(correction(CorrectionType.VOID, CreationMethod.B, null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void afterCorrection_aBillableResultWithoutAKnownUnitIsUnavailable() {
        task(TaskStatus.COMPLETED, "FREE_TEXT", true, RESIDENT);

        assertThatThrownBy(() -> provider.afterCorrection(correction(CorrectionType.VOID, CreationMethod.B, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("đơn vị tính phí");
    }

    @Test
    void afterCorrection_voidingABillableResultPublishesANullQuantityAndVoidsQualityChecks() {
        task(TaskStatus.COMPLETED, "PERFORMED", true, RESIDENT);

        provider.afterCorrection(correction(CorrectionType.VOID, CreationMethod.B, null));

        assertThat(published(BillableCareResultCorrected.class)).singleElement().satisfies(event -> {
            assertThat(event.correctionType()).isEqualTo("VOID");
            assertThat(event.newQuantity()).isNull();
            assertThat(event.context().milestone()).isEqualTo("BILLABLE_CORRECTION:9");
        });
        verify(qualityVoids).resultVoided(ID);
        verify(validation, never()).validate(any(), any());
    }

    @Test
    void afterCorrection_voidingASleepResultOfAResidentPublishesTheVoidedEvent() {
        task(TaskStatus.COMPLETED, "SLEEP", false, RESIDENT);

        provider.afterCorrection(correction(CorrectionType.VOID, CreationMethod.A, null));

        assertThat(published(SleepResultVoided.class)).singleElement().satisfies(event -> {
            assertThat(event.residentId()).isEqualTo(RESIDENT);
            assertThat(event.context().milestone()).isEqualTo("CORRECTION:9");
        });
        assertThat(published(BillableCareResultCorrected.class)).isEmpty();
    }

    @Test
    void afterCorrection_voidingAPlainResultOrASleepResultWithoutAResidentPublishesNothing() {
        task(TaskStatus.COMPLETED, "PERFORMED", false, RESIDENT);
        provider.afterCorrection(correction(CorrectionType.VOID, CreationMethod.B, null));
        task(TaskStatus.COMPLETED, "SLEEP", false, null);
        provider.afterCorrection(correction(CorrectionType.VOID, CreationMethod.B, null));

        assertThat(published(SleepResultVoided.class)).isEmpty();
        verify(qualityVoids, atLeast(2)).resultVoided(ID);
    }

    @Test
    void afterCorrection_amendingABillableResultPublishesTheNewQuantity() {
        task(TaskStatus.COMPLETED, "ITEM_QUANTITY", true, RESIDENT);

        provider.afterCorrection(correction(CorrectionType.AMEND_CONTENT, CreationMethod.B, Map.of("numericValue", 3)));

        verify(validation).validate(any(), any(CareResultInput.class));
        assertThat(published(BillableCareResultCorrected.class)).singleElement().satisfies(event -> {
            assertThat(event.correctionType()).isEqualTo("AMEND_CONTENT");
            assertThat(event.newQuantity()).isEqualByComparingTo(new BigDecimal("3"));
        });
        verify(qualityVoids, never()).resultVoided(anyLong());
    }

    @Test
    void afterCorrection_amendingAPerformedResultCountsOnce() {
        task(TaskStatus.COMPLETED, "PERFORMED", true, RESIDENT);

        provider.afterCorrection(correction(CorrectionType.AMEND_CONTENT, CreationMethod.B, Map.of("note", "ok")));

        assertThat(published(BillableCareResultCorrected.class))
                .singleElement()
                .satisfies(event -> assertThat(event.newQuantity()).isEqualByComparingTo(BigDecimal.ONE));
    }

    @Test
    void afterCorrection_amendingASleepResultPublishesTheRecordedEventWithTheValueGroup() {
        task(TaskStatus.COMPLETED, "SLEEP", false, RESIDENT);
        when(validation.catalogGroup("SLEEP_QUALITY", "GOOD")).thenReturn("GOOD_GROUP");

        provider.afterCorrection(
                correction(CorrectionType.AMEND_CONTENT, CreationMethod.B, Map.of("codeValue", "GOOD")));

        assertThat(published(SleepResultRecorded.class)).singleElement().satisfies(event -> {
            assertThat(event.valueGroup()).isEqualTo("GOOD_GROUP");
            assertThat(event.residentId()).isEqualTo(RESIDENT);
            assertThat(event.context().milestone()).isEqualTo("CORRECTION:9");
        });
        assertThat(published(BillableCareResultCorrected.class)).isEmpty();
    }

    @Test
    void afterCorrection_amendingAPlainResultOrASleepResultWithoutAResidentPublishesNothing() {
        task(TaskStatus.COMPLETED, "PERFORMED", false, RESIDENT);
        provider.afterCorrection(correction(CorrectionType.AMEND_CONTENT, CreationMethod.B, Map.of("note", "x")));
        task(TaskStatus.COMPLETED, "SLEEP", false, null);
        provider.afterCorrection(correction(CorrectionType.AMEND_CONTENT, CreationMethod.B, Map.of("note", "x")));

        assertThat(published(SleepResultRecorded.class)).isEmpty();
        assertThat(published(BillableCareResultCorrected.class)).isEmpty();
        verify(validation, atLeast(2)).validate(any(), any());
    }
}
