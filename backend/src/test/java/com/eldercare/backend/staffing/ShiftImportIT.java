package com.eldercare.backend.staffing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.spi.AssignmentKind;
import com.eldercare.backend.administration.account.api.spi.AssignmentView;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.ReasonRequiredException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.time.TestClockControl;
import com.eldercare.backend.staffing.internal.shift.domain.TemplateInput;
import com.eldercare.backend.staffing.internal.shift.service.ShiftImportService;
import com.eldercare.backend.staffing.internal.shift.service.ShiftScheduleService;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.SwitchableUser;
import com.eldercare.backend.support.SwitchableUserConfig;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.fake.administration.FakeAssignments;
import com.eldercare.backend.support.fake.administration.FakeM15Config;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.*;
import java.util.*;
import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.reader.ReadableWorkbook;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** Import lịch ca Nháp bằng Excel: xem trước không ghi, xác nhận nguyên tử, gộp vào ca đã có, chồng giờ. */
@Import({FakeM15Config.class, SwitchableUserConfig.class})
class ShiftImportIT extends MySqlIntegrationTestBase {
    private static final String MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    @Autowired
    ShiftImportService imports;

    @Autowired
    ShiftScheduleService service;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    TestClockControl clock;

    @Autowired
    SwitchableUser current;

    @Autowired
    FakeAssignments duties;

    private TestUsers users;
    private final YearMonth month = YearMonth.of(2031, 3);
    private long scheduleId;
    private long floor;
    private Target target;
    private TestUsers.TestUser manager;
    private TestUsers.TestUser floorManager;
    private String morning;
    private String evening;

    @BeforeEach
    void setup() {
        clock.setTo(Instant.parse("2026-10-24T00:00:00Z"));
        users = new TestUsers(jdbc, time);
        manager = users.staff(Role.NURSING_HOME_MANAGER);
        current.set(manager.user());
        morning = template(LocalTime.of(7, 0), LocalTime.of(15, 0));
        evening = template(LocalTime.of(14, 0), LocalTime.of(22, 0));
        // phạm vi tầng riêng cho mỗi test: schema test giữ dữ liệu qua các lần chạy
        floor = TestUsers.nextId();
        target = new Target("M09.SCHEDULE", null, null, floor);
        // lịch tầng do Trưởng tầng được giao tầng đó lập (quyết định 2026-12-08)
        floorManager = floorManagerOf(floor);
        current.set(floorManager.user());
        scheduleId = service.createSchedule(month, "FLOOR", floor, target).id();
    }

    @AfterEach
    void resetClock() {
        clock.reset();
    }

    private TestUsers.TestUser floorManagerOf(long floorId) {
        var user = users.staff(Role.FLOOR_MANAGER);
        duties.assign(
                user.staffId(),
                new AssignmentView(
                        AssignmentKind.FLOOR_MANAGER,
                        floorId,
                        null,
                        null,
                        null,
                        Instant.parse("2026-01-01T00:00:00Z"),
                        Instant.parse("2032-01-01T00:00:00Z")));
        return user;
    }

    /** Mẫu ca do Quản lý viện cấu hình. */
    private String template(LocalTime from, LocalTime to) {
        String name = "[Ca nhập " + TestUsers.nextId() + "]";
        current.runAs(
                manager.user(), () -> service.createTemplate(new TemplateInput(name, from, to, "FLOOR", true, true)));
        return name;
    }

    private ShiftImportService.Preview preview(String name, byte[] bytes) {
        return imports.preview(scheduleId, name, MIME, bytes, target);
    }

    private ShiftImportService.Result confirm(String name, byte[] bytes, boolean confirmWarnings, Reason reason) {
        return imports.confirm(scheduleId, name, MIME, bytes, confirmWarnings, reason, target);
    }

    private long staff(Role role) {
        var user = users.staff(role);
        jdbc.update(
                "INSERT INTO staff_profile(id,full_name,position,account_id,work_floor_id) VALUES (?, '[Nhân viên nhập lịch]', 'Chức danh mô tả', ?, ?)",
                user.staffId(),
                user.accountId(),
                floor); // Q-528: người của tầng lịch
        return user.staffId();
    }

    /** File theo mẫu: mỗi phần tử {@code rows} là mã NV rồi các cặp ngày, ô. */
    private static byte[] file(List<List<Object>> rows) throws Exception {
        var out = new ByteArrayOutputStream();
        var wb = new Workbook(out, "test", "1.0");
        var ws = wb.newWorksheet("LichCa");
        ws.value(0, 0, "Mã NV");
        ws.value(0, 1, "Họ tên");
        for (int d = 1; d <= 31; d++) ws.value(0, d + 1, String.format("%02d", d));
        for (int r = 0; r < rows.size(); r++) {
            var row = rows.get(r);
            ws.value(r + 1, 0, ((Number) row.get(0)).longValue());
            for (int i = 1; i + 1 < row.size(); i += 2)
                ws.value(r + 1, (Integer) row.get(i) + 1, (String) row.get(i + 1));
        }
        wb.finish();
        return out.toByteArray();
    }

    private int shifts() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM work_shift WHERE schedule_id=?", Integer.class, scheduleId);
    }

    private List<Long> members(int day) {
        return jdbc.queryForList(
                "SELECT ss.staff_id FROM shift_staff ss JOIN work_shift w ON w.id=ss.shift_id"
                        + " WHERE w.schedule_id=? AND DAY(CONVERT_TZ(w.starts_at,'+00:00','+07:00'))=? ORDER BY ss.staff_id",
                Long.class,
                scheduleId,
                day);
    }

    @Test
    void previewWritesNothing_confirmCreatesShiftsWithLeadAndAudit() throws Exception {
        long nurse = staff(Role.NURSING_STAFF), carer = staff(Role.CAREGIVER);
        byte[] bytes = file(List.of(
                List.of(nurse, 1, morning + "*", 2, evening),
                List.of(carer, 1, morning.toLowerCase(Locale.ROOT), 3, morning)));

        var preview = preview("lich.xlsx", bytes);

        assertThat(preview.errors()).isEmpty();
        assertThat(preview.canConfirm()).isTrue();
        assertThat(preview.assignmentCount()).isEqualTo(4);
        assertThat(preview.newShiftCount()).isEqualTo(3);
        assertThat(shifts()).isZero();

        var result = confirm("lich.xlsx", bytes, false, null);

        assertThat(result.newShiftCount()).isEqualTo(3);
        assertThat(shifts()).isEqualTo(3);
        assertThat(members(1)).containsExactlyInAnyOrder(nurse, carer);
        assertThat(jdbc.queryForObject(
                        "SELECT lead_staff_id FROM work_shift WHERE schedule_id=? ORDER BY starts_at LIMIT 1",
                        Long.class,
                        scheduleId))
                .isEqualTo(nurse);
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM audit_log WHERE action='SHIFT_SCHEDULE_IMPORTED' AND entity_id=?",
                        Integer.class,
                        scheduleId))
                .isEqualTo(1);
    }

    @Test
    void errorsPerCell_confirmRejectedAndNothingSaved() throws Exception {
        long carer = staff(Role.CAREGIVER), other = staff(Role.CAREGIVER);
        byte[] bytes = file(List.of(
                List.of(carer, 1, morning, 2, "[Không có mẫu này]"),
                List.of(other, 1, morning + "*"),
                List.of(999_999_999L, 1, morning)));

        var preview = preview("lich.xlsx", bytes);

        assertThat(preview.canConfirm()).isFalse();
        assertThat(preview.errors())
                .extracting(ShiftImportService.Error::rowNumber, ShiftImportService.Error::column)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(2, "02"),
                        org.assertj.core.groups.Tuple.tuple(3, "01"),
                        org.assertj.core.groups.Tuple.tuple(4, "Mã NV"));
        assertThatThrownBy(() -> confirm("lich.xlsx", bytes, true, Reason.of("x")))
                .isInstanceOf(ShiftImportService.Rejected.class);
        assertThat(shifts()).isZero();
    }

    @Test
    void overlapWithShiftOfAnotherSchedule_reported() throws Exception {
        long carer = staff(Role.CAREGIVER);
        // lịch tầng khác đã có ca 07–15 ngày 5; lịch này xếp 14–22 cùng ngày: chồng một giờ
        long otherFloor = TestUsers.nextId();
        var otherManager = floorManagerOf(otherFloor);
        current.set(otherManager.user());
        // Q-528: carer chuyển tầng sau khi đã có ca ở tầng cũ
        jdbc.update("UPDATE staff_profile SET work_floor_id=? WHERE id=?", otherFloor, carer);
        var otherTarget = new Target("M09.SCHEDULE", null, null, otherFloor);
        long other =
                service.createSchedule(month, "FLOOR", otherFloor, otherTarget).id();
        imports.confirm(other, "a.xlsx", MIME, file(List.of(List.of(carer, 5, morning))), false, null, otherTarget);
        current.set(floorManager.user());
        jdbc.update("UPDATE staff_profile SET work_floor_id=? WHERE id=?", floor, carer);

        var preview = preview("b.xlsx", file(List.of(List.of(carer, 5, evening))));

        assertThat(preview.errors()).singleElement().satisfies(e -> {
            assertThat(e.column()).isEqualTo("05");
            assertThat(e.reason()).contains("Chồng giờ");
        });
    }

    @Test
    void Q_513_draft_replacedByFile_andTemplateRoundTripChangesNothing() throws Exception {
        long a = staff(Role.CAREGIVER), b = staff(Role.CAREGIVER);
        confirm("a.xlsx", file(List.of(List.of(a, 7, morning, 8, morning))), false, null);

        // file mới: b thay a ở ngày 7, ngày 8 không còn ai → ca ngày 8 bị xóa
        var replaced = confirm("b.xlsx", file(List.of(List.of(b, 7, morning))), false, null);

        assertThat(replaced.newShiftCount()).isZero();
        assertThat(replaced.updatedShiftCount()).isEqualTo(1);
        assertThat(replaced.removedStaffCount()).isEqualTo(2);
        assertThat(replaced.removedShiftCount()).isEqualTo(1);
        assertThat(shifts()).isEqualTo(1);
        assertThat(members(7)).containsExactly(b);

        byte[] template = imports.template(scheduleId, target);
        try (var wb = new ReadableWorkbook(new ByteArrayInputStream(template))) {
            assertThat(wb.getSheets().map(s -> s.getName())).containsExactly("LichCa", "MauCa", "HuongDan");
        }
        var again = preview("mau.xlsx", template);
        assertThat(again.errors()).isEmpty();
        assertThat(again.newShiftCount() + again.updatedShiftCount() + again.removedStaffCount())
                .isZero();
    }

    @Test
    void warnings_needConfirmationWithReason() throws Exception {
        long carer = staff(Role.CAREGIVER);
        String night = template(LocalTime.of(22, 0), LocalTime.of(7, 0));
        // đêm 22–07 ngày 10 nối ca 07–15 ngày 11: chuỗi ca liên tục 17 giờ, vượt ngưỡng CFG-M09-02
        byte[] lateSameDay = file(List.of(List.of(carer, 10, night, 11, morning)));

        var preview = preview("c.xlsx", lateSameDay);

        assertThat(preview.warnings())
                .extracting(ShiftImportService.Warning::code)
                .contains("CONTINUOUS_WORK_HOURS");
        assertThat(preview.canConfirm()).isTrue();
        assertThatThrownBy(() -> confirm("c.xlsx", lateSameDay, true, null))
                .isInstanceOf(ShiftImportService.Rejected.class);
        assertThat(shifts()).isZero();
        var saved = confirm("c.xlsx", lateSameDay, true, Reason.of("Thiếu người ca chiều"));
        assertThat(saved.newShiftCount()).isEqualTo(2);
    }

    @Test
    void wrongSheetOrHeader_rejectedAsTemplateError() throws Exception {
        var out = new ByteArrayOutputStream();
        var wb = new Workbook(out, "test", "1.0");
        wb.newWorksheet("Sheet1").value(0, 0, "Mã NV");
        wb.finish();

        assertThatThrownBy(() -> preview("x.xlsx", out.toByteArray()))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("INVALID_IMPORT_TEMPLATE"));
    }

    @Test
    void floorSchedule_onlyAssignedFloorManagerImports_managerAndOtherFloorDenied() throws Exception {
        long carer = staff(Role.CAREGIVER);
        byte[] bytes = file(List.of(List.of(carer, 9, morning)));

        current.set(manager.user());
        assertThatThrownBy(() -> preview("lich.xlsx", bytes)).isInstanceOf(PermissionDeniedException.class);
        assertThatThrownBy(() -> preview("hong.xlsx", new byte[] {1, 2})).isInstanceOf(PermissionDeniedException.class);
        assertThatThrownBy(() -> confirm("lich.xlsx", bytes, false, null))
                .isInstanceOf(PermissionDeniedException.class);
        assertThat(service.scheduleCommands(service.schedules(month, floor).getFirst()))
                .isEmpty();

        // Trưởng tầng khác: lịch ngoài phạm vi được giao, báo như không có (404)
        current.set(floorManagerOf(TestUsers.nextId()).user());
        assertThatThrownBy(() -> preview("lich.xlsx", bytes)).isInstanceOf(NotFoundException.class);
        assertThat(shifts()).isZero();

        current.set(floorManager.user());
        assertThat(service.scheduleCommands(service.schedules(month, floor).getFirst()))
                .containsExactly("edit", "import", "publish");
        assertThat(confirm("lich.xlsx", bytes, false, null).newShiftCount()).isEqualTo(1);
    }

    @Test
    void managerCannotCreateFloorSchedule() {
        current.set(manager.user());
        long otherFloor = TestUsers.nextId();
        assertThatThrownBy(() -> service.createSchedule(
                        month, "FLOOR", otherFloor, new Target("M09.SCHEDULE", null, null, otherFloor)))
                .isInstanceOf(PermissionDeniedException.class);
    }

    // ---- Q-513: lịch đã công bố của tháng chưa bắt đầu import thay theo file; xuất Excel ----

    private void publishDirectly() {
        jdbc.update("UPDATE shift_schedule SET status='PUBLISHED' WHERE id=?", scheduleId);
        jdbc.update("UPDATE work_shift SET status='PUBLISHED' WHERE schedule_id=?", scheduleId);
    }

    private List<Long> activeMembers(int day) {
        return jdbc.queryForList(
                "SELECT ss.staff_id FROM shift_staff ss JOIN work_shift w ON w.id=ss.shift_id"
                        + " WHERE w.schedule_id=? AND w.status<>'CANCELLED' AND ss.left_at IS NULL"
                        + " AND DAY(CONVERT_TZ(w.starts_at,'+00:00','+07:00'))=? ORDER BY ss.staff_id",
                Long.class,
                scheduleId,
                day);
    }

    private Map<String, Object> shiftOf(int day) {
        return jdbc.queryForMap(
                "SELECT status, lead_staff_id FROM work_shift WHERE schedule_id=?"
                        + " AND DAY(CONVERT_TZ(starts_at,'+00:00','+07:00'))=?",
                scheduleId,
                day);
    }

    @Test
    void Q_513_publishedFutureMonth_replacedByFile_reasonRequired() throws Exception {
        long nurse = staff(Role.NURSING_STAFF), nurse2 = staff(Role.NURSING_STAFF);
        long carer = staff(Role.CAREGIVER), carer2 = staff(Role.CAREGIVER);
        confirm(
                "a.xlsx",
                file(List.of(
                        List.of(nurse, 3, morning + "*", 4, morning + "*"), List.of(carer, 3, morning, 4, morning))),
                false,
                null);
        publishDirectly();
        assertThat(service.scheduleCommands(service.schedules(month, floor).getFirst()))
                .containsExactly("import");

        // ngày 3: carer2 thay carer, nurse2 phụ trách thay nurse; ngày 4 bỏ hẳn; ngày 5 ca mới
        byte[] bytes = file(List.of(
                List.of(nurse, 3, morning),
                List.of(nurse2, 3, morning + "*", 5, morning + "*"),
                List.of(carer2, 3, morning, 5, morning)));

        var preview = preview("b.xlsx", bytes);

        assertThat(preview.errors()).isEmpty();
        assertThat(preview.reasonRequired()).isTrue();
        assertThat(preview.newShiftCount()).isEqualTo(1);
        assertThat(preview.updatedShiftCount()).isEqualTo(1);
        assertThat(preview.removedShiftCount()).isEqualTo(1);
        assertThat(preview.removedStaffCount()).isEqualTo(3);
        assertThat(activeMembers(3)).containsExactlyInAnyOrder(nurse, carer);
        assertThatThrownBy(() -> confirm("b.xlsx", bytes, false, null)).isInstanceOf(ReasonRequiredException.class);

        var result = confirm("b.xlsx", bytes, false, Reason.of("Đổi người theo đăng ký nghỉ"));

        assertThat(result.newShiftCount()).isEqualTo(1);
        assertThat(activeMembers(3)).containsExactlyInAnyOrder(nurse, nurse2, carer2);
        assertThat(shiftOf(3)).containsEntry("lead_staff_id", nurse2).containsEntry("status", "PUBLISHED");
        assertThat(shiftOf(4)).containsEntry("status", "CANCELLED");
        assertThat(shiftOf(5)).containsEntry("lead_staff_id", nurse2).containsEntry("status", "PUBLISHED");
        assertThat(activeMembers(5)).containsExactlyInAnyOrder(nurse2, carer2);
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM audit_log WHERE action='SHIFT_SCHEDULE_IMPORTED' AND entity_id=?"
                                + " AND reason IS NOT NULL",
                        Integer.class,
                        scheduleId))
                .isEqualTo(1);
    }

    @Test
    void Q_528_floorExportAndMembersOnlyIncludeAssignedStaffOfThatFloor() throws Exception {
        long carer = staff(Role.CAREGIVER), nurse = staff(Role.NURSING_STAFF), doctor = staff(Role.DOCTOR);
        staff(Role.NURSING_STAFF);
        assertThat(workbookStaff(imports.export(scheduleId, target))).isEmpty();
        confirm("a.xlsx", file(List.of(List.of(carer, 6, morning), List.of(nurse, 6, morning))), false, null);
        long shift = service.scheduleShifts(scheduleId).getFirst().id();
        // Dữ liệu cũ có Bác sĩ trực ở ca tầng và người đã chuyển tầng.
        jdbc.update("INSERT INTO shift_staff(shift_id,staff_id,on_duty_doctor) VALUES (?,?,true)", shift, doctor);
        jdbc.update("UPDATE staff_profile SET work_floor_id=? WHERE id=?", floor + 1, carer);

        assertThat(workbookStaff(imports.export(scheduleId, target))).containsExactly(nurse);
        assertThat(service.scheduleMembers(scheduleId).get(shift))
                .extracting(m -> m.staffId())
                .containsExactly(nurse);
        assertThat(service.members(shift)).extracting(m -> m.staffId()).containsExactly(nurse);
        assertThat(members(6)).containsExactlyInAnyOrder(nurse, doctor, carer);
    }

    @Test
    void Q_528_templateExcludesAssignedStaffWhoMovedToAnotherFloor() throws Exception {
        long carer = staff(Role.CAREGIVER), nurse = staff(Role.NURSING_STAFF), moved = staff(Role.CAREGIVER);
        staff(Role.DOCTOR);
        confirm("a.xlsx", file(List.of(List.of(nurse, 6, morning), List.of(moved, 6, morning))), false, null);
        jdbc.update("UPDATE staff_profile SET work_floor_id=? WHERE id=?", floor + 1, moved);

        byte[] template = imports.template(scheduleId, target);
        assertThat(workbookStaff(template)).containsExactlyInAnyOrder(nurse, carer);
        var result = preview("mau.xlsx", template);
        assertThat(result.errors()).isEmpty();
        assertThat(result.removedStaffCount()).isEqualTo(1);
    }

    private static List<Long> workbookStaff(byte[] bytes) throws Exception {
        try (var wb = new ReadableWorkbook(new ByteArrayInputStream(bytes))) {
            return wb.getFirstSheet().read().stream()
                    .skip(1)
                    .map(row -> Long.valueOf(row.getCellText(0)))
                    .toList();
        }
    }

    @Test
    void Q_528_floorScheduleOnlyTakesNursesAndCaregiversOfThatFloor() throws Exception {
        long nurse = staff(Role.NURSING_STAFF), doctor = staff(Role.DOCTOR), elsewhere = staff(Role.CAREGIVER);
        jdbc.update("UPDATE staff_profile SET work_floor_id=? WHERE id=?", floor + 1, elsewhere);

        var preview = preview(
                "a.xlsx",
                file(List.of(List.of(nurse, 3, morning), List.of(doctor, 3, morning), List.of(elsewhere, 3, morning))));

        assertThat(preview.canConfirm()).isFalse();
        assertThat(preview.errors())
                .extracting(e -> e.reason())
                .containsExactlyInAnyOrder(
                        "Ca của tầng chỉ xếp Điều dưỡng hoặc Nhân viên chăm sóc",
                        "Nhân viên không thuộc tầng của lịch (tầng làm việc trong hồ sơ nhân viên)");
    }

    @Test
    void Q_527_publishedLeadRemovedWithoutNewLead_andNewShiftWithoutLead_accepted() throws Exception {
        long nurse = staff(Role.NURSING_STAFF), carer = staff(Role.CAREGIVER);
        confirm("a.xlsx", file(List.of(List.of(nurse, 3, morning + "*"), List.of(carer, 3, morning))), false, null);
        publishDirectly();
        byte[] bytes = file(List.of(List.of(carer, 3, morning, 5, morning)));

        var preview = preview("b.xlsx", bytes);

        assertThat(preview.errors()).isEmpty();
        assertThat(preview.canConfirm()).isTrue();
        confirm("b.xlsx", bytes, true, Reason.of("Không cần người phụ trách"));
        assertThat(activeMembers(3)).containsExactly(carer);
        assertThat(shiftOf(3)).containsEntry("status", "PUBLISHED");
        assertThat(shiftOf(3).get("lead_staff_id")).isNull();
        assertThat(shiftOf(5).get("lead_staff_id")).isNull();
    }

    @Test
    void Q_513_publishedExportRoundTrip_shiftWithoutLeadAccepted_nothingChanges() throws Exception {
        long carer = staff(Role.CAREGIVER), nurse = staff(Role.NURSING_STAFF);
        // ca ngày 6 chưa có người phụ trách (công bố khi thiếu người phụ trách), ca ngày 7 có; ngày 8 nurse làm hai ca
        // nối nhau, ghi chung một ô: file xuất phải giữ cả hai ca
        String late = template(LocalTime.of(15, 0), LocalTime.of(23, 0));
        confirm(
                "a.xlsx",
                file(List.of(
                        List.of(carer, 6, morning), List.of(nurse, 7, morning + "*", 8, morning + "*; " + late + "*"))),
                false,
                null);
        assertThat(members(8)).containsExactly(nurse, nurse);
        publishDirectly();

        var again = preview("xuat.xlsx", imports.export(scheduleId, target));

        assertThat(again.errors()).isEmpty();
        assertThat(again.canConfirm()).isTrue();
        assertThat(again.newShiftCount() + again.updatedShiftCount() + again.removedStaffCount())
                .isZero();
    }

    @Test
    void Q_513_monthStarted_importRejected_exportStillAllowed() throws Exception {
        long carer = staff(Role.CAREGIVER);
        confirm("a.xlsx", file(List.of(List.of(carer, 9, morning))), false, null);
        publishDirectly();
        clock.setTo(Instant.parse("2031-03-02T00:00:00Z"));
        byte[] bytes = file(List.of(List.of(carer, 9, evening)));

        assertThatThrownBy(() -> preview("b.xlsx", bytes))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("STATE_CHANGED"));
        assertThat(service.scheduleCommands(service.schedules(month, floor).getFirst()))
                .isEmpty();

        for (var who : List.of(floorManager, manager)) {
            current.set(who.user());
            byte[] exported = imports.export(scheduleId, target);
            try (var wb = new ReadableWorkbook(new ByteArrayInputStream(exported))) {
                var rows = wb.getFirstSheet().read();
                assertThat(rows.stream()
                                .anyMatch(r -> r.getCellText(0).equals(Long.toString(carer))
                                        && r.getCellText(10).equalsIgnoreCase(morning)))
                        .isTrue();
            }
        }
    }
}
