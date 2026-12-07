package com.eldercare.backend.common.scheduling;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.common.time.web.TestClockController.TestJob;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;

/**
 * Công tắc chung {@code eldercare.scheduling.enabled} (profile test đặt {@code false}): không job nào chạy theo lịch hay
 * lúc khởi động trong test, kể cả job module thêm sau; test gọi job trực tiếp hoặc qua {@code runJobs} (research R-10).
 * Trước đây mỗi job phải tự ghi {@code cron: "-"} ở profile test, job của m03, m07 quên nên chạy giữa lúc test.
 */
class SchedulingSwitchIT extends MySqlIntegrationTestBase {

    @Autowired
    ApplicationContext context;

    @Test
    void NFR_13_everyRunJobsValue_hasARegisteredJob() {
        List<String> registered = context.getBeansOfType(ScheduledJob.class).values().stream()
                .map(ScheduledJob::name)
                .toList();

        assertThat(registered)
                .as("giá trị runJobs của api-000 phải có job cài")
                .containsAll(Arrays.stream(TestJob.values()).map(Enum::name).toList());
        // BF-16 (chủ dự án duyệt 2026-11-22): job số dư chạy được qua runJobs để test báo sắp hết tiền trên demo
        assertThat(Arrays.stream(TestJob.values()).map(Enum::name))
                .contains("COMPUTE_BALANCE_STATUS", "M12_DAILY", "M12_MINUTE");
        // BF-12 (chủ dự án duyệt 2026-11-24): ba job của 012 (đêm ở lại, nhắc yêu cầu đổi quyền, việc theo phút)
        assertThat(Arrays.stream(TestJob.values()).map(Enum::name))
                .contains("M10_MINUTE", "M10_HOURLY", "M10_MIDNIGHT");
        // Weekly Menu (chủ dự án duyệt 2026-12-07): việc hằng ngày của 011 (áp dụng thực đơn, nhắc chưa có thực đơn)
        assertThat(Arrays.stream(TestJob.values()).map(Enum::name)).contains("M08_DAILY");
    }
}
