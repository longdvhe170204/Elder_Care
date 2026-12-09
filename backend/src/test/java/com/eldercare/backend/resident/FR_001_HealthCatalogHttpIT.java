package com.eldercare.backend.resident;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Danh mục sức khỏe của hồ sơ người cao tuổi qua HTTP: đọc được danh sách, mỗi mục có tên; loại danh mục không tồn tại
 * trả 404; không có phiên đăng nhập thì bị từ chối.
 */
@AutoConfigureMockMvc
class FR_001_HealthCatalogHttpIT extends MySqlIntegrationTestBase {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    String token;

    @BeforeEach
    void prepare() {
        var users = new TestUsers(jdbc, time);
        token = TestUsers.bearer(
                users.session(users.staff(Role.NURSING_HOME_MANAGER).accountId()));
    }

    @Test
    void FR_001_allergenCatalogListsNamedItems() throws Exception {
        mvc.perform(get("/api/v1/catalogs/allergens").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(!@.name)]").isEmpty());
    }

    @Test
    void FR_001_careLevelCatalogHasThreeFixedLevels() throws Exception {
        mvc.perform(get("/api/v1/catalogs/care-levels").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void FR_001_unknownCatalogTypeIsNotFound() throws Exception {
        mvc.perform(get("/api/v1/catalogs/unknown-type").header("Authorization", token))
                .andExpect(status().isNotFound());
    }

    @Test
    void FR_001_catalogRequiresASession() throws Exception {
        mvc.perform(get("/api/v1/catalogs/allergens")).andExpect(status().isUnauthorized());
    }
}
