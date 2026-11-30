package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.support.MySqlIntegrationTestBase;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

/**
 * Q-477: danh sách việc của mức (thuộc tính {@code includedTasks} của dịch vụ chăm sóc) là văn bản, mỗi dòng một việc.
 * {@code V004_100}, {@code V900_27} ghép dòng bằng {@code CHAR(10)} không ghi {@code USING}: MySQL coi là chuỗi nhị phân
 * nên cột JSON lưu {@code "base64:type15:…"} và web hiện nguyên chuỗi đó. {@code V004_101} (và {@code V900_28} cho dữ liệu
 * mẫu) giải mã lại thành văn bản; giá trị đã là văn bản thì giữ nguyên.
 */
class Q_477_IncludedTasksTextIT extends MySqlIntegrationTestBase {

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    DataSource dataSource;

    private long service(String name) {
        // Ngừng hiệu lực: mỗi mức chỉ một dịch vụ chăm sóc Hiệu lực (uq_catalog_item_m02_care_level); migration không
        // lọc trạng thái
        jdbc.update(
                "INSERT INTO catalog_item (catalog_type, module, name, status, attributes) VALUES ('M02.SERVICE', 'M02', ?,"
                        + " 'INACTIVE', ?)",
                name,
                M02Sql.attributes("CARE", "tháng", "MONTH", "BASIC"));
        return jdbc.queryForObject(M02Sql.SERVICE_ID, Long.class, name);
    }

    private String tasks(long id) {
        return jdbc.queryForObject(
                "SELECT attributes ->> '$.includedTasks' FROM catalog_item WHERE id = ?", String.class, id);
    }

    @Test
    void Q_477_binaryIncludedTasks_areDecodedToText_textIsKept() {
        long broken = service("Chăm sóc thử nhị phân " + UUID.randomUUID());
        long text = service("Chăm sóc thử văn bản " + UUID.randomUUID());
        // Cùng biểu thức với V004_100
        jdbc.update(
                "UPDATE catalog_item SET attributes = JSON_SET(attributes, '$.includedTasks',"
                        + " CONCAT_WS(CHAR(10), 'Đo chỉ số', 'Nhắc uống thuốc')) WHERE id = ?",
                broken);
        jdbc.update(
                "UPDATE catalog_item SET attributes = JSON_SET(attributes, '$.includedTasks', ?) WHERE id = ?",
                "Tắm\nĐút ăn",
                text);
        assertThat(tasks(broken)).startsWith("base64:type15:");

        new ResourceDatabasePopulator(new ClassPathResource("db/migration/V004_101__included_tasks_text.sql"))
                .execute(dataSource);

        assertThat(tasks(broken)).isEqualTo("Đo chỉ số\nNhắc uống thuốc");
        assertThat(tasks(text)).isEqualTo("Tắm\nĐút ăn");
    }
}
