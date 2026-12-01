package com.eldercare.backend.care.internal.attendance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.care.internal.attendance.domain.AttendanceData;
import com.eldercare.backend.care.internal.attendance.persistence.AttendanceStore;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;

/**
 * FR-045: thay đổi do Bộ lập lịch làm phải có căn cứ. Áp dụng phụ lục đổi lịch đến chạy ở Bộ lập lịch và làm điểm danh
 * bán trú tạo dòng mới (CALENDAR_DETERMINED); nhật ký của dòng đó không có căn cứ nên {@code AuditLogService} ném lỗi và
 * cả lần áp dụng bị hoàn tác (yêu cầu kẹt ở Đã duyệt).
 */
class AttendanceAuditBasisTest {

    private final CurrentUser user = mock(CurrentUser.class);
    private final AuditLogApi audit = mock(AuditLogApi.class);

    @SuppressWarnings("unchecked")
    private AttendanceService service() {
        return new AttendanceService(
                mock(AttendanceStore.class),
                null,
                null,
                user,
                null,
                null,
                mock(ObjectProvider.class),
                audit,
                mock(ApplicationEventPublisher.class),
                null,
                null);
    }

    @SuppressWarnings("unchecked")
    private SimpleRecord<AttendanceData> row() {
        SimpleRecord<AttendanceData> row = mock(SimpleRecord.class);
        when(row.id()).thenReturn(41L);
        when(row.residentId()).thenReturn(9L);
        when(row.status()).thenReturn("NOT_ARRIVED");
        when(row.content()).thenReturn(mock(AttendanceData.class));
        return row;
    }

    private AuditLogEntry logged() {
        ArgumentCaptor<AuditLogEntry> captor = ArgumentCaptor.forClass(AuditLogEntry.class);
        verify(audit).write(captor.capture());
        return captor.getValue();
    }

    @Test
    void scheduler_logEntryCarriesBasis_pointingAtTheAttendanceRow() {
        when(user.isScheduler()).thenReturn(true);

        service().log(null, row(), "CALENDAR_DETERMINED", Instant.parse("2026-12-01T00:15:00Z"));

        AuditLogEntry entry = logged();
        assertThat(entry.basis()).isNotNull();
        assertThat(entry.basis().sourceRecordId()).isEqualTo(41L);
    }

    @Test
    void person_logEntryKeepsNoBasis() {
        when(user.isScheduler()).thenReturn(false);

        service().log(null, row(), "CHECK_IN", Instant.parse("2026-12-01T01:00:00Z"));

        assertThat(logged().basis()).isNull();
        verify(audit).write(any(AuditLogEntry.class));
    }
}
