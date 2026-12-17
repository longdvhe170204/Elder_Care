package com.eldercare.backend.common.scheduling;

import static com.tngtech.archunit.lang.conditions.ArchConditions.be;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import java.util.Map;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * FR-010a (Q-306, Q-307): Bộ lập lịch chỉ làm việc nguyên tắc cho phép, không tự sinh bản ghi nghiệp vụ. Mọi việc chạy
 * theo lịch nằm trong một {@link ScheduledJob}, và mỗi job phải có trong {@link #ALLOWED} kèm loại việc được phép.
 * Module thêm job thì thêm dòng ở đây; người xem lại kiểm job đó thuộc loại nào của FR-010a.
 */
@AnalyzeClasses(packages = "com.eldercare.backend", importOptions = ImportOption.DoNotIncludeTests.class)
class SchedulerScopeArchTest {

    /** Job → loại việc FR-010a cho phép. */
    static final Map<String, String> ALLOWED = Map.ofEntries(
            Map.entry(
                    "com.eldercare.backend.billing.scheduling.M11DailyJob",
                    "khung kỳ theo lịch và nhắc chi phí; không lập khoản, bảng người, điều chỉnh hoặc đề nghị mua hộ (010 P-15)"),
            Map.entry(
                    "com.eldercare.backend.billing.balance.scheduling.BalanceStatusJob",
                    "tính tình trạng số dư, báo, nhắc lại; không ghi giao dịch (017 research E-07, Q-306)"),
            Map.entry(
                    "com.eldercare.backend.billing.scheduling.M11HourlyJob",
                    "khung nhắc đề nghị chờ đồng ý; không tự lập đề nghị hay khoản (010 P-15)"),
            Map.entry(
                    "com.eldercare.backend.care.scheduling.CareMinuteJob",
                    "khung chuyển trạng thái theo giờ, nhắc và cảnh báo; không lập công việc (005 C-12)"),
            Map.entry(
                    "com.eldercare.backend.care.scheduling.CareDailyJob",
                    "khung hiệu lực kế hoạch/có mặt và nhắc theo ngày; không lập công việc (005 C-12)"),
            Map.entry(
                    "com.eldercare.backend.common.scheduling.TechnicalDataCleanupJob",
                    "dọn dữ liệu kỹ thuật hết hạn (khóa chống lặp, sự kiện đã giao xong), không phải bản ghi nghiệp vụ (audit F-11, F-12)"),
            Map.entry(
                    "com.eldercare.backend.roombedallocation.scheduling.BedReadinessReminderJob",
                    "nhắc giường Chờ sẵn sàng quá hạn một lần (003 FR-044)"),
            Map.entry(
                    "com.eldercare.backend.roombedallocation.scheduling.VehicleScheduleReminderJob",
                    "nhắc lịch xe Đang dùng quá giờ về một lần, báo chồng lịch kế tiếp; không tạo lịch xe (019 FR-018)"),
            Map.entry(
                    "com.eldercare.backend.roombedallocation.scheduling.AssetReminderJob",
                    "nhắc hạn bảo trì, đăng kiểm, bảo hiểm, gắn dấu quá hạn; không tạo tài sản (019 BR-M03-17)"),
            Map.entry(
                    "com.eldercare.backend.billing.scheduling.ProcurementReminderJob",
                    "nhắc yêu cầu mua sắm quá CFG-M11-08, 09 một lần mỗi lần vào trạng thái, không lập yêu cầu (019 BR-M11-20)"),
            Map.entry(
                    "com.eldercare.backend.roombedallocation.scheduling.AllocationReminderJob",
                    "nhắc dấu phân bổ còn mở theo CFG-M03-02, không lập yêu cầu (003 FR-025a/030/034)"),
            Map.entry(
                    "com.eldercare.backend.roombedallocation.scheduling.FutureAllocationPastStartJob",
                    "cảnh báo phân bổ ban đầu quá giờ dự kiến, không tự bắt đầu (003 FR-023)"),
            Map.entry(
                    "com.eldercare.backend.roombedallocation.scheduling.HoldExpiryJob",
                    "chuyển trạng thái hết hạn giữ hồ sơ chờ và báo hạn giữ người vắng (003 FR-015)"),
            Map.entry(
                    "com.eldercare.backend.administration.approval.scheduling.ApplyDueRequestsJob",
                    "áp dụng yêu cầu đã duyệt khi tới ngày hiệu lực (FR-037)"),
            Map.entry(
                    "com.eldercare.backend.administration.approval.scheduling.RemindPendingRequestsJob",
                    "nhắc, báo (FR-031a)"),
            Map.entry(
                    "com.eldercare.backend.administration.retention.scheduling.ExpiredDataPurgeJob",
                    "loại bỏ dữ liệu hết hạn lưu giữ (FR-051)"),
            Map.entry(
                    "com.eldercare.backend.administration.account.scheduling.MarkInactiveAccountsJob",
                    "tự chuyển trạng thái theo giờ: tài khoản người thân Không hoạt động (002 FR-010)"),
            Map.entry(
                    "com.eldercare.backend.administration.account.scheduling.WarnExpiringLicensesJob",
                    "cảnh báo giấy phép sắp hết hạn; chỉ ghi bảng kỹ thuật chống lặp (002 FR-039)"),
            Map.entry(
                    "com.eldercare.backend.administration.account.scheduling.LockAfterResidencyEndJob",
                    "tự chuyển trạng thái theo giờ: khóa tài khoản người thân sau CFG-M01-04 (002 FR-049)"),
            Map.entry(
                    "com.eldercare.backend.notification.scheduling.M13FastJob",
                    "nhắc, gửi lại, giải phóng giờ yên tĩnh, chuyển nhắc gọi (009 research B-10)"),
            Map.entry(
                    "com.eldercare.backend.notification.scheduling.M13DailyJob",
                    "nhắc liên hệ trực tiếp còn chờ (009 research B-10)"),
            Map.entry(
                    "com.eldercare.backend.notification.scheduling.NotificationStreamHeartbeatJob",
                    "nhịp giữ kết nối luồng thông báo SSE, chỉ gửi dòng chú thích, không ghi dữ liệu (009 research B-05)"),
            Map.entry(
                    "com.eldercare.backend.staffing.scheduling.M09MinuteJob",
                    "chuyển trạng thái theo giờ và nhắc, không lập ca/phân công/bàn giao (008 N-13)"),
            Map.entry(
                    "com.eldercare.backend.staffing.scheduling.M09HourlyJob",
                    "nhắc ca sắp bắt đầu dưới ngưỡng phục vụ (008 N-13)"),
            Map.entry(
                    "com.eldercare.backend.staffing.scheduling.M09DailyJob",
                    "cảnh báo đào tạo và nhắc bộ phận thiếu phụ trách (008 N-13)"),
            Map.entry(
                    "com.eldercare.backend.family.scheduling.M10MinuteJob",
                    "chuyển trạng thái theo giờ (bản ghi đón, ngoại lệ hết hạn, lượt thăm Không đến), nhắc, phản hồi quá hạn; không lập bản ghi (012 F-17)"),
            Map.entry(
                    "com.eldercare.backend.family.scheduling.M10HourlyJob",
                    "nhắc yêu cầu thay đổi quyền chờ xác nhận (012 F-17, CFG-M10-11)"),
            Map.entry(
                    "com.eldercare.backend.family.scheduling.M10MidnightJob",
                    "đếm đêm ở lại để hiển thị và báo 010 qua sự kiện; không lập khoản (012 F-17, Q-306)"),
            Map.entry(
                    "com.eldercare.backend.belongings.scheduling.M12MinuteJob",
                    "chuyển trạng thái theo giờ (xác nhận người nhận khác Hết hạn) và báo Quản lý viện đủ điều kiện duyệt thay; không lập bản ghi (013 K-15)"),
            Map.entry(
                    "com.eldercare.backend.belongings.scheduling.M12DailyJob",
                    "nhắc đồ chưa trả sau trạng thái cuối, đồ đủ hạn lập đề nghị xử lý, nhắc kiểm kê; không lập phiếu, không ghi sự cố (013 K-15)"),
            Map.entry(
                    "com.eldercare.backend.health.scheduling.M06MinuteJob",
                    "xác nhận quá hạn đo lại, chuyển trạng thái lịch đo và ngưỡng; không tạo bản ghi đo (007 FR-017/022, S-21)"),
            Map.entry(
                    "com.eldercare.backend.health.scheduling.M06DailyJob",
                    "nhắc thiếu ngưỡng cá nhân, không lập lịch hoặc công việc (007 FR-025, S-21)"),
            Map.entry(
                    "com.eldercare.backend.incident.scheduling.M05MinuteJob",
                    "leo thang, nhắc, tạm nhận bàn giao, kết thúc theo dõi sau ngã; không lập sự cố/công việc (007 FR-033/034/037/051/084, S-21)"),
            Map.entry(
                    "com.eldercare.backend.medication.scheduling.M07MinuteJob",
                    "việc theo phút m07: quét cửa sổ liều, trễ, bỏ lỡ (006 research D-19)"),
            Map.entry(
                    "com.eldercare.backend.medication.scheduling.M07DailyJob",
                    "việc hàng ngày m07: đối chiếu thuốc, cảnh báo hết hạn đơn (006 research D-19)"),
            Map.entry(
                    "com.eldercare.backend.nutrition.scheduling.M08MinuteJob",
                    "việc theo phút m08: nhắc chốt, bản gán Chờ hiệu lực, món an toàn, suất giữ, giao trễ; không chốt suất, không lập phiếu (011 Q-306, research M-15)"),
            Map.entry(
                    "com.eldercare.backend.nutrition.scheduling.M08DailyJob",
                    "việc hằng ngày m08: thực đơn Đã áp dụng, nhắc CFG-M08-07; không chốt suất, không lập phiếu (011 Q-306, research M-15)"),
            Map.entry(
                    "com.eldercare.backend.admission.scheduling.M02DailyJob",
                    "Báo Quản lý viện lượt vắng dài, dấu quá hạn hợp đồng, quá ngày dự kiến, nhắc Hành chính (004 FR-077, Q-395)"),
            Map.entry(
                    "com.eldercare.backend.resident.scheduling.RetryAllergyChecksJob",
                    "phát lại sự kiện kiểm tra dị ứng; không tạo bản ghi nghiệp vụ (001 BR-M01-12, research H-12)"),
            Map.entry(
                    "com.eldercare.backend.resident.scheduling.TemporaryAbsenceOverdueJob",
                    "cảnh báo Tạm vắng quá hạn trở lại; không tạo bản ghi nghiệp vụ (001 BR-M01-01, FR-050)"),
            Map.entry(
                    "com.eldercare.backend.resident.scheduling.MissingConsentReminderJob",
                    "nhắc Hành chính khi thiếu bản đồng ý; chỉ ghi bảng kỹ thuật nhắc (001 FR-012, T058)"),
            Map.entry(
                    "com.eldercare.backend.resident.scheduling.NotifyPeriodicReassessmentJob",
                    "báo bác sĩ cần đánh giá lại định kỳ; chỉ ghi bảng kỹ thuật chống lặp (001 FR-039, T064)"),
            Map.entry(
                    "com.eldercare.backend.resident.scheduling.AlertOverdueReassessmentJob",
                    "cảnh báo quá hạn đánh giá lại; chỉ ghi bảng kỹ thuật chống lặp (001 FR-041, T064)"),
            Map.entry(
                    "com.eldercare.backend.resident.scheduling.RemindCareLevelChangeRequestJob",
                    "nhắc Hành chính lập yêu cầu đổi mức; chỉ ghi bảng kỹ thuật nhắc (001 FR-036, T064)"),
            Map.entry(
                    "com.eldercare.backend.common.file.UnattachedFileCleanupJob",
                    "dọn tệp tải lên chưa gắn sau 24 giờ; dữ liệu tạm, không phải bản ghi nghiệp vụ (001 research H-13, T004)"));

    private static final DescribedPredicate<JavaClass> LISTED = DescribedPredicate.describe(
            "có trong danh sách job được phép của FR-010a", c -> ALLOWED.containsKey(c.getName()));

    @ArchTest
    static final ArchRule FR_010a_scheduledWorkOnlyInScheduledJobs = methods()
            .that()
            .areAnnotatedWith(Scheduled.class)
            .should()
            .beDeclaredInClassesThat()
            .implement(ScheduledJob.class)
            .because("việc chạy theo lịch phải là một job được xem xét theo FR-010a")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule FR_010a_everyJobIsAnAllowedKind = classes()
            .that()
            .implement(ScheduledJob.class)
            .and()
            .areNotInterfaces()
            .should(be(LISTED))
            .because("Bộ lập lịch không tự sinh bản ghi nghiệp vụ (FR-010a); job mới phải ghi loại việc được phép");
}
