package com.eldercare.backend.incident.internal.alert.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.incident.internal.alert.domain.AlertResidentAttaching;
import com.eldercare.backend.incident.internal.governance.service.MonitoringLock;
import com.eldercare.backend.resident.api.ResidentApi;
import org.junit.jupiter.api.Test;

/** Gắn người cao tuổi vào cảnh báo chưa gắn ai: người không có hồ sơ thì từ chối, không lưu mã lạ. */
class FR_029_AlertResidentAttachCheckTest {

    @Test
    void FR_029_unknownResidentIsRejected() {
        var residents = mock(ResidentApi.class);
        var lock = mock(MonitoringLock.class);
        when(residents.status(999999L)).thenThrow(new NotFoundException());

        assertThatThrownBy(
                        () -> new AlertResidentAttachCheck(lock, residents).on(new AlertResidentAttaching(1L, 999999L)))
                .isInstanceOf(NotFoundException.class);
        verifyNoInteractions(lock);
    }
}
