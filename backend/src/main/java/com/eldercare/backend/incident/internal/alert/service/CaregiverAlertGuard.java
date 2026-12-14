package com.eldercare.backend.incident.internal.alert.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.ScopeApi;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.incident.api.spi.AlertStaffPort;
import com.eldercare.backend.incident.internal.alert.domain.AlertDetails;
import com.eldercare.backend.incident.internal.alert.domain.AlertRecord;
import com.eldercare.backend.incident.internal.alert.persistence.AlertStore;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * FR-036: Nhân viên chăm sóc chỉ thấy cảnh báo của người được phân công. Bảng quyền cho vai trò này Xem cảnh báo toàn
 * viện nên module cảnh báo thu hẹp ở đây: ngoài phạm vi trả 404 và không hiện trong danh sách. Cảnh báo từ nút SOS, nút
 * hỗ trợ, nút tại chỗ thì mọi người đang trực tầng đó thấy để chạy tới giúp. Hết ca thì không còn thấy.
 */
@Aspect
@Component
class CaregiverAlertGuard {
    private static final String SERVICES = "com.eldercare.backend.incident.internal.alert.service.";

    private final AlertStore alerts;
    private final ScopeApi scopes;
    private final BusinessTime time;
    private final Optional<AlertStaffPort> staff;

    CaregiverAlertGuard(
            AlertStore alerts, ScopeApi scopes, BusinessTime time, @Autowired(required = false) AlertStaffPort staff) {
        this.alerts = alerts;
        this.scopes = scopes;
        this.time = time;
        this.staff = Optional.ofNullable(staff);
    }

    /** Xem chi tiết, đóng, ghi theo dõi, gắn người cao tuổi, "Tôi đến giúp": tham số đầu là mã cảnh báo. */
    @Before("execution(* " + SERVICES + "AlertQueryService.detail(..))"
            + " || execution(public * " + SERVICES + "AlertHandlingService.close(..))"
            + " || execution(* " + SERVICES + "AlertHandlingService.recordFollowUp(..))"
            + " || execution(* " + SERVICES + "AlertHandlingService.attachResident(..))"
            + " || execution(* " + SERVICES + "EmergencyAssistService.joinHelp(..))")
    public void requireInReach(JoinPoint call) {
        var user = Arrays.stream(call.getArgs())
                .filter(CurrentUser.class::isInstance)
                .map(CurrentUser.class::cast)
                .findFirst()
                .orElseThrow();
        if (!narrowed(user)) return;
        var alert = alerts.findById((Long) call.getArgs()[0]);
        if (alert.isPresent() && !allows(alert.get(), user)) throw new NotFoundException();
    }

    @Around("execution(* " + SERVICES + "AlertQueryService.list(..))")
    public Object onlyReachable(ProceedingJoinPoint call) throws Throwable {
        var result = (List<?>) call.proceed();
        var user = (CurrentUser) call.getArgs()[call.getArgs().length - 1];
        if (!narrowed(user)) return result;
        return result.stream()
                .map(AlertDetails.class::cast)
                .filter(details -> allows(details.alert(), user))
                .toList();
    }

    boolean allows(AlertRecord alert, CurrentUser user) {
        if (!narrowed(user)) return true;
        if (Long.valueOf(user.accountId()).equals(alert.requesterId())) return true;
        var target = new Target(
                AlertNotices.SOURCE_TYPE, Long.toString(alert.id()), alert.residentId(), alert.floorAreaId());
        if (scopes.inScope(user, target)) return true;
        if (!AlertHandlingService.PRESSED_TYPES.contains(alert.type())) return false;
        var floor = user.staffId().flatMap(id -> staff.flatMap(port -> port.floorDuringShift(id, time.now())));
        return floor.isPresent()
                && (alert.floorAreaId() == null
                        || floor.get().equals(alert.floorAreaId())
                        || floor.equals(alerts.extraFloor(alert.id())));
    }

    private static boolean narrowed(CurrentUser user) {
        return AlertHandlingService.isCareOnly(user) && !user.roles().contains(Role.NURSING_HOME_MANAGER);
    }
}
