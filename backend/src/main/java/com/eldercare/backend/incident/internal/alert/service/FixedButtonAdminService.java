package com.eldercare.backend.incident.internal.alert.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.incident.internal.alert.domain.AlertActions;
import com.eldercare.backend.incident.internal.alert.persistence.FixedButtonStore;
import com.eldercare.backend.roombedallocation.api.LocationStructureApi;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Quản lý viện khai báo, bật, tắt nút khẩn cấp cố định. Khóa nút chỉ trả một lần lúc thêm, máy chủ chỉ lưu SHA-256. */
@Service
public class FixedButtonAdminService {
    private static final String ENTITY = "M05.FIXED_BUTTON";

    public record AlertButtonRoom(long id, String name) {}

    public record AlertButtonFloor(long id, String name, List<AlertButtonRoom> rooms) {}

    public record AlertButtonItem(
            long id, long floorAreaId, String floorName, Long roomId, String locationLabel, boolean active) {}

    public record AlertButtonOverview(List<AlertButtonItem> buttons, List<AlertButtonFloor> floors) {}

    public record AlertButtonAdded(long id, String key) {}

    private final FixedButtonStore store;
    private final AuditLogApi audit;
    private final Optional<LocationStructureApi> structure;
    private final SecureRandom random = new SecureRandom();

    public FixedButtonAdminService(
            FixedButtonStore store, AuditLogApi audit, @Autowired(required = false) LocationStructureApi structure) {
        this.store = store;
        this.audit = audit;
        this.structure = Optional.ofNullable(structure);
    }

    @Transactional(readOnly = true)
    public AlertButtonOverview overview(CurrentUser user) {
        requireManager(user);
        return new AlertButtonOverview(
                store.list().stream()
                        .map(row -> new AlertButtonItem(
                                row.id(),
                                row.floorAreaId(),
                                floorName(row.floorAreaId()),
                                row.roomId(),
                                row.locationLabel(),
                                row.active()))
                        .toList(),
                floors());
    }

    @Transactional
    public AlertButtonAdded add(CurrentUser user, long floorAreaId, Long roomId, String locationLabel) {
        requireManager(user);
        var floor = floors().stream()
                .filter(candidate -> candidate.id() == floorAreaId)
                .findFirst()
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_FLOOR", "Chọn một tầng đang hoạt động"));
        String label = checkedLabel(floor, roomId, locationLabel);
        var bytes = new byte[24];
        random.nextBytes(bytes);
        String key = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        long id = store.insert(FixedButtonService.sha256(key), floorAreaId, roomId, label);
        audit.write(AuditLogEntry.builder()
                .action(AlertActions.BUTTON_ADDED)
                .entity(ENTITY, id)
                .after(
                        roomId == null
                                ? Map.of("floorAreaId", floorAreaId, "locationLabel", label)
                                : Map.of("floorAreaId", floorAreaId, "roomId", roomId, "locationLabel", label))
                .build());
        return new AlertButtonAdded(id, key);
    }

    /**
     * Phòng phải đang hoạt động và nằm đúng tầng đã chọn; không nhập nhãn thì lấy tên phòng và tầng làm nhãn; không chọn
     * phòng thì bắt buộc có nhãn.
     */
    private static String checkedLabel(AlertButtonFloor floor, Long roomId, String locationLabel) {
        String roomName = null;
        if (roomId != null) {
            roomName = floor.rooms().stream()
                    .filter(room -> room.id() == roomId)
                    .map(AlertButtonRoom::name)
                    .findFirst()
                    .orElseThrow(() -> new BusinessException(
                            HttpStatus.BAD_REQUEST, "INVALID_ROOM", "Chọn một phòng đang hoạt động của tầng này"));
        }
        boolean blank = locationLabel == null || locationLabel.isBlank();
        if (blank && roomName == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_LABEL", "Chọn phòng hoặc nhập vị trí đặt nút");
        }
        return blank ? roomName + ", " + floor.name() : locationLabel.strip();
    }

    /** Đổi phòng (hoặc bỏ phòng) của nút đã có; tầng giữ nguyên, khóa nút không đổi nên không phải nạp lại thiết bị. */
    @Transactional
    public void changeRoom(CurrentUser user, long id, Long roomId, String locationLabel) {
        requireManager(user);
        var row = store.list().stream()
                .filter(button -> button.id() == id)
                .findFirst()
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không có nút này"));
        var floor = floors().stream()
                .filter(candidate -> candidate.id() == row.floorAreaId())
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.CONFLICT, "INVALID_FLOOR", "Tầng của nút không còn hoạt động"));
        String label = checkedLabel(floor, roomId, locationLabel);
        store.updateRoom(id, roomId, label);
        audit.write(AuditLogEntry.builder()
                .action(AlertActions.BUTTON_SWITCHED)
                .entity(ENTITY, id)
                .after(
                        roomId == null
                                ? Map.of("locationLabel", label)
                                : Map.of("roomId", roomId, "locationLabel", label))
                .build());
    }

    @Transactional
    public void setActive(CurrentUser user, long id, boolean active) {
        requireManager(user);
        if (!store.setActive(id, active)) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không có nút này");
        }
        audit.write(AuditLogEntry.builder()
                .action(AlertActions.BUTTON_SWITCHED)
                .entity(ENTITY, id)
                .after(Map.of("active", active))
                .build());
    }

    private static void requireManager(CurrentUser user) {
        if (!user.roles().contains(Role.NURSING_HOME_MANAGER)) {
            throw new PermissionDeniedException("Chỉ Quản lý viện quản lý nút khẩn cấp");
        }
    }

    private List<AlertButtonFloor> floors() {
        return structure
                .map(api -> api.activeFloors().stream()
                        .map(floor -> new AlertButtonFloor(
                                floor.id(),
                                floor.name() + ", " + floor.buildingName(),
                                api.activeRooms(floor.id()).stream()
                                        .map(room -> new AlertButtonRoom(room.id(), room.name()))
                                        .toList()))
                        .toList())
                .orElse(List.of());
    }

    private String floorName(long floorAreaId) {
        return structure
                .flatMap(api -> api.floor(floorAreaId))
                .map(floor -> floor.name() + ", " + floor.buildingName())
                .orElse("Tầng " + floorAreaId);
    }
}
