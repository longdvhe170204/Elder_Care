package com.eldercare.backend.care;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.administration.parameter.api.dto.ParameterValue;
import com.eldercare.backend.care.api.dto.Importance;
import com.eldercare.backend.care.api.dto.TaskStatus;
import com.eldercare.backend.care.api.spi.ShiftStaffPort.ShiftView;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.care.internal.status.persistence.CareLockStore;
import com.eldercare.backend.care.internal.task.domain.CareTask;
import com.eldercare.backend.care.internal.task.persistence.CareTaskStore;
import com.eldercare.backend.care.internal.task.service.CareTaskClockProcessor;
import com.eldercare.backend.care.internal.task.service.CareTaskNotices;
import com.eldercare.backend.care.internal.task.service.CareTaskService;
import com.eldercare.backend.resident.api.ResidentApi;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** FR-044, 007 FR-039b, Q-453, Q-476: các nhánh chuyển trạng thái theo giờ của công việc chăm sóc. */
class CareTaskClockProcessorBranchTest {
    private static final Instant NOW = Instant.parse("2026-11-04T08:00:00Z");
    private static final Instant FROM = NOW.minusSeconds(1800);
    private static final Instant TO = NOW.plusSeconds(1800);
    private static final Instant SHIFT_END = NOW.plusSeconds(7200);
    private static final long ID = 31L;
    private static final long RESIDENT = 101L;
    private static final long SHIFT = 5L;

    private final CareTaskStore tasks = mock(CareTaskStore.class);
    private final CareTaskService commands = mock(CareTaskService.class);
    private final CareTaskNotices notices = mock(CareTaskNotices.class);
    private final ResidentApi residents = mock(ResidentApi.class);
    private final ParameterApi parameters = mock(ParameterApi.class);
    private final CareLockStore locks = mock(CareLockStore.class);
    private final CareCatalogStore catalogs = mock(CareCatalogStore.class);
    private final CareTaskClockProcessor processor =
            new CareTaskClockProcessor(tasks, commands, notices, residents, parameters, locks, catalogs);

    @BeforeEach
    void setUp() {
        when(commands.shift(SHIFT)).thenReturn(new ShiftView(SHIFT, 7L, NOW.minusSeconds(3600), SHIFT_END, true));
        var escalation = mock(ParameterValue.class);
        when(escalation.asDuration()).thenReturn(Duration.ofMinutes(60));
        when(parameters.read(ParameterCode.CFG_M04_12)).thenReturn(escalation);
        when(tasks.transition(any(), any(), any(), any(), any())).thenAnswer(call -> {
            CareTask t = call.getArgument(0);
            return task(t.id(), call.getArgument(1), t.importance(), t.residentId(), t.windowFrom(), t.windowTo());
        });
    }

    private static CareTask task(
            long id, TaskStatus status, Importance importance, Long residentId, Instant from, Instant to) {
        return new CareTask(
                id,
                residentId,
                null,
                null,
                1L,
                null,
                null,
                null,
                null,
                SHIFT,
                7L,
                from,
                from,
                to,
                importance,
                null,
                null,
                status,
                null,
                1L,
                NOW,
                0,
                false,
                null);
    }

    private CareTask given(TaskStatus status, Importance importance, Instant from, Instant to) {
        var task = task(ID, status, importance, RESIDENT, from, to);
        when(commands.locked(ID)).thenReturn(task);
        return task;
    }

    // ---- bỏ qua ---------------------------------------------------------------------------------------------------

    @Test
    void advance_aResidentInAFinalStatusIsLeftAlone() {
        given(TaskStatus.NOT_YET_DUE, Importance.NORMAL, FROM, TO);
        when(residents.isFinalStatus(RESIDENT)).thenReturn(true);

        assertThat(processor.advance(ID, NOW)).isZero();

        verify(tasks, never()).transition(any(), any(), any(), any(), any());
    }

    @Test
    void advance_aTaskThatIsFinishedOrDraftIsLeftAlone() {
        for (var status : List.of(TaskStatus.DRAFT, TaskStatus.COMPLETED, TaskStatus.CANCELLED)) {
            given(status, Importance.NORMAL, FROM, TO);

            assertThat(processor.advance(ID, NOW)).isZero();
        }

        verify(tasks, never()).transition(any(), any(), any(), any(), any());
        verify(commands, never()).shift(anyLong());
    }

    @Test
    void advance_aTaskWithoutAResidentSkipsTheFinalStatusCheck() {
        when(commands.locked(ID)).thenReturn(task(ID, TaskStatus.NOT_YET_DUE, Importance.NORMAL, null, FROM, TO));

        assertThat(processor.advance(ID, NOW)).isEqualTo(1);

        verify(residents, never()).isFinalStatus(anyLong());
    }

    // ---- chuyển trạng thái theo cửa sổ giờ
    // ---------------------------------------------------------------------------

    @Test
    void advance_beforeTheWindowOpensNothingChanges() {
        given(TaskStatus.NOT_YET_DUE, Importance.NORMAL, NOW.plusSeconds(60), TO);

        assertThat(processor.advance(ID, NOW)).isZero();

        verify(tasks, never()).transition(any(), any(), any(), any(), any());
    }

    @Test
    void advance_whenTheWindowOpensTheTaskBecomesDueAndNobodyIsReminded() {
        var before = given(TaskStatus.NOT_YET_DUE, Importance.NORMAL, FROM, TO);

        assertThat(processor.advance(ID, NOW)).isEqualTo(1);

        verify(tasks).transition(before, TaskStatus.DUE, NOW, null, null);
        verify(commands).record(eq(before), any(), eq("TIME_CHANGED"), eq(null), eq(true));
        verify(notices, never()).overdue(any(), any());
    }

    @Test
    void advance_theWindowOpeningInstantAlreadyCountsAsDue() {
        given(TaskStatus.NOT_YET_DUE, Importance.NORMAL, NOW, TO);

        assertThat(processor.advance(ID, NOW)).isEqualTo(1);
    }

    @Test
    void advance_afterTheWindowClosesTheTaskBecomesOverdueAndIsReminded() {
        for (var status : List.of(TaskStatus.NOT_YET_DUE, TaskStatus.DUE)) {
            given(status, Importance.NORMAL, FROM, NOW.minusSeconds(60));

            assertThat(processor.advance(ID, NOW)).isEqualTo(1);
        }

        var captor = ArgumentCaptor.forClass(CareTask.class);
        verify(notices, times(2)).overdue(captor.capture(), eq(NOW));
        assertThat(captor.getAllValues()).allMatch(t -> t.status() == TaskStatus.OVERDUE);
    }

    @Test
    void advance_aTaskAlreadyDueInsideItsWindowIsNotChangedAgain() {
        given(TaskStatus.DUE, Importance.NORMAL, FROM, TO);

        assertThat(processor.advance(ID, NOW)).isZero();

        verify(tasks, never()).transition(any(), any(), any(), any(), any());
    }

    // ---- nhắc cấp trên khi việc thường quá hạn lâu
    // --------------------------------------------------------------------

    @Test
    void advance_anOverdueNormalTaskEscalatesOnlyAfterTheConfiguredTime() {
        var task = given(TaskStatus.OVERDUE, Importance.NORMAL, FROM, NOW.minusSeconds(600));

        when(tasks.overdueAt(ID)).thenReturn(null);
        processor.advance(ID, NOW);
        when(tasks.overdueAt(ID)).thenReturn(NOW.minusSeconds(3599));
        processor.advance(ID, NOW);
        verify(notices, never()).escalateNormal(any(), any());

        when(tasks.overdueAt(ID)).thenReturn(NOW.minusSeconds(3600));
        assertThat(processor.advance(ID, NOW)).isZero();

        verify(notices).escalateNormal(task, NOW);
    }

    @Test
    void advance_anOverdueImportantOrMandatoryTaskIsNotEscalatedHere() {
        given(TaskStatus.OVERDUE, Importance.IMPORTANT, FROM, NOW.minusSeconds(600));
        when(tasks.overdueAt(ID)).thenReturn(NOW.minusSeconds(7200));
        processor.advance(ID, NOW);
        given(TaskStatus.OVERDUE, Importance.MANDATORY, FROM, NOW.minusSeconds(600));
        processor.advance(ID, NOW);

        verify(notices, never()).escalateNormal(any(), any());
    }

    // ---- hết ca
    // ----------------------------------------------------------------------------------------------------------

    @Test
    void advance_anOverdueTaskWhenTheShiftEndsReportsAMissedMeasurement() {
        var task = given(TaskStatus.OVERDUE, Importance.IMPORTANT, FROM, NOW.minusSeconds(600));

        processor.advance(ID, SHIFT_END);
        verify(notices).measurementMissed(task, SHIFT_END, "OVERDUE_AT_SHIFT_END");
    }

    @Test
    void advance_beforeTheShiftEndsOrWhenNotOverdueNoMissedMeasurementIsReported() {
        given(TaskStatus.OVERDUE, Importance.IMPORTANT, FROM, NOW.minusSeconds(600));
        processor.advance(ID, SHIFT_END.minusSeconds(1));
        given(TaskStatus.DUE, Importance.IMPORTANT, FROM, SHIFT_END.plusSeconds(600));
        processor.advance(ID, SHIFT_END);

        verify(notices, never()).measurementMissed(any(), any(), any());
    }

    // ---- lô
    // -----------------------------------------------------------------------------------------------------------------

    @Test
    void advanceBatch_locksTheResidentsThenProcessesInOrderAndRemindsOnceForTheBatch() {
        var late = task(40L, TaskStatus.DUE, Importance.NORMAL, RESIDENT, FROM, NOW.minusSeconds(60));
        var withoutResident = task(30L, TaskStatus.NOT_YET_DUE, Importance.NORMAL, null, FROM, TO);
        when(tasks.get(40L, false)).thenReturn(late);
        when(tasks.get(30L, false)).thenReturn(withoutResident);
        when(commands.locked(40L)).thenReturn(late);
        when(commands.locked(30L)).thenReturn(withoutResident);

        int changed = processor.advanceBatch(List.of(40L, 30L), NOW);

        assertThat(changed).isEqualTo(2);
        verify(locks).lock(List.of(RESIDENT));
        var reminded = ArgumentCaptor.forClass(List.class);
        verify(notices).overdueBatch(reminded.capture(), eq(NOW));
        assertThat(reminded.getValue()).hasSize(1);
        verify(notices, never()).overdue(any(), any());
    }
}
