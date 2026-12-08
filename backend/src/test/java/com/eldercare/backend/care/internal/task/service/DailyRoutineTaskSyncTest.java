package com.eldercare.backend.care.internal.task.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.spi.BedAllocationApi;
import com.eldercare.backend.administration.shared.api.dto.CatalogItem;
import com.eldercare.backend.care.api.spi.TaskSourcePort.SourceType;
import com.eldercare.backend.care.internal.careplan.service.CarePlanQueries;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineAttributes;
import com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineAttributes.Version;
import com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineChanged;
import com.eldercare.backend.care.internal.dailyschedule.domain.DailyRoutineKinds;
import com.eldercare.backend.care.internal.dailyschedule.service.DailyRoutineTaskSource;
import com.eldercare.backend.care.internal.task.domain.CareTask;
import com.eldercare.backend.care.internal.task.persistence.CareTaskStore;
import com.eldercare.backend.common.data.CatalogStatus;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.ResidentApi;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/** FR-056: mốc chỉ hiện trên lịch chung không đồng bộ công việc; bỏ loại công việc vẫn phải xử lý việc đã lập. */
class DailyRoutineTaskSyncTest {
    private static final long ROUTINE = 12;
    private static final LocalDate DAY = LocalDate.of(2035, 5, 2);
    private final CareTaskService commands = mock(CareTaskService.class);
    private final CareTaskStore tasks = mock(CareTaskStore.class);
    private final CareCatalogStore catalogs = mock(CareCatalogStore.class);
    private final BusinessTime time = new BusinessTime(
            Clock.fixed(DAY.atTime(8, 0).atZone(BusinessTime.ZONE).toInstant(), BusinessTime.ZONE));
    private final DailyRoutineTaskSync sync = new DailyRoutineTaskSync(
            commands,
            mock(CareTaskValidator.class),
            tasks,
            mock(CareTaskNotices.class),
            mock(CarePlanQueries.class),
            catalogs,
            mock(DailyRoutineTaskSource.class),
            mock(ResidentApi.class),
            mock(BedAllocationApi.class),
            mock(ApplicationEventPublisher.class),
            mock(CurrentUser.class),
            time);

    private void routine(Version... versions) {
        when(catalogs.require(DailyRoutineKinds.DAILY_ROUTINES, ROUTINE))
                .thenReturn(new CatalogItem<>(
                        ROUTINE,
                        null,
                        "Lịch chung",
                        null,
                        0,
                        CatalogStatus.ACTIVE,
                        new DailyRoutineAttributes(List.of(versions)),
                        null,
                        null,
                        1));
    }

    @Test
    void FR_056_calendarOnlyDoesNotReadSentShifts() {
        routine(new Version(DAY, "Lịch chung", LocalTime.NOON, true));
        when(tasks.forSource(SourceType.DAILY_ROUTINE, ROUTINE)).thenReturn(List.of());

        sync.on(new DailyRoutineChanged(ROUTINE, DAY));

        verify(tasks, never()).sentShifts(any(), any());
        verifyNoInteractions(commands);
    }

    @Test
    void FR_056_previousTaskTypeOrExistingTasksStillSynchronize() {
        // Bản hiện tại bỏ loại công việc nhưng phiên bản trước vẫn có: phải xét việc cũ.
        routine(
                new Version(DAY.minusDays(1), "Việc cũ", LocalTime.NOON, true, 9L),
                new Version(DAY, "Lịch chung", LocalTime.NOON, true));
        when(tasks.sentShifts(any(), any())).thenReturn(List.of());
        sync.on(new DailyRoutineChanged(ROUTINE, DAY));
        verify(tasks).sentShifts(any(), any());

        // Sửa nhiều lần cùng ngày có thể thay phiên bản đã sinh việc: dữ liệu việc vẫn cần được xử lý.
        clearInvocations(tasks);
        routine(new Version(DAY, "Lịch chung", LocalTime.NOON, true));
        when(tasks.forSource(SourceType.DAILY_ROUTINE, ROUTINE)).thenReturn(List.of(mock(CareTask.class)));
        sync.on(new DailyRoutineChanged(ROUTINE, DAY));
        verify(tasks).sentShifts(any(), any());
    }
}
