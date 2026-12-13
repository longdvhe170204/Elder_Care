package com.eldercare.backend.incident.internal.alert.service;

import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.incident.internal.alert.domain.AlertResidentAttaching;
import com.eldercare.backend.incident.internal.governance.service.MonitoringLock;
import com.eldercare.backend.resident.api.ResidentApi;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Kiểm người cao tuổi được chọn khi đóng cảnh báo chưa gắn ai, và khóa theo dõi của người đó. */
@Component
class AlertResidentAttachCheck {
    private final MonitoringLock monitoringLock;
    private final Optional<ResidentApi> residents;

    AlertResidentAttachCheck(MonitoringLock monitoringLock, @Autowired(required = false) ResidentApi residents) {
        this.monitoringLock = monitoringLock;
        this.residents = Optional.ofNullable(residents);
    }

    @EventListener
    void on(AlertResidentAttaching event) {
        // Không có hồ sơ thì status ném 404: không lưu mã người cao tuổi không tồn tại vào cảnh báo
        residents.ifPresent(api -> api.status(event.residentId()));
        if (residents.map(api -> api.isFinalStatus(event.residentId())).orElse(false)) {
            throw new BusinessException(HttpStatus.CONFLICT, "FINAL_STATE", "Người cao tuổi đã ở trạng thái cuối");
        }
        monitoringLock.lock(event.residentId());
    }
}
