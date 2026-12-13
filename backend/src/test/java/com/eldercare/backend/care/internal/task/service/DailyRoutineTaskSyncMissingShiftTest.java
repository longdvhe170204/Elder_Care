package com.eldercare.backend.care.internal.task.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.shared.api.dto.CatalogItem;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineAttributes;
import com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineChanged;
import com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineKinds;
import com.eldercare.backend.care.internal.task.persistence.CareTaskStore;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Lưu mốc sinh hoạt không được hỏng vì một việc trỏ tới ca không còn tồn tại. */
class DailyRoutineTaskSyncMissingShiftTest {

    @Test
    void shiftThatNoLongerExistsIsSkipped() {
        var catalogs = mock(CareCatalogStore.class);
        var tasks = mock(CareTaskStore.class);
        var commands = mock(CareTaskService.class, RETURNS_DEEP_STUBS);
        var time = mock(BusinessTime.class);
        @SuppressWarnings("unchecked")
        CatalogItem<DailyRoutineAttributes> routine = mock(CatalogItem.class, RETURNS_DEEP_STUBS);
        var version = mock(DailyRoutineAttributes.Version.class);
        when(version.taskTypeId()).thenReturn(1L);
        when(routine.attributes()).thenReturn(new DailyRoutineAttributes(List.of(version)));
        when(catalogs.require(DailyRoutineKinds.DAILY_ROUTINES, 5L)).thenReturn(routine);
        var now = Instant.parse("2026-12-13T00:00:00Z");
        when(time.now()).thenReturn(now);
        when(time.today()).thenReturn(LocalDate.of(2026, 12, 13));
        when(time.startOfDay(any())).thenReturn(now);
        when(tasks.sentShifts(any(), any())).thenReturn(List.of(99L));
        when(commands.staff().shift(99L)).thenReturn(Optional.empty());
        var sync = new DailyRoutineTaskSync(
                commands, null, tasks, null, null, catalogs, null, null, null, null, null, time);

        assertThatCode(() -> sync.on(new DailyRoutineChanged(5L, LocalDate.of(2026, 12, 14))))
                .doesNotThrowAnyException();
    }
}
