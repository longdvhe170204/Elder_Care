package com.eldercare.backend.staffing;

import static org.assertj.core.api.Assertions.*;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.document.ExcelDocument;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.*;
import com.eldercare.backend.support.SwitchableUserConfig;
import com.eldercare.backend.support.fake.notification.FakeM13Config;
import com.eldercare.backend.support.fake.notification.FakeSmsProvider;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

/** T046: đọc lại file, nguyên tử, trùng mọi trạng thái, giới hạn và hiệu năng. */
@Import({SwitchableUserConfig.class, FakeM13Config.class})
class StaffImportIT extends MySqlIntegrationTestBase {
    static final String MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    static final List<String> HEADERS =
            List.of("Họ tên", "Chức danh", "Số điện thoại", "Ngày bắt đầu làm việc", "Chuyên môn", "Email", "Bộ phận");

    @Autowired
    FakeSmsProvider sms;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    SwitchableUser current;

    @Autowired
    ApplicationContext context;

    @Autowired
    JsonMapper json;

    private String phone;
    private long actor;

    @BeforeEach
    void setup() {
        var u = new TestUsers(jdbc, time).staff(Role.NURSING_HOME_MANAGER);
        current.set(u.user());
        actor = u.accountId();
        // Tài khoản giả của TestUsers có staff_id không kèm hồ sơ: đẩy AUTO_INCREMENT của hồ sơ lên trên mọi staff_id
        // đã dùng để tài khoản tạo kèm import (Q-473) không trùng, rồi cho bộ đếm vượt qua các id import sẽ dùng.
        long reserved = 1
                + jdbc.queryForObject(
                        "SELECT GREATEST(COALESCE((SELECT MAX(staff_id) FROM account),0),"
                                + "COALESCE((SELECT MAX(id) FROM staff_profile),0))",
                        Long.class);
        jdbc.update(
                "INSERT INTO staff_profile(id,full_name,position) VALUES (?,'[import giữ chỗ]','Bảo vệ')", reserved);
        while (TestUsers.nextId() <= reserved + 100) {
            /* chừa id cho hồ sơ import */
        }
        phone = nextPhone();
    }

    private static String nextPhone() {
        return String.format("0%09d", TestUsers.nextId() % 1000000000L);
    }

    private Object service() throws Exception {
        return context.getBean(
                Class.forName("com.eldercare.backend.staffing.internal.staff.service.StaffImportService"));
    }

    private Map<?, ?> call(String method, byte[] file) throws Exception {
        if (method.equals("confirm")) return confirm(file, false);
        return json.convertValue(
                ReflectionTestUtils.invokeMethod(service(), method, "nhan-vien.xlsx", MIME, file), Map.class);
    }

    private Map<?, ?> confirm(byte[] file, boolean sendSms) throws Exception {
        return json.convertValue(
                ReflectionTestUtils.invokeMethod(service(), "confirm", "nhan-vien.xlsx", MIME, file, sendSms),
                Map.class);
    }

    static byte[] file(List<? extends List<?>> rows) {
        var excel = new ExcelDocument();
        excel.sheet("NhanVien")
                .table(
                        HEADERS.stream()
                                .map(h -> new ExcelDocument.Column(h, ExcelDocument.Format.TEXT))
                                .toList(),
                        rows);
        return excel.toBytes();
    }

    private List<?> row(String phone) {
        return Arrays.asList("[Nhân viên import]", "Điều dưỡng", phone, "25/10/2026", null, null, "Y tế");
    }

    private static List<?> line(String position, String phone, String department) {
        return Arrays.asList("[Nhân viên import Q-473]", position, phone, "25/10/2026", null, null, department);
    }

    private int count() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM staff_profile", Integer.class);
    }

    @Test
    void FR_001b_confirmRevalidatesAndCreatesZeroProfilesIfPhoneBecameDuplicate() throws Exception {
        var bytes = file(List.of(row(phone)));
        assertThat(call("preview", bytes).get("canConfirm")).isEqualTo(true);
        long existing = AssignmentFixtures.insert(
                jdbc,
                "INSERT INTO staff_profile(full_name,position,normalized_phone,status) VALUES ('[Đã nghỉ việc]','Điều dưỡng',?,'RESIGNED')",
                phone);
        int before = count();
        assertThatThrownBy(() -> call("confirm", bytes))
                .satisfies(e -> assertThat(e.getClass().getSimpleName()).isEqualTo("StaffImportRejected"));
        assertThat(count()).isEqualTo(before);
        var errors = (List<Map<String, Object>>) call("preview", bytes).get("errors");
        assertThat(((Number) errors.getFirst().get("duplicateStaffId")).longValue())
                .isEqualTo(existing);
    }

    @Test
    void Q_473_confirmCreatesAccountsForSystemPositionsAndReturnsTemporaryPasswordsOnce() throws Exception {
        String doctor = nextPhone();
        String driver = nextPhone();
        var result = call("confirm", file(List.of(line("Bác sĩ", doctor, "Y tế"), line("Lái xe", driver, null))));
        var accounts = (List<Map<String, Object>>) result.get("accounts");
        assertThat(accounts).hasSize(1);
        var created = accounts.getFirst();
        assertThat(created.get("rowNumber")).isEqualTo(2);
        assertThat(created.get("username")).isEqualTo(doctor);
        String password = (String) created.get("temporaryPassword");
        assertThat(password).isNotBlank();
        long doctorId = ((Number) created.get("staffId")).longValue();
        long accountId = jdbc.queryForObject(
                "SELECT id FROM account WHERE username=? AND staff_id=? AND must_change_password",
                Long.class,
                doctor,
                doctorId);
        assertThat(jdbc.queryForList(
                        "SELECT role FROM permission_assignment WHERE account_id=?", String.class, accountId))
                .contains(Role.DOCTOR.code());
        assertThat(jdbc.queryForObject(
                        "SELECT c.name FROM staff_department d JOIN catalog_item c ON c.id=d.department_id"
                                + " WHERE d.staff_id=? AND d.ends_at IS NULL",
                        String.class,
                        doctorId))
                .isEqualTo("Y tế");
        long driverId =
                jdbc.queryForObject("SELECT id FROM staff_profile WHERE normalized_phone=?", Long.class, driver);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM account WHERE staff_id=?", Integer.class, driverId))
                .isZero();
        // Không bảng nào giữ mật khẩu tạm dạng rõ (nhật ký lần import, tạo tài khoản)
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM audit_log WHERE CAST(data_after AS CHAR) LIKE ?",
                        Integer.class,
                        "%" + password + "%"))
                .isZero();
    }

    /** Góp ý 2026-12-06: file mật khẩu là .xlsx, ô chữ nên tên đăng nhập là số điện thoại giữ số 0 đầu. */
    @Test
    void Q_473_confirmReturnsAccountsFileWithTextCells() throws Exception {
        sms.reset();
        String doctor = nextPhone(), driver = nextPhone();
        var result = confirm(file(List.of(line("Bác sĩ", doctor, "Y tế"), line("Lái xe", driver, null))), true);
        var account = ((List<Map<String, Object>>) result.get("accounts")).getFirst();
        var rows = accountsFile(
                result, List.of("Dòng", "Họ tên", "Chức danh", "Tên đăng nhập", "Mật khẩu tạm", "Tin nhắn"));
        assertThat(rows).hasSize(1);
        var row = rows.getFirst();
        assertThat(row.text("Họ tên")).isEqualTo("[Nhân viên import Q-473]");
        assertThat(row.text("Chức danh")).isEqualTo("Bác sĩ");
        assertThat(row.text("Tên đăng nhập")).isEqualTo(doctor).startsWith("0");
        assertThat(row.text("Mật khẩu tạm")).isEqualTo(account.get("temporaryPassword"));
        assertThat(row.text("Tin nhắn")).isEqualTo("Đã gửi");
    }

    /** Người thân đã có tài khoản, cùng số với nhân viên sắp thêm (Q-462). */
    private long familyAccount(String phone) {
        long member = AssignmentFixtures.insert(
                jdbc,
                "INSERT INTO family_member(full_name,phone_number,created_by,created_at)"
                        + " VALUES ('[Người thân trùng số]',?,1,UTC_TIMESTAMP(6))",
                phone);
        return new TestUsers(jdbc, time).family(member).accountId();
    }

    @Test
    void Q_462_linkedFamilyAccountSendsNothingOthersStillSent() throws Exception {
        sms.reset();
        String linked = nextPhone(), fresh = nextPhone();
        long familyAccount = familyAccount(linked);
        var result = confirm(file(List.of(line("Bác sĩ", linked, "Y tế"), line("Bác sĩ", fresh, "Y tế"))), true);
        var accounts = (List<Map<String, Object>>) result.get("accounts");
        assertThat(((Number) accounts.getFirst().get("accountId")).longValue()).isEqualTo(familyAccount);
        assertThat(accounts.getFirst().get("temporaryPassword")).isNull();
        assertThat(accounts.getFirst().get("smsSent")).isEqualTo(false);
        assertThat(accounts.getLast().get("smsSent")).isEqualTo(true);
        assertThat(sms.sent()).extracting(FakeSmsProvider.SentSms::phoneNumber).containsExactly(fresh);
    }

    @Test
    void Q_473_noAccountCreatedHasNoAccountsFile() throws Exception {
        assertThat(confirm(file(List.of(line("Lái xe", nextPhone(), null))), false)
                        .get("accountsFile"))
                .isNull();
    }

    private static List<com.eldercare.backend.common.document.ExcelRow> accountsFile(
            Map<?, ?> result, List<String> headers) {
        assertThat(result.get("accountsFile")).isNotNull();
        return ExcelDocument.read((byte[]) result.get("accountsFile"), headers, 500);
    }

    @Test
    void Q_473_previewReportsDepartmentErrorsAndCreatesNothing() throws Exception {
        var rows = List.of(
                line("Điều dưỡng", nextPhone(), null),
                line("Điều dưỡng", nextPhone(), "Không có bộ phận này"),
                line("Bảo vệ", nextPhone(), null),
                line("Quản lý viện", nextPhone(), "Y tế"));
        int before = count();
        var preview = call("preview", file(rows));
        assertThat(preview.get("canConfirm")).isEqualTo(false);
        var errors = ((List<Map<String, Object>>) preview.get("errors"))
                .stream()
                        .map(e -> e.get("rowNumber") + ":" + e.get("column") + ":" + e.get("errorCode"))
                        .toList();
        assertThat(errors)
                .contains(
                        "2:department:DEPARTMENT_REQUIRED",
                        "3:department:DEPARTMENT_NOT_FOUND",
                        "5:department:DEPARTMENT_NOT_ALLOWED");
        // màn "Các lỗi cần sửa" đọc theo thứ tự dòng của file
        var rowNumbers = ((List<Map<String, Object>>) preview.get("errors"))
                .stream().map(e -> ((Number) e.get("rowNumber")).intValue()).toList();
        assertThat(rowNumbers).isSorted();
        var first = ((List<Map<String, Object>>) preview.get("rows")).getFirst();
        assertThat(first.get("createsAccount")).isEqualTo(true);
        assertThat(count()).isEqualTo(before);
    }

    @Test
    void Q_474_confirmSendsEachCreatedAccountAfterSave() throws Exception {
        sms.reset();
        String doctor = nextPhone(), driver = nextPhone();
        var result = confirm(file(List.of(line("Bác sĩ", doctor, "Y tế"), line("Lái xe", driver, null))), true);
        var accounts = (List<Map<String, Object>>) result.get("accounts");
        assertThat(accounts).hasSize(1);
        assertThat(accounts.getFirst().get("smsSent")).isEqualTo(true);
        var sent =
                sms.sent().stream().filter(s -> s.phoneNumber().equals(doctor)).toList();
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().content()).contains(doctor).contains((String)
                accounts.getFirst().get("temporaryPassword"));
        assertThat(sms.sent().stream().filter(s -> s.phoneNumber().equals(driver)))
                .isEmpty();
    }

    @Test
    void Q_474_confirmWithoutSendingOrWithRowErrorsSendsNothing() throws Exception {
        sms.reset();
        var quiet = confirm(file(List.of(line("Điều dưỡng", nextPhone(), "Y tế"))), false);
        assertThat(((List<Map<String, Object>>) quiet.get("accounts"))
                        .getFirst()
                        .get("smsSent"))
                .isEqualTo(false);
        assertThatThrownBy(() -> confirm(file(List.of(line("Điều dưỡng", nextPhone(), null))), true))
                .satisfies(e -> assertThat(e.getClass().getSimpleName()).isEqualTo("StaffImportRejected"));
        assertThat(sms.sent()).isEmpty();
    }
}
