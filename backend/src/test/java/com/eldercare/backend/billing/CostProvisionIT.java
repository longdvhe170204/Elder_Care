package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.admission.api.ResidencyDayApi;
import com.eldercare.backend.admission.api.dto.Attendance;
import com.eldercare.backend.admission.api.dto.DayCareSessionView;
import com.eldercare.backend.admission.api.dto.ResidencyDayView;
import com.eldercare.backend.billing.internal.export.service.CostAccountingExport;
import com.eldercare.backend.billing.internal.provision.service.*;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.resident.api.dto.IdentityView;
import com.eldercare.backend.support.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** T029/T036: dùng lại fixture 010, MySQL và lệnh thật. */
class CostProvisionIT extends CostWorkflowIT {
    @Autowired
    CostSummaries summaries;

    @Autowired
    CostForBalance balance;

    @Autowired
    CostAccountingExport exports;

    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    ResidencyDayApi residencyDays;

    /** NFR-DEF-019, 010 FR-039: file cho kế toán có tổng hợp ngày vắng trong kỳ, kể cả khi bảng chưa chốt. */
    @Test
    void FR_039_exportSummarisesAbsencesOfThePeriod() {
        var identity = mock(IdentityView.class);
        when(identity.profileCode()).thenReturn("NCT-VANG");
        when(identity.fullName()).thenReturn("Người Vắng");
        doReturn(identity).when(residentApi).identity(resident);
        var day = billedMonth.atDay(1);
        doReturn(List.of(
                        new ResidencyDayView(day, 1L, 1L, "ABSENT", 7L, false, false, false, false),
                        new ResidencyDayView(day.plusDays(1), 1L, 1L, "ABSENT", 7L, false, false, false, false),
                        new ResidencyDayView(day.plusDays(2), 1L, 1L, "PRESENT", null, false, false, false, false)))
                .when(residencyDays)
                .daysBetween(resident, billedMonth.atDay(1), billedMonth.atEndOfMonth());
        doReturn(List.of(new DayCareSessionView(day, 3L, Attendance.ABSENT_UNNOTIFIED, 50, false)))
                .when(residencyDays)
                .dayCareSessions(resident, billedMonth.atDay(1), billedMonth.atEndOfMonth());
        current.set(new TestUsers(jdbc, time).staff(Role.ACCOUNTANT).user());

        String file = new String(exports.export(period, "ALL", "CSV").bytes(), StandardCharsets.UTF_8);

        assertThat(file)
                .contains("Tổng hợp vắng mặt trong kỳ")
                .contains("\"NCT-VANG\",\"Người Vắng\",\"" + billedMonth + "\",\"2\",\"0\",\"1\"");
        assertThat(exports.export(period, "ALL", "XLSX").bytes()).isNotEmpty();
    }
}
