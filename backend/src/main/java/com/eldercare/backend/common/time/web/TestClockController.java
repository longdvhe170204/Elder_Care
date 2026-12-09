package com.eldercare.backend.common.time.web;

import com.eldercare.backend.common.scheduling.ScheduledJob;
import com.eldercare.backend.common.time.TestClockControl;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** {@code /api/v1/testing/clock} theo contracts/api-000.yaml, chỉ có ở profile test, demo (NFR-13). */
@RestController
@Profile({"test", "demo"})
@RequestMapping("/api/v1/testing/clock")
public class TestClockController {

    private final TestClockControl clock;
    private final List<ScheduledJob> jobs;

    public TestClockController(TestClockControl clock, List<ScheduledJob> jobs) {
        this.clock = clock;
        this.jobs = jobs;
    }

    @GetMapping
    public ClockResponse read() {
        return current();
    }

    @PostMapping
    public ClockResponse change(@RequestBody ClockRequest request) {
        List<ScheduledJob> toRun = new ArrayList<>();
        if (request.runJobs() != null) {
            for (TestJob requested : request.runJobs()) {
                // Job áp dụng yêu cầu, nhắc yêu cầu (000 T093, T094) đăng ký khi cài; chưa có thì 422
                toRun.add(jobs.stream()
                        .filter(job -> job.name().equals(requested.name()))
                        .findFirst()
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.UNPROCESSABLE_CONTENT, "Job chưa được cài: " + requested)));
            }
        }
        if (request.setTo() != null) {
            clock.setTo(request.setTo().toInstant());
        }
        if (request.advanceBy() != null) {
            clock.advanceBy(Duration.parse(request.advanceBy()));
        }
        // Chạy sau khi đặt giờ, theo thứ tự yêu cầu
        toRun.forEach(ScheduledJob::runNow);
        return current();
    }

    private ClockResponse current() {
        return new ClockResponse(OffsetDateTime.ofInstant(clock.instant(), clock.getZone()), clock.isSimulated());
    }

    public record ClockRequest(OffsetDateTime setTo, String advanceBy, List<TestJob> runJobs) {}

    /** Job chạy ngay theo yêu cầu của test (contracts/api-000.yaml). */
    public enum TestJob {
        APPLY_DUE_REQUESTS,
        REMIND_PENDING_REQUESTS,
        PURGE_EXPIRED_DATA,
        MARK_INACTIVE_ACCOUNTS,
        WARN_EXPIRING_LICENSES,
        LOCK_AFTER_RESIDENCY_END,
        // Hai job của M13 (009 T010; chủ dự án duyệt 2026-10-22)
        M13_FAST,
        M13_DAILY,
        // Bảy job của M01 (001 T004, T031, T051, T058, T064; chủ dự án duyệt 2026-10-23)
        CLEAN_UNATTACHED_FILES,
        RETRY_ALLERGY_CHECKS,
        TEMPORARY_ABSENCE_OVERDUE,
        MISSING_CONSENT_REMINDER,
        NOTIFY_PERIODIC_REASSESSMENT,
        ALERT_OVERDUE_REASSESSMENT,
        REMIND_CARE_LEVEL_CHANGE_REQUEST,
        // Hai job của M03 (003 FR-015, FR-023, research G-09; chủ dự án duyệt 2026-10-26)
        EXPIRE_BED_HOLDS,
        REPORT_FUTURE_ALLOCATION_PAST_START,
        // Dọn dữ liệu kỹ thuật (audit cơ sở dữ liệu F-11, F-12; chủ dự án duyệt 2026-10-30)
        CLEAN_TECHNICAL_DATA,
        // Ba job nhắc của 019 (019 T025; chủ dự án duyệt 2026-11-07)
        REMIND_PROCUREMENT_REQUESTS,
        REMIND_ASSET_DUE_DATES,
        REMIND_VEHICLE_SCHEDULES,
        // Job số dư của 017 (tính tình trạng, báo sắp hết tiền, nhắc; chủ dự án duyệt 2026-11-22, test BF-16)
        COMPUTE_BALANCE_STATUS,
        // Hai job của M12 (nhắc đồ chưa trả, kiểm kê; hạn xác nhận người nhận khác; chủ dự án duyệt 2026-11-23, test
        // BF-14)
        M12_DAILY,
        M12_MINUTE,
        // Ba job của M10 (đêm người thân ở lại, nhắc yêu cầu đổi quyền, việc theo phút; chủ dự án duyệt 2026-11-24,
        // test BF-12)
        M10_MINUTE,
        M10_HOURLY,
        M10_MIDNIGHT,
        // Job hằng ngày của M02 (gồm dấu "quá ngày dự kiến" của hồ sơ kết thúc lưu trú, FR-066a; E thêm 2026-12-05)
        M02_DAILY,
        // Việc hằng ngày của M08 (thực đơn Công bố → Đã áp dụng, nhắc chưa có thực đơn; chủ dự án duyệt 2026-12-07,
        // test
        // Weekly Menu)
        M08_DAILY
    }

    public record ClockResponse(OffsetDateTime now, boolean simulated) {}
}
