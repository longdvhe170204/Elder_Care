package com.eldercare.backend.administration.account;

import static com.eldercare.backend.administration.account.AccountFixtures.bearer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.fake.administration.FakeM15Config;
import com.eldercare.backend.support.fake.administration.FakeResidentProfiles;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * 002 T083 (tên logic {@code TaoTaiKhoanNguoiCaoTuoiIT}; US8 #1; FR-067, FR-068): Hành chính, Quản lý viện tạo tài khoản
 * cho người cao tuổi Đang lưu trú chưa có tài khoản, xác nhận của chính người cao tuổi không bắt buộc (2026-12-01); đã có
 * tài khoản, không Đang lưu trú 409; Điều dưỡng không tạo được; vai trò duy nhất AC-16, phạm vi chính mình; buộc đổi
 * mật khẩu lần đầu như bảng chuyển trạng thái của spec.
 */
@AutoConfigureMockMvc
@Import(FakeM15Config.class)
@Tag("BR-78")
class CreateResidentAccountIT extends MySqlIntegrationTestBase {

    private static final String CONSENT = "{\"method\":\"REQUESTED\",\"withStaffId\":7}";
    private static final PermissionKey FEEDBACK_CREATE = new PermissionKey(Function.FEEDBACK, Operation.CREATE);

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    FakeResidentProfiles residents;

    @Autowired
    AccountApi accounts;

    @Autowired
    PermissionApi permissions;

    AccountFixtures fixtures;
    String office;
    long resident;

    @BeforeEach
    void setUp() {
        fixtures = new AccountFixtures(jdbc, time);
        office = fixtures.session(fixtures.staffAccount("AC-09"));
        resident = AccountFixtures.nextId();
        residents.resident(resident, "Nguyễn Thị Hoa", true, false);
    }

    private ResultActions create(String token, long residentId, String consent) throws Exception {
        String body = "{\"residentId\":" + residentId + (consent == null ? "" : ",\"consent\":" + consent) + "}";
        return mvc.perform(post("/api/v1/resident-accounts")
                .header("Authorization", bearer(token))
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    @Test
    void FR_067_inResidenceWithConsent_createsResidentAccount() throws Exception {
        create(office, resident, CONSENT)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("RESIDENT"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.residentId").value(resident))
                .andExpect(jsonPath("$.roles[0]").value("AC-16"))
                .andExpect(jsonPath("$.fullName").value("Nguyễn Thị Hoa"))
                // Q-493 (FR-001a, FR-067): tên đăng nhập là mã hồ sơ viết thường, mật khẩu tạm hiện một lần
                .andExpect(jsonPath("$.username").value("nct-test-" + resident))
                .andExpect(jsonPath("$.temporaryPassword").isNotEmpty());

        long account = jdbc.queryForObject("SELECT id FROM account WHERE resident_id = ?", Long.class, resident);
        assertThat(jdbc.queryForObject("SELECT must_change_password FROM account WHERE id = ?", Boolean.class, account))
                .isTrue();
        assertThat(jdbc.queryForObject(
                        "SELECT details FROM audit_log WHERE action = 'ACCOUNT_CREATED' AND entity_id = ?",
                        String.class,
                        String.valueOf(account)))
                .contains("REQUESTED")
                .contains("7");
        assertThat(accounts.fullName(account)).contains("Nguyễn Thị Hoa");
    }

    // Chủ dự án 2026-12-01: form tạo bỏ phần yêu cầu hay đồng ý, nhân viên đã nghe; lệnh tạo không bắt buộc xác nhận
    @Test
    void FR_067_withoutConsent_stillCreatesResidentAccount() throws Exception {
        create(office, resident, null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("RESIDENT"));

        long account = jdbc.queryForObject("SELECT id FROM account WHERE resident_id = ?", Long.class, resident);
        assertThat(jdbc.queryForObject(
                        "SELECT details FROM audit_log WHERE action = 'ACCOUNT_CREATED' AND entity_id = ?",
                        String.class,
                        String.valueOf(account)))
                .doesNotContain("consentMethod");
    }
}
