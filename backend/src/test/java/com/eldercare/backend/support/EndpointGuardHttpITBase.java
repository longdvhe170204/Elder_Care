package com.eldercare.backend.support;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Cơ sở cho test bảo vệ một endpoint qua HTTP: không có phiên đăng nhập thì bị từ chối (401); người đã đăng nhập gọi với
 * tài nguyên không tồn tại hoặc thân rỗng thì nhận lỗi phía người dùng, không bao giờ lỗi máy chủ (5xx).
 */
public abstract class EndpointGuardHttpITBase extends MySqlIntegrationTestBase {

    /** Id không có trong dữ liệu test. */
    protected static final String UNKNOWN_ID = "999999999";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    private String manager;

    @BeforeEach
    void startManagerSession() {
        var users = new TestUsers(jdbc, time);
        manager = TestUsers.bearer(
                users.session(users.staff(Role.NURSING_HOME_MANAGER).accountId()));
    }

    protected void assertUnauthorizedWithoutSession(HttpMethod method, String path) throws Exception {
        int status =
                mvc.perform(request(method, path)).andReturn().getResponse().getStatus();
        assertThat(status).as("%s %s without a session", method, path).isEqualTo(401);
    }

    protected void assertNoServerError(HttpMethod method, String path) throws Exception {
        int status = mvc.perform(request(method, path).header("Authorization", manager))
                .andReturn()
                .getResponse()
                .getStatus();
        assertThat(status).as("%s %s as the manager", method, path).isLessThan(500);
    }

    private static MockHttpServletRequestBuilder request(HttpMethod method, String path) {
        MockHttpServletRequestBuilder builder = MockMvcRequestBuilders.request(method, path);
        if (method != HttpMethod.GET) {
            builder.header("Idempotency-Key", UUID.randomUUID().toString())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}");
        }
        return builder;
    }
}
