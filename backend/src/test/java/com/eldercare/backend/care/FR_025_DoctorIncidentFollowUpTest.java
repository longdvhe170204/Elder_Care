package com.eldercare.backend.care;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.spi.BedAllocationApi;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.shared.api.StatusHistoryApi;
import com.eldercare.backend.care.api.spi.TaskSourcePort.SourceType;
import com.eldercare.backend.care.internal.status.persistence.CareLockStore;
import com.eldercare.backend.care.internal.task.domain.CareTaskDraft;
import com.eldercare.backend.care.internal.task.persistence.CareTaskStore;
import com.eldercare.backend.care.internal.task.service.CareTaskNotices;
import com.eldercare.backend.care.internal.task.service.CareTaskService;
import com.eldercare.backend.care.internal.task.service.CareTaskValidator;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.time.BusinessTime;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** Q-463 (sửa 2026-12-10): Bác sĩ giao việc tiếp theo của sự cố; chỉ với căn cứ sự cố, vai trò khác dùng lệnh cũ. */
@SuppressWarnings("unchecked")
class FR_025_DoctorIncidentFollowUpTest {
    private final CurrentUser user = mock(CurrentUser.class);
    private final CareTaskService service = new CareTaskService(
            mock(CareTaskStore.class),
            mock(CareLockStore.class),
            mock(CareTaskValidator.class),
            mock(ObjectProvider.class),
            mock(ObjectProvider.class),
            user,
            mock(PermissionApi.class),
            mock(BusinessTime.class),
            mock(AuditLogApi.class),
            mock(StatusHistoryApi.class),
            mock(CareTaskNotices.class),
            mock(BedAllocationApi.class));
    private final Target target = new Target("M04.TASK", "0", 9109L, 9002L);

    @Test
    void doctorIncidentFollowUp_nonDoctorIsRefused() {
        when(user.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        var row = mock(CareTaskDraft.class);
        when(row.basisType()).thenReturn(SourceType.INCIDENT_FOLLOW_UP);
        assertThatThrownBy(() -> service.doctorIncidentFollowUp(target, row))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void doctorIncidentFollowUp_onlyIncidentBasis() {
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        var row = mock(CareTaskDraft.class);
        when(row.basisType()).thenReturn(SourceType.AD_HOC);
        assertThatThrownBy(() -> service.doctorIncidentFollowUp(target, row)).isInstanceOf(InvalidValueException.class);
    }
}
