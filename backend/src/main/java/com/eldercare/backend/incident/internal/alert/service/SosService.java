package com.eldercare.backend.incident.internal.alert.service;

import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.administration.shared.api.RecordEventApi;
import com.eldercare.backend.administration.shared.api.dto.EntityRef;
import com.eldercare.backend.administration.shared.api.dto.NewRecordEvent;
import com.eldercare.backend.administration.shared.api.dto.RecordEvent;
import com.eldercare.backend.administration.shared.api.dto.SharedKind;
import com.eldercare.backend.care.api.DayCareAttendanceApi;
import com.eldercare.backend.care.api.dto.AttendanceStatus;
import com.eldercare.backend.common.error.AlreadyProcessedException;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.incident.api.dto.SosTripView;
import com.eldercare.backend.incident.api.spi.AlertStaffPort;
import com.eldercare.backend.incident.api.spi.SosTripPort;
import com.eldercare.backend.incident.internal.alert.domain.AlertLocationReport;
import com.eldercare.backend.incident.internal.alert.domain.AlertNoticeRequested;
import com.eldercare.backend.incident.internal.alert.domain.AlertRecord;
import com.eldercare.backend.incident.internal.alert.domain.AlertStatus;
import com.eldercare.backend.incident.internal.alert.domain.CreateAlertCommand;
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import com.eldercare.backend.incident.internal.alert.domain.SosPlace;
import com.eldercare.backend.incident.internal.alert.domain.SosPlaceContent;
import com.eldercare.backend.incident.internal.alert.domain.SosPressContent;
import com.eldercare.backend.incident.internal.alert.domain.SosStatusView;
import com.eldercare.backend.incident.internal.alert.domain.TypeLock;
import com.eldercare.backend.incident.internal.alert.persistence.AlertStore;
import com.eldercare.backend.incident.internal.governance.service.MonitoringLock;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import com.eldercare.backend.resident.api.spi.ContractApi;
import com.eldercare.backend.roombedallocation.api.LocationStructureApi;
import com.eldercare.backend.roombedallocation.api.ResidentLocationApi;
import com.eldercare.backend.roombedallocation.api.dto.FloorView;
import com.eldercare.backend.roombedallocation.api.dto.LocationView;
import com.eldercare.backend.roombedallocation.api.dto.RoomView;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Nút SOS của người cao tuổi (US12; FR-026 (d), FR-047d → FR-047g, BR-M05-27; research S-23). Người cao tuổi đã được
 * {@code SosController} xác định từ token thiết bị (002 {@code BoundDeviceApi}); lệnh không cần phiên. Lần bấm ghi một
 * dòng {@code M05.SOS_PRESS} rồi tạo hoặc gộp cảnh báo Khẩn cấp khóa {@code SOS} qua đường tạo sẵn có (S-08). Không có
 * lệnh tắt nút (FR-047g).
 */
@Service
public class SosService {
    public static final String ALERT_TYPE = "RESIDENT_HELP_REQUEST";
    static final String PRESS_SOURCE = "M05.SOS_PRESS";
    static final SharedKind<SosPressContent> PRESS =
            SharedKind.of(PRESS_SOURCE, SosPressContent.class).notDeletable();
    static final SharedKind<SosPlaceContent> PLACE =
            SharedKind.of("M05.SOS_PLACE", SosPlaceContent.class).notDeletable();
    private static final Set<ResidentStatus> NOT_AT_FACILITY = Set.of(
            ResidentStatus.TEMPORARILY_ABSENT,
            ResidentStatus.HOSPITALIZED,
            ResidentStatus.RESIDENCY_ENDED,
            ResidentStatus.DECEASED,
            ResidentStatus.ADMISSION_CANCELLED);

    private static final Set<AlertStatus> OPEN =
            Set.of(AlertStatus.NEW, AlertStatus.ESCALATED, AlertStatus.RECEIVED, AlertStatus.IN_PROGRESS);

    /** Số lần ghi nơi tối đa cho một lần bấm (lần đầu và các lần chọn lại). */
    static final int MAX_PLACE_WRITES = 5;

    /** Khóa duy nhất của lần ghi nơi thứ {@code n}; lần đầu giữ khóa cũ để bản ghi đã có vẫn đọc được. */
    static String placeKey(long pressId, int n) {
        return n <= 1 ? "SOS_PLACE:" + pressId : "SOS_PLACE:" + pressId + ":" + n;
    }

    private static int placeCount(RecordEventApi records, long pressId) {
        int n = 0;
        while (n < MAX_PLACE_WRITES
                && records.findByUniqueKey(PLACE, placeKey(pressId, n + 1)).isPresent()) n++;
        return n;
    }

    /** Nơi hiện hành của một lần bấm: dòng ghi mới nhất, rỗng khi cụ chưa chọn. */
    static Optional<RecordEvent<SosPlaceContent>> latestPlace(RecordEventApi records, long pressId) {
        for (int n = MAX_PLACE_WRITES; n >= 1; n--) {
            var row = records.findByUniqueKey(PLACE, placeKey(pressId, n));
            if (row.isPresent()) return row;
        }
        return Optional.empty();
    }

    private final AlertService alerts;
    private final AlertStore store;
    private final RecordEventApi records;
    private final MonitoringLock monitoringLock;
    private final BusinessTime time;
    private final AlertResponsibility responsibility;
    private final ResidentApi residents;
    private final ContractApi contracts;
    private final DayCareAttendanceApi attendance;
    private final PressStatusViews views;
    private final Optional<ResidentLocationApi> locations;
    private final Optional<AlertStaffPort> staff;
    private final Optional<SosTripPort> trips;
    private final Optional<LocationStructureApi> structure;
    private final ApplicationEventPublisher events;
    private final SosOutsideService outside;
    private final AlertLocationService locationService;

    private final ParameterApi parameters;

    public SosService(
            AlertService alerts,
            AlertStore store,
            RecordEventApi records,
            MonitoringLock monitoringLock,
            BusinessTime time,
            AlertResponsibility responsibility,
            ResidentApi residents,
            ContractApi contracts,
            DayCareAttendanceApi attendance,
            PressStatusViews views,
            @Autowired(required = false) ResidentLocationApi locations,
            @Autowired(required = false) AlertStaffPort staff,
            @Autowired(required = false) SosTripPort trips,
            @Autowired(required = false) LocationStructureApi structure,
            ApplicationEventPublisher events,
            SosOutsideService outside,
            AlertLocationService locationService,
            ParameterApi parameters) {
        this.parameters = parameters;
        this.outside = outside;
        this.locationService = locationService;
        this.alerts = alerts;
        this.store = store;
        this.records = records;
        this.monitoringLock = monitoringLock;
        this.time = time;
        this.responsibility = responsibility;
        this.residents = residents;
        this.contracts = contracts;
        this.attendance = attendance;
        this.views = views;
        this.locations = Optional.ofNullable(locations);
        this.staff = Optional.ofNullable(staff);
        this.trips = Optional.ofNullable(trips);
        this.structure = Optional.ofNullable(structure);
        this.events = events;
    }

    /**
     * Một lần bấm (FR-047d, FR-047e). Cùng thiết bị gửi lại cùng {@code Idempotency-Key} thì trả trạng thái của lần bấm đã
     * ghi, không tăng số lần (SC-017). Điều kiện xét lúc nhận lệnh, theo thứ tự: không ở viện, rồi bán trú không Có mặt.
     */
    @Transactional
    public SosStatusView press(long residentId, long accountId, String deviceId, String idempotencyKey) {
        return press(residentId, accountId, deviceId, idempotencyKey, null);
    }

    /**
     * Như {@link #press(long, long, String, String)}, kèm vị trí máy đo lúc bấm (không bắt buộc). Cụ tạm vắng hoặc nằm
     * bệnh viện: không tạo cảnh báo, vẫn báo người liên hệ chính kèm vị trí và báo để biết cho bác sĩ, trưởng tầng, rồi trả
     * 409 kèm số người nhà để cụ gọi.
     */
    @Transactional
    public SosStatusView press(
            long residentId,
            long accountId,
            String deviceId,
            String idempotencyKey,
            AlertLocationReport pressLocation) {
        monitoringLock.lock(residentId);
        String uniqueKey = idempotencyKey == null || idempotencyKey.isBlank()
                ? null
                : "SOS_PRESS:" + deviceId + ":" + idempotencyKey.strip();
        if (uniqueKey != null) {
            var earlier = records.findByUniqueKey(PRESS, uniqueKey);
            if (earlier.isPresent()) {
                long alertId = alertOf(earlier.get().id());
                return status(earlier.get().id(), store.findById(alertId).orElseThrow());
            }
        }
        Instant now = time.now();
        ResidentStatus residentStatus = residents.status(residentId);
        if (NOT_AT_FACILITY.contains(residentStatus)) {
            var contact = Optional.<com.eldercare.backend.incident.api.dto.EmergencyFamilyContactView>empty();
            if (residentStatus == ResidentStatus.TEMPORARILY_ABSENT || residentStatus == ResidentStatus.HOSPITALIZED) {
                // Vị trí sai thì bỏ vị trí, vẫn báo người nhà: SOS không được hỏng vì GPS
                AlertLocationReport place = pressLocation;
                try {
                    locationService.validate(place);
                } catch (RuntimeException e) {
                    place = null;
                }
                outside.notifyOutside(
                        residentId,
                        accountId,
                        responsibility.floorOf(residentId, now).orElse(null),
                        residentStatus,
                        place,
                        staff.map(port -> port.onDutyDoctors(now).isEmpty()).orElse(true),
                        now);
                contact = outside.callContact(residentId);
            }
            throw views.refused(
                    HttpStatus.CONFLICT,
                    "NOT_AT_FACILITY",
                    "Người cao tuổi không ở viện, hãy gọi người nhà hoặc số liên hệ",
                    contact.map(c -> c.fullName()).orElse(null),
                    contact.flatMap(c -> c.phoneNumber()).orElse(null));
        }
        if (contracts.currentResidenceType(residentId, time.today()).orElse(null) == ResidenceType.DAY_CARE
                && attendance
                        .onDate(residentId, time.today())
                        .filter(day -> day.status() == AttendanceStatus.PRESENT)
                        .isEmpty()) {
            // Cụ bán trú chưa Có mặt: không tạo cảnh báo, nhưng vẫn báo người liên hệ chính kèm vị trí (nhánh "không ở
            // trong viện" của sơ đồ MF-03). Vị trí sai thì bỏ vị trí, SOS không được hỏng vì GPS.
            AlertLocationReport place = pressLocation;
            try {
                locationService.validate(place);
            } catch (RuntimeException e) {
                place = null;
            }
            outside.notifyOutside(
                    residentId,
                    accountId,
                    responsibility.floorOf(residentId, now).orElse(null),
                    residentStatus,
                    place,
                    staff.map(port -> port.onDutyDoctors(now).isEmpty()).orElse(true),
                    now);
            var dayCareContact = outside.callContact(residentId);
            throw views.refused(
                    HttpStatus.CONFLICT,
                    "NOT_PRESENT",
                    "Người cao tuổi không có mặt tại viện hôm nay",
                    dayCareContact.map(c -> c.fullName()).orElse(null),
                    dayCareContact.flatMap(c -> c.phoneNumber()).orElse(null));
        }

        Optional<LocationView> location = locations.flatMap(api -> api.current(residentId));
        Long floor = responsibility.floorOf(residentId, now).orElse(null);
        var press = records.add(
                PRESS,
                new EntityRef("M01.RESIDENT", residentId),
                new NewRecordEvent<>(
                        new SosPressContent(
                                residentId,
                                accountId,
                                deviceId,
                                idempotencyKey,
                                location.map(LocationView::roomId).orElse(null),
                                location.map(LocationView::bedId).orElse(null),
                                residentStatus.name()),
                        null,
                        accountId,
                        false,
                        now,
                        now,
                        now,
                        floor,
                        uniqueKey));

        // Hoạt động bên ngoài thì thêm trưởng đoàn, người đi cùng; xét lúc nhận lệnh (FR-047e)
        Optional<SosTripView> trip = residentStatus == ResidentStatus.OFF_SITE_ACTIVITY
                ? trips.flatMap(port -> port.ongoing(residentId))
                : Optional.empty();
        boolean noOnDutyDoctor =
                staff.map(port -> port.onDutyDoctors(now).isEmpty()).orElse(true);
        var alert = alerts.requestAlert(
                        new CreateAlertCommand(
                                residentId,
                                floor,
                                ALERT_TYPE,
                                TypeLock.forSos(),
                                IncidentLevel.CRITICAL,
                                now,
                                PRESS_SOURCE,
                                press.id(),
                                "Người cao tuổi bấm nút SOS",
                                null),
                        created -> SosNotices.created(created, noOnDutyDoctor, trip, now))
                .orElseThrow(() -> refused(
                        HttpStatus.CONFLICT, "NOT_AT_FACILITY", "Người cao tuổi không ở viện, hãy gọi số liên hệ"));
        if (alert.occurrenceCount() == 1 && noOnDutyDoctor) store.markNoOnDutyDoctor(alert.id());
        // Bấm lại khi cảnh báo cũ còn mở mà chưa ai tiếp nhận: báo lại, không chỉ tăng số lần bấm
        if (alert.occurrenceCount() > 1
                && (alert.status() == AlertStatus.NEW || alert.status() == AlertStatus.ESCALATED)) {
            events.publishEvent(
                    new AlertNoticeRequested(alert.id(), SosNotices.repeated(alert, alert.occurrenceCount(), now)));
        }
        return status(press.id(), alert);
    }

    /**
     * Cụ bấm nhầm, hủy ngay sau khi gửi (chỉ khi chưa ai tiếp nhận, lần bấm đầu, trong CFG-M05-10): cảnh báo
     * đóng với kết quả "Cụ tự hủy", nhân viên đã được báo nhận thêm tin cụ đã hủy, không cần tới.
     */
    @Transactional
    public void cancel(long residentId, long pressId) {
        RecordEvent<SosPressContent> press = records.require(PRESS, pressId);
        if (press.content().residentId() != residentId) throw new NotFoundException();
        var alert = store.lock(alertOf(pressId)).orElseThrow(NotFoundException::new);
        Instant now = time.now();
        if (alert.receiverId() != null
                || !(alert.status() == AlertStatus.NEW || alert.status() == AlertStatus.ESCALATED)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "ALREADY_RECEIVED", "Đã có nhân viên tiếp nhận, không hủy được nữa");
        }
        if (alert.occurrenceCount() > 1
                || now.isAfter(alert.firstAt()
                        .plus(parameters.read(ParameterCode.CFG_M05_10).asDuration()))) {
            throw new BusinessException(HttpStatus.CONFLICT, "CANCEL_WINDOW_PASSED", "Đã quá thời gian tự hủy");
        }
        store.withdraw(alert.id(), "Cụ tự hủy, bấm nhầm", press.content().accountId(), now, alert.version());
        events.publishEvent(new AlertNoticeRequested(alert.id(), SosNotices.cancelled(alert, now)));
        events.publishEvent(
                new com.eldercare.backend.incident.internal.governance.domain.ResidentItemClosed(residentId));
    }

    /** Cảnh báo SOS đang mở gần nhất của người cao tuổi; rỗng khi không có (FR-047f). */
    @Transactional(readOnly = true)
    public Optional<SosStatusView> current(long residentId) {
        return store.findOpenAlert(residentId, TypeLock.forSos()).map(alert -> status(latestPress(alert.id()), alert));
    }

    /** Chọn nhanh nơi đang ở, một lần cho mỗi lần bấm (FR-047f). Lần bấm của người khác coi như không có. */
    @Transactional
    public void place(long residentId, long pressId, SosPlace place, Long floorId, Long roomId) {
        RecordEvent<SosPressContent> press = records.require(PRESS, pressId);
        if (press.content().residentId() != residentId) throw new NotFoundException();
        // Cụ chọn nhầm thì được chọn lại, đến khi có người tới hoặc cảnh báo kết thúc; ghi thêm một dòng mới, lần mới
        // nhất
        // là nơi hiện hành (dòng cũ giữ nguyên để truy vết)
        var current = store.findById(alertOf(pressId)).orElseThrow();
        if (!OPEN.contains(current.status()) || current.arrivedAt() != null) {
            throw new AlreadyProcessedException("Nhân viên đã tới hoặc cảnh báo đã kết thúc, không đổi nơi được");
        }
        int written = placeCount(records, pressId);
        if (written >= MAX_PLACE_WRITES) {
            throw new AlreadyProcessedException("Đã đổi nơi quá số lần cho phép, hãy báo nhân viên khi họ tới");
        }
        String uniqueKey = placeKey(pressId, written + 1);
        FloorView floor = null;
        if (floorId != null) {
            floor = structure
                    .flatMap(api -> api.floor(floorId))
                    .filter(FloorView::active)
                    .orElseThrow(() -> new InvalidValueException("Tầng không có hoặc đã ngừng hoạt động"));
        }
        RoomView room = null;
        if (roomId != null) {
            if (floor == null) throw new InvalidValueException("Chọn tầng trước khi chọn phòng");
            room = structure
                    .flatMap(api -> api.room(roomId))
                    .filter(r -> r.active() && r.floorId() == floorId)
                    .orElseThrow(() -> new InvalidValueException("Phòng không có trong tầng đã chọn"));
        }
        String floorText = floor == null
                ? null
                : floor.buildingName() == null ? floor.name() : floor.name() + ", " + floor.buildingName();
        String note = room == null ? floorText : room.name() + ", " + floorText;
        Instant now = time.now();
        records.add(
                PLACE,
                new EntityRef("M01.RESIDENT", residentId),
                new NewRecordEvent<>(
                        new SosPlaceContent(place, note, floorId, roomId),
                        null,
                        press.content().accountId(),
                        false,
                        now,
                        now,
                        now,
                        press.floorAreaId(),
                        uniqueKey));
        // Cụ báo đang ở tầng khác tầng của giường: tầng đó được báo thêm và xem được cảnh báo để tới giúp; người chịu
        // trách
        // nhiệm vẫn là tầng giường (cảnh báo không chuyển tầng). Chọn lại đúng tầng giường thì bỏ phần báo thêm.
        if (floorId != null) {
            var alert = store.lock(alertOf(pressId)).orElseThrow();
            if (OPEN.contains(alert.status())) {
                Long previous = store.extraFloor(alert.id()).orElse(null);
                Long extra = floorId.equals(alert.floorAreaId()) ? null : floorId;
                if (!java.util.Objects.equals(previous, extra)) {
                    store.setExtraFloor(alert.id(), extra);
                    if (extra != null) {
                        events.publishEvent(new AlertNoticeRequested(
                                alert.id(), SosNotices.floorChosen(alert, extra, floorText, now)));
                    }
                }
            }
        }
    }

    /** Tầng đang hoạt động để người cao tuổi chọn sau khi bấm SOS (không cần gõ chữ). */
    @Transactional(readOnly = true)
    public SosFloors floors(long residentId) {
        var api = structure.orElse(null);
        if (api == null) return new SosFloors(null, null, List.of());
        var own = locations.flatMap(l -> l.current(residentId)).orElse(null);
        var floors = api.activeFloors().stream()
                .map(f -> new SosFloors.Floor(f.id(), f.name(), f.buildingName(), api.activeRooms(f.id())))
                .toList();
        return new SosFloors(own == null ? null : own.floorId(), own == null ? null : own.roomId(), floors);
    }

    /** Tầng và phòng để người cao tuổi chọn; {@code ownFloorId}, {@code ownRoomId} là tầng và phòng của giường cụ. */
    public record SosFloors(Long ownFloorId, Long ownRoomId, List<Floor> floors) {
        /** Một tầng kèm phòng đang hoạt động. */
        public record Floor(long id, String name, String buildingName, List<RoomView> rooms) {}
    }

    /**
     * Số để cụ gọi, app lưu sẵn trong máy để dùng khi mất mạng: viện, 115 và người đại diện (có số điện thoại; chưa có
     * thì người liên hệ chính).
     */
    @Transactional(readOnly = true)
    public Map<String, Object> contacts(long residentId) {
        var contact = outside.callContact(residentId);
        return views.contactsWith(
                contact.map(c -> c.fullName()).orElse(null),
                contact.flatMap(c -> c.phoneNumber()).orElse(null));
    }

    /** Lỗi kèm số liên hệ của viện và 115 để app hiện (FR-047d, 012 FR-085). */
    public BusinessException refused(HttpStatus status, String code, String detail) {
        return views.refused(status, code, detail);
    }

    private SosStatusView status(long pressId, AlertRecord alert) {
        return views.of(pressId, alert);
    }

    private long alertOf(long pressId) {
        return store.bySource(PRESS_SOURCE, java.util.List.of(pressId)).stream()
                .findFirst()
                .orElseThrow()[1];
    }

    private long latestPress(long alertId) {
        return records.list(SharedKind.of("M05.ALERT_SOURCE", Map.class), new EntityRef("M05.ALERT", alertId)).stream()
                .filter(row -> PRESS_SOURCE.equals(row.content().get("sourceType")))
                .map(row -> ((Number) row.content().get("sourceId")).longValue())
                .reduce((first, second) -> second)
                .orElseThrow();
    }
}
