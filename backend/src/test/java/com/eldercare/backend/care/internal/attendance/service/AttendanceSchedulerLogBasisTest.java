package com.eldercare.backend.care.internal.attendance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.shared.api.dto.EntityRef;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.care.internal.attendance.domain.AttendanceData;
import com.eldercare.backend.care.internal.attendance.persistence.AttendanceStore;
import com.eldercare.backend.care.internal.task.persistence.CareTaskStore;
import com.eldercare.backend.care.internal.task.service.CareTaskService;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;

/**
 * Chạy thử BF-10 (2026-12-01): việc đầu ngày của Bộ lập lịch (DAY_CARE_DAY_START, FR-012) tạo điểm danh bán trú rồi ghi
 * nhật ký không kèm căn cứ, nhật ký từ chối (FR-045) và lần chạy lúc khởi động làm backend dừng. Ghi do Bộ lập lịch phải
 * kèm căn cứ.
 */
class AttendanceSchedulerLogBasisTest {

    @SuppressWarnings("unchecked")
    @Test
    void FR_012_schedulerLogCarriesBasis() {
        CurrentUser scheduler = mock(CurrentUser.class);
        when(scheduler.isScheduler()).thenReturn(true);
        AuditLogApi audit = mock(AuditLogApi.class);
        AttendanceService service = new AttendanceService(
                mock(AttendanceStore.class),
                mock(AttendanceSources.class),
                mock(com.eldercare.backend.care.internal.status.persistence.CareLockStore.class),
                scheduler,
                mock(PermissionApi.class),
                mock(BusinessTime.class),
                mock(ObjectProvider.class),
                audit,
                mock(ApplicationEventPublisher.class),
                mock(CareTaskStore.class),
                mock(CareTaskService.class));
        Instant at = Instant.parse("2026-12-01T00:00:00Z");
        AttendanceData data = new AttendanceData(
                9001L,
                LocalTime.of(7, 30),
                LocalTime.of(16, 30),
                LocalTime.of(16, 30),
                null,
                null,
                null,
                null,
                null,
                null,
                false,
                null,
                null);
        SimpleRecord<AttendanceData> row = new SimpleRecord<>(
                5L,
                9031L,
                new EntityRef("M01.RESIDENT", 9031L),
                "NOT_ARRIVED",
                data,
                LocalDate.of(2026, 12, 1),
                null,
                "M04.DAY_CARE_ATTENDANCE:9031:2026-12-01",
                null,
                at,
                0L,
                0);

        service.log(null, row, "CALENDAR_DETERMINED", at);

        ArgumentCaptor<AuditLogEntry> entry = ArgumentCaptor.forClass(AuditLogEntry.class);
        verify(audit).write(entry.capture());
        assertThat(entry.getValue().basis()).isNotNull();
        assertThat(entry.getValue().basis().ruleCode()).isEqualTo("FR-012");
        assertThat(entry.getValue().basis().sourceRecordId()).isEqualTo(5L);
    }
}
