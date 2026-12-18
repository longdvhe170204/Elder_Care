package com.eldercare.backend.administration.account;

import static com.eldercare.backend.administration.account.AccountFixtures.bearer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.auditlog.api.dto.Basis;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.family.RelationshipFixtures;
import com.eldercare.backend.family.internal.relationship.persistence.RelationshipHistoryStore;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.fake.administration.FakeM15Config;
import com.eldercare.backend.support.fake.administration.FakeStaffProfiles;
import com.eldercare.backend.support.fake.notification.FakeM13Config;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Q-462 (chủ dự án chốt 2026-11-29, bỏ FR-003): một người một tài khoản. Người vừa là nhân viên vừa là người thân dùng
 * một tài khoản liên kết cả hai hồ sơ; một số điện thoại chỉ thuộc một tài khoản; sau đăng nhập tài khoản có hai loại
 * chọn cổng, quyền tính theo cổng đang chọn; nghỉ việc hoặc hết quan hệ chỉ mất phần tương ứng.
 */
@AutoConfigureMockMvc
@Import({FakeM15Config.class, FakeM13Config.class})
class Q462_OneAccountPerPersonIT extends MySqlIntegrationTestBase {

    private static final String PASSWORD = "matkhau123";
    private static final Basis BASIS = new Basis("Q-462", null, null, null);

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    TransactionTemplate tx;

    @Autowired
    RelationshipHistoryStore history;

    @Autowired
    FakeStaffProfiles staffProfiles;

    @Autowired
    PasswordEncoder encoder;

    @Autowired
    AccountApi accounts;

    @Autowired
    JsonMapper json;

    AccountFixtures fixtures;
    RelationshipFixtures family;
    String office;
    String manager;

    @BeforeEach
    void setUp() {
        fixtures = new AccountFixtures(jdbc, time);
        family = new RelationshipFixtures(
                jdbc, tx, history, time.now().minus(Duration.ofDays(10)).truncatedTo(ChronoUnit.MICROS));
        office = fixtures.session(fixtures.staffAccount("AC-09"));
        manager = fixtures.session(fixtures.staffAccount("AC-01"));
    }

    @Test
    void familyAccountForStaffPhone_linksIntoStaffAccount_loginChoosesPortal_permissionsFollowPortal()
            throws Exception {
        String phone = phone();
        long nurse = nurse(phone);
        long member = family.familyMember("Chị Lan", phone);
        family.relate(member, AccountFixtures.nextId(), 1, false, false);

        createFamily(member, phone)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(nurse))
                .andExpect(jsonPath("$.type").value("STAFF"))
                .andExpect(jsonPath("$.familyMemberId").value(member))
                .andExpect(jsonPath("$.roles").value(containsInAnyOrder("AC-04", "AC-10")))
                .andExpect(jsonPath("$.linkedToExistingAccount").value(true))
                .andExpect(jsonPath("$.temporaryPassword").doesNotExist());
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM account WHERE family_member_id = ?", Integer.class, member))
                .isOne();

        String username = fixtures.password(nurse, PASSWORD, encoder);
        JsonNode login = json.readTree(mvc.perform(AccountFixtures.login(
                        username, PASSWORD, "MOBILE_APP", UUID.randomUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.portals").value(containsInAnyOrder("STAFF", "FAMILY_MEMBER")))
                .andExpect(jsonPath("$.user.portal").doesNotExist())
                .andReturn()
                .getResponse()
                .getContentAsString());
        String token = bearer(login.get("token").asString());

        // Chưa chọn cổng: chỉ đọc /me, chọn cổng, đăng xuất
        mvc.perform(get("/api/v1/me/permissions").header("Authorization", token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("PORTAL_REQUIRED"));
        mvc.perform(get("/api/v1/me").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles.length()").value(0));

        // Cổng người thân: chỉ vai trò Người thân, không có hồ sơ nhân viên, kênh app người thân
        portal(token, "FAMILY_MEMBER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("FAMILY_MEMBER"))
                .andExpect(jsonPath("$.portal").value("FAMILY_MEMBER"))
                .andExpect(jsonPath("$.roles").value(containsInAnyOrder("AC-10")))
                .andExpect(jsonPath("$.staffId").doesNotExist());
        assertThat(jdbc.queryForObject(
                        "SELECT channel FROM login_session WHERE account_id = ? AND ended_at IS NULL",
                        String.class,
                        nurse))
                .isEqualTo("FAMILY_APP");
        mvc.perform(get("/api/v1/me/permissions").header("Authorization", token))
                .andExpect(status().isOk());
        contact(token, phone).andExpect(status().isForbidden());

        // Đổi sang cổng nhân viên không cần đăng nhập lại
        portal(token, "STAFF")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("STAFF"))
                .andExpect(jsonPath("$.roles").value(containsInAnyOrder("AC-04")))
                .andExpect(jsonPath("$.staffId").value(fixtures.staffId(nurse)));
    }

    /** Chủ dự án 2026-12-19 (sửa Q-305; Q-365): web chỉ dành cho cổng nhân viên. */
    @Test
    void web_refusesFamilyAndResident_dualAccountOnlyStaffPortal() throws Exception {
        String phone = phone();
        long member = family.familyMember("Chị Thu", phone);
        family.relate(member, AccountFixtures.nextId(), 1, false, false);
        long familyAccount = fixtures.familyAccount(member);
        String familyName = fixtures.password(familyAccount, PASSWORD, encoder);
        web(familyName, "sai-mat-khau1")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("LOGIN_FAILED"));
        web(familyName, PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("WEB_NOT_ALLOWED"));
        mvc.perform(AccountFixtures.login(
                        familyName, PASSWORD, "MOBILE_APP", UUID.randomUUID().toString()))
                .andExpect(status().isOk());

        long resident = fixtures.residentAccount(AccountFixtures.nextId());
        web(fixtures.password(resident, PASSWORD, encoder), PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("WEB_NOT_ALLOWED"));

        // Phiên web của người thân mở từ trước không còn dùng được; phiên app vẫn dùng được
        String old = bearer(fixtures.session(familyAccount));
        mvc.perform(get("/api/v1/me").header("Authorization", old)).andExpect(status().isOk());
        jdbc.update(
                "UPDATE login_session SET channel = 'WEB' WHERE account_id = ? AND ended_at IS NULL", familyAccount);
        mvc.perform(get("/api/v1/me").header("Authorization", old)).andExpect(status().isUnauthorized());

        long nurse = nurse(phone());
        combine(nurse, family.familyMember("Chị Hà", phone()));
        Cookie cookie = web(fixtures.password(nurse, PASSWORD, encoder), PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.portals").value(containsInAnyOrder("STAFF")))
                .andExpect(jsonPath("$.user.portal").value("STAFF"))
                .andExpect(jsonPath("$.user.roles").value(containsInAnyOrder("AC-04")))
                .andReturn()
                .getResponse()
                .getCookies()[0];
        mvc.perform(get("/api/v1/me").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.portals").value(containsInAnyOrder("STAFF")))
                .andExpect(jsonPath("$.roles").value(containsInAnyOrder("AC-04")));
        mvc.perform(put("/api/v1/me/portal")
                        .cookie(cookie)
                        .header("X-Requested-From", "web")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"portal\":\"FAMILY_MEMBER\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("PORTAL_NOT_AVAILABLE"));
    }

    private ResultActions web(String username, String password) throws Exception {
        return mvc.perform(AccountFixtures.login(
                username, password, "WEB", UUID.randomUUID().toString()));
    }

    @Test
    void singlePortalAccount_needsNoChoice_cannotPickOtherPortal() throws Exception {
        long nurse = nurse(phone());
        String username = fixtures.password(nurse, PASSWORD, encoder);
        JsonNode login = json.readTree(mvc.perform(AccountFixtures.login(
                        username, PASSWORD, "MOBILE_APP", UUID.randomUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.portals").value(containsInAnyOrder("STAFF")))
                .andExpect(jsonPath("$.user.portal").value("STAFF"))
                .andReturn()
                .getResponse()
                .getContentAsString());
        String token = bearer(login.get("token").asString());
        mvc.perform(get("/api/v1/me/permissions").header("Authorization", token))
                .andExpect(status().isOk());
        portal(token, "FAMILY_MEMBER")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("PORTAL_NOT_AVAILABLE"));
    }

    @Test
    void staffAccountForFamilyPhone_linksIntoFamilyAccount() throws Exception {
        String phone = phone();
        long member = family.familyMember("Anh Minh", phone);
        family.relate(member, AccountFixtures.nextId(), 1, false, false);
        long familyAccount = fixtures.familyAccount(member);
        long staffId = AccountFixtures.nextId();
        staffProfiles.staff(staffId, Role.CAREGIVER).phone(staffId, phone);

        createStaff(staffId, "AC-05")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(familyAccount))
                .andExpect(jsonPath("$.type").value("STAFF"))
                .andExpect(jsonPath("$.staffId").value(staffId))
                .andExpect(jsonPath("$.familyMemberId").value(member))
                .andExpect(jsonPath("$.roles").value(containsInAnyOrder("AC-05", "AC-10")))
                .andExpect(jsonPath("$.linkedToExistingAccount").value(true));
    }

    @Test
    void phoneOfAnotherAccount_isRefused_onCreateAndOnContactChange() throws Exception {
        // Hai người thân khác hồ sơ cùng số: hồ sơ thứ hai không tạo được tài khoản
        String familyPhone = phone();
        long first = family.familyMember("Người thứ nhất", familyPhone);
        fixtures.familyAccount(first);
        long second = family.familyMember("Người thứ hai", familyPhone);
        family.relate(second, AccountFixtures.nextId(), 1, false, false);
        createFamily(second, familyPhone)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("PHONE_IN_USE"));

        // Hồ sơ nhân viên trùng số tài khoản nhân viên khác
        String staffPhone = phone();
        nurse(staffPhone);
        long otherStaff = AccountFixtures.nextId();
        staffProfiles.staff(otherStaff, Role.CAREGIVER).phone(otherStaff, staffPhone);
        createStaff(otherStaff, "AC-05")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("PHONE_IN_USE"));

        // Nhân viên tự đổi số sang số của tài khoản khác
        long nurse = nurse(phone());
        fixtures.password(nurse, PASSWORD, encoder);
        contact(bearer(fixtures.session(nurse)), familyPhone)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("PHONE_IN_USE"));

        // Kiểm cho 008, 012: hồ sơ đã có tài khoản thì bị chặn; hồ sơ chưa có tài khoản thì không
        assertThatThrownBy(() -> accounts.requireFamilyPhoneAvailable(first, staffPhone))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", "PHONE_IN_USE");
        accounts.requireFamilyPhoneAvailable(first, familyPhone);
        accounts.requireFamilyPhoneAvailable(second, staffPhone);
        assertThatThrownBy(() -> accounts.requireStaffPhoneAvailable(fixtures.staffId(nurse), familyPhone))
                .isInstanceOf(BusinessException.class);
        accounts.requireStaffPhoneAvailable(otherStaff, familyPhone);
    }

    @Test
    void combinedAccount_losesOnlyThePartThatEnds_locksWhenBothGone() throws Exception {
        String phone = phone();
        long account = nurse(phone);
        long staffId = fixtures.staffId(account);
        long member = family.familyMember("Chị Hoa", phone);
        long relationship = family.relate(member, AccountFixtures.nextId(), 1, false, false);
        combine(account, member);
        String staffSession = bearer(fixtures.session(account));
        portal(staffSession, "STAFF").andExpect(status().isOk());

        // Nghỉ việc: còn cổng người thân, mất vai trò nhân viên, phiên cổng nhân viên kết thúc
        tx.executeWithoutResult(s -> accounts.lockOnResignation(staffId, BASIS));
        assertThat(accountStatus(account)).isEqualTo("ACTIVE");
        assertThat(openRoles(account)).containsExactly("AC-10");
        mvc.perform(get("/api/v1/me").header("Authorization", staffSession)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/me").header("Authorization", bearer(fixtures.session(account))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.portals").value(containsInAnyOrder("FAMILY_MEMBER")))
                .andExpect(jsonPath("$.portal").value("FAMILY_MEMBER"));

        // Hết quan hệ sau đó: mất cả hai phần thì Đã khóa
        family.end(relationship, time.now());
        tx.executeWithoutResult(s -> accounts.recheckFamilyMember(member, BASIS));
        assertThat(accountStatus(account)).isEqualTo("LOCKED");
    }

    @Test
    void combinedAccount_relationshipEnds_keepsStaffPart() throws Exception {
        String phone = phone();
        long account = nurse(phone);
        long member = family.familyMember("Chị Mai", phone);
        long relationship = family.relate(member, AccountFixtures.nextId(), 1, false, false);
        combine(account, member);

        family.end(relationship, time.now());
        tx.executeWithoutResult(s -> accounts.recheckFamilyMember(member, BASIS));
        assertThat(accountStatus(account)).isEqualTo("ACTIVE");
        assertThat(openRoles(account)).containsExactly("AC-04");
    }

    // --- Dựng dữ liệu ------------------------------------------------------------------------------------------

    /** Tài khoản Điều dưỡng có hồ sơ nhân viên (bản giả) mang số đã cho; trả id tài khoản. */
    private long nurse(String phone) {
        long account = fixtures.staffAccount("AC-04");
        long staffId = fixtures.staffId(account);
        staffProfiles.staff(staffId, Role.NURSING_STAFF).phone(staffId, phone);
        return account;
    }

    /** Gắn hồ sơ người thân vào tài khoản nhân viên trực tiếp trong cơ sở dữ liệu (như sau khi gộp). */
    private void combine(long account, long member) {
        jdbc.update("UPDATE account SET family_member_id = ? WHERE id = ?", member, account);
        jdbc.update(
                "INSERT INTO permission_assignment (kind, applies_to, account_id, role, effective_from, reason)"
                        + " VALUES ('ROLE_ASSIGNMENT', 'ACCOUNT', ?, 'AC-10', ?, 'Test')",
                account,
                LocalDateTime.ofInstant(time.now().minus(Duration.ofDays(1)), ZoneOffset.UTC));
    }

    private String accountStatus(long account) {
        return jdbc.queryForObject("SELECT status FROM account WHERE id = ?", String.class, account);
    }

    private List<String> openRoles(long account) {
        return jdbc.queryForList(
                "SELECT role FROM permission_assignment WHERE kind = 'ROLE_ASSIGNMENT' AND account_id = ?"
                        + " AND effective_to IS NULL ORDER BY role",
                String.class,
                account);
    }

    /** Số ngẫu nhiên: schema test giữ dữ liệu qua các lần chạy, số lặp lại sẽ trùng tài khoản cũ. */
    private static String phone() {
        return "09" + String.format("%08d", ThreadLocalRandom.current().nextInt(100_000_000));
    }

    private ResultActions createFamily(long member, String phone) throws Exception {
        return mvc.perform(post("/api/v1/family-accounts")
                .header("Authorization", bearer(office))
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"familyMemberId\":" + member + ",\"username\":\"q462-family-" + member
                        + "\",\"verification\":{\"method\":\"CALLBACK_REGISTERED_NUMBER\",\"calledPhoneNumber\":\""
                        + phone + "\"}}"));
    }

    private ResultActions createStaff(long staffId, String role) throws Exception {
        return mvc.perform(post("/api/v1/accounts")
                .header("Authorization", bearer(manager))
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"staffId\":" + staffId + ",\"username\":\"q462-staff-" + staffId + "\",\"roles\":[\"" + role
                        + "\"]}"));
    }

    private ResultActions portal(String token, String portal) throws Exception {
        return mvc.perform(put("/api/v1/me/portal")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"portal\":\"" + portal + "\"}"));
    }

    private ResultActions contact(String token, String phone) throws Exception {
        return mvc.perform(put("/api/v1/me/contact")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"" + PASSWORD + "\",\"phoneNumber\":\"" + phone + "\"}"));
    }
}
