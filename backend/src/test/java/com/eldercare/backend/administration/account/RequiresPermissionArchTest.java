package com.eldercare.backend.administration.account;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.ScopeApi;
import com.eldercare.backend.common.data.BusinessCommand;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.Map;

/**
 * 002 T015 (BR-M15-01, FR-041, FR-035a; research A-04): mọi lệnh nghiệp vụ ({@code @BusinessCommand}) có
 * {@code @RequiresPermission}, trừ lệnh trong {@link #SELF_CHECKED} (khóa quyền chỉ biết lúc chạy hoặc quy tắc riêng,
 * lệnh tự kiểm và ghi lý do ở đây). "Endpoint ghi" của tasks hiểu là lệnh mà endpoint gọi: endpoint ghi gọi lệnh
 * nghiệp vụ nên kiểm ở tầng lệnh (chủ dự án chọn, 2026-10-20). Lệnh nghiệp vụ không gọi trực tiếp
 * {@code ScopeApi.historyFilter} (bộ lọc lịch sử chỉ cho tra cứu, FR-035a).
 */
@AnalyzeClasses(packages = "com.eldercare.backend", importOptions = ImportOption.DoNotIncludeTests.class)
class RequiresPermissionArchTest {

    /** Lệnh tự kiểm quyền: {@code Lớp.phươngThức} → cách kiểm. Thêm dòng thì người xem lại kiểm lệnh có tự kiểm thật. */
    static final Map<String, String> SELF_CHECKED = Map.ofEntries(
            Map.entry(
                    "com.eldercare.backend.roombedallocation.internal.allocation.service.AllocationCommands.create",
                    "PermissionApi.hasPermission (BED_ALLOCATION, CREATE) trên giường kèm tầng của giường; 003 BR-M03-20"),
            Map.entry(
                    "com.eldercare.backend.roombedallocation.internal.allocation.service.AllocationCommands.cancel",
                    "PermissionApi.hasPermission (BED_ALLOCATION, UPDATE) trên giường kèm tầng của giường; 003 FR-023"),
            Map.entry(
                    "com.eldercare.backend.roombedallocation.internal.allocation.service.BedTransferService.transfer",
                    "PermissionApi.hasPermission (BED_ALLOCATION, CREATE) trên giường đi và giường đến kèm tầng; 003 UC-21"),
            Map.entry(
                    "com.eldercare.backend.roombedallocation.internal.isolation.service.ControlledTransferService.transfer",
                    "PermissionApi.hasPermission (BED_ALLOCATION, CREATE) trên giường đi và giường đến kèm tầng; 003 FR-010"),
            Map.entry(
                    "com.eldercare.backend.nutrition.internal.catalog.service.DishService.command",
                    "PermissionApi.hasPermission DISH_MENU: UPDATE cho lệnh của Nhân viên bếp, APPROVE cho lệnh của Bác sĩ,"
                            + " ngừng hiệu lực một trong hai (bảng trạng thái món, Q-308); 011 FR-004a"),
            Map.entry(
                    "com.eldercare.backend.nutrition.internal.slip.service.MealSlipService.floorCommand",
                    "PermissionApi.hasPermission MEAL_RECEIPT (CONFIRM nhận, CREATE báo sai lệch) theo tầng/khu của phiếu;"
                            + " ngoài phạm vi trả 403 OUT_OF_RECEIVING_SCOPE (quickstart Q33); 011 FR-048"),
            Map.entry(
                    "com.eldercare.backend.nutrition.internal.slip.service.MealSlipService.supplementFloorCommand",
                    "như floorCommand, trên phần bổ sung của phiếu; 011 FR-048b"),
            Map.entry(
                    "com.eldercare.backend.roombedallocation.internal.vehicle.service.VehicleScheduleService.book",
                    "Lệnh lịch xe"
                            + " tự kiểm vai trò (Trưởng tầng, Hành chính, Quản lý viện; người đặt) và khóa ASSET_VEHICLE qua PermissionApi.permissions: lịch xe toàn viện không gắn tầng nên Trưởng tầng phạm vi ASSIGNED bị chặn ở lớp quyền (019 FR-017, FR-018, FR-020)"),
            Map.entry(
                    "com.eldercare.backend.roombedallocation.internal.vehicle.service.VehicleScheduleService.reschedule",
                    "Lệnh lịch xe"
                            + " tự kiểm vai trò (Trưởng tầng, Hành chính, Quản lý viện; người đặt) và khóa ASSET_VEHICLE qua PermissionApi.permissions: lịch xe toàn viện không gắn tầng nên Trưởng tầng phạm vi ASSIGNED bị chặn ở lớp quyền (019 FR-017, FR-018, FR-020)"),
            Map.entry(
                    "com.eldercare.backend.roombedallocation.internal.vehicle.service.VehicleScheduleService.cancel",
                    "Lệnh lịch xe"
                            + " tự kiểm vai trò (Trưởng tầng, Hành chính, Quản lý viện; người đặt) và khóa ASSET_VEHICLE qua PermissionApi.permissions: lịch xe toàn viện không gắn tầng nên Trưởng tầng phạm vi ASSIGNED bị chặn ở lớp quyền (019 FR-017, FR-018, FR-020)"),
            Map.entry(
                    "com.eldercare.backend.roombedallocation.internal.vehicle.service.VehicleScheduleService.recordDeparture",
                    "Lệnh lịch xe"
                            + " tự kiểm vai trò (Trưởng tầng, Hành chính, Quản lý viện; người đặt) và khóa ASSET_VEHICLE qua PermissionApi.permissions: lịch xe toàn viện không gắn tầng nên Trưởng tầng phạm vi ASSIGNED bị chặn ở lớp quyền (019 FR-017, FR-018, FR-020)"),
            Map.entry(
                    "com.eldercare.backend.roombedallocation.internal.vehicle.service.VehicleScheduleService.recordReturn",
                    "Lệnh lịch xe"
                            + " tự kiểm vai trò (Trưởng tầng, Hành chính, Quản lý viện; người đặt) và khóa ASSET_VEHICLE qua PermissionApi.permissions: lịch xe toàn viện không gắn tầng nên Trưởng tầng phạm vi ASSIGNED bị chặn ở lớp quyền (019 FR-017, FR-018, FR-020)"),
            Map.entry(
                    "com.eldercare.backend.billing.internal.procurement.service.ProcurementRequestService.create",
                    "PermissionApi.hasPermission (PURCHASE_REQUEST, CREATE) không gắn đối tượng, hoặc với loại thuốc trên từng"
                            + " người cao tuổi của dòng (Phụ lục 27 ⁴⁴); 019 FR-008d"),
            Map.entry(
                    "com.eldercare.backend.administration.approval.internal.service.ApprovalRequestService.editContent",
                    "khóa Lập theo loại yêu cầu (RequestTypeHandler.createPermission), chỉ người yêu cầu; 000 FR-034"),
            Map.entry(
                    "com.eldercare.backend.administration.approval.internal.service.ApprovalRequestService.reject",
                    "khóa Duyệt theo loại yêu cầu (ApproverDirectory.canDecide); 000 FR-034"),
            Map.entry(
                    "com.eldercare.backend.administration.approval.internal.service.ApprovalRequestService.cancel",
                    "người yêu cầu, hoặc người duyệt khi đã Duyệt (ApproverDirectory.canDecide); 000 FR-034"),
            Map.entry(
                    "com.eldercare.backend.administration.approval.internal.service.ApprovalRequestService.returnToDraft",
                    "khóa Duyệt theo loại yêu cầu (ApproverDirectory.canDecide), loại cho phép trả về nháp"
                            + " (RequestTypeHandler.allowReturnToDraft); 000 FR-041a"),
            Map.entry(
                    "com.eldercare.backend.admission.internal.change.service.ResidencyChangeService.continueAfterAssessment",
                    "người lập nháp hoặc Hành chính (ApprovalRequestApi.mayActOnDraft); người đại diện không có khóa quyền"
                            + " chức năng; 004 Q-564"),
            Map.entry(
                    "com.eldercare.backend.admission.internal.change.service.ResidencyChangeService.recordOpinion",
                    "vai trò Hành chính, Bác sĩ; Điều dưỡng khi người cao tuổi trong phạm vi phân công (ScopeApi); 004"
                            + " FR-043h, Q-417"),
            Map.entry(
                    "com.eldercare.backend.administration.correction.internal.service.CorrectionService.create",
                    "quyền theo loại bản ghi gốc (CorrectableRecordProvider.canRecord, CorrectionMethodSelector); 000 FR-026"),
            Map.entry(
                    "com.eldercare.backend.administration.parameter.internal.service.ParameterService.changeValue",
                    "PermissionApi.hasPermission với khóa tham số, chỉ Quản lý viện; 000 BR-M15-04"),
            Map.entry(
                    "com.eldercare.backend.administration.account.internal.auth.service.AccountService.earlyUnlock",
                    "Quản lý viện, hoặc Trưởng tầng, Người phụ trách ca cùng tầng và ca theo AssignmentApi lúc chạy"
                            + " (AccountService.earlyUnlockAuthority); 002 FR-019c"),
            Map.entry(
                    "com.eldercare.backend.administration.account.internal.offline.service.PendingReviewService.accept",
                    "người quyết định xem lại của tầng lúc chạy (ScopeApi.reviewDecider); 002 FR-041c, CHK056"),
            Map.entry(
                    "com.eldercare.backend.administration.account.internal.offline.service.PendingReviewService.reject",
                    "người quyết định xem lại của tầng lúc chạy (ScopeApi.reviewDecider); 002 FR-041c, CHK056"),
            Map.entry(
                    "com.eldercare.backend.notification.internal.directcontact.service.DirectContactService.record",
                    "vai trò Hành chính theo bảng FR-039 của 009 (Phụ lục 27 không có dòng thông báo)"),
            Map.entry(
                    "com.eldercare.backend.notification.internal.urgent.service.UrgentAcknowledgement.acknowledge",
                    "chỉ người nhận của thông báo (recipient_key của tài khoản), bảng FR-039 của 009"),
            Map.entry(
                    "com.eldercare.backend.notification.internal.urgent.service.CallResultService.record",
                    "người có quyền gọi theo nhiệm vụ lúc ghi: Người phụ trách ca, Trưởng tầng được giao của tầng, Quản lý viện; 009 FR-029"),
            Map.entry(
                    "com.eldercare.backend.notification.internal.channel.service.ChannelService.change",
                    "vai trò Quản lý viện theo bảng FR-039 của 009 (Phụ lục 27 không có dòng thông báo)"),
            Map.entry(
                    "com.eldercare.backend.administration.account.internal.auth.service.ResidentAccountService"
                            + ".createLoginCodeForResident",
                    "PermissionApi.hasPermission (RESIDENT_ACCOUNT, CREATE) trên người cao tuổi; Điều dưỡng chỉ trong phạm"
                            + " vi (Phụ lục 27 ⁴⁸); 002 FR-069"),
            Map.entry(
                    "com.eldercare.backend.family.internal.right.service.RightChangeRequestService.create",
                    "người thân theo FR-014 (người đại diện, hoặc tự bỏ mình), nhân viên PermissionApi.hasPermission"
                            + " (FAMILY_MEMBER_PERMISSION, CREATE); 012 FR-013, FR-014"),
            Map.entry(
                    "com.eldercare.backend.family.internal.right.service.RightChangeRequestService.confirm",
                    "người đại diện Hiệu lực qua cổng, hoặc Hành chính (FAMILY_MEMBER_PERMISSION, UPDATE) ghi bản ký;"
                            + " không phải người bị đặt/thôi; 012 FR-005, FR-015"),
            Map.entry(
                    "com.eldercare.backend.family.internal.right.service.RightChangeRequestService.reject",
                    "người đại diện Hiệu lực qua cổng, hoặc Quản lý viện (FAMILY_MEMBER_PERMISSION, APPROVE); 012"
                            + " FR-015"),
            Map.entry(
                    "com.eldercare.backend.family.internal.right.service.RightChangeRequestService.cancel",
                    "chỉ người lập yêu cầu (data-model 012 mục 3)"),
            Map.entry(
                    "com.eldercare.backend.family.internal.pickup.service.PickupService.record",
                    "PermissionApi.hasPermission Tạo của lệnh nguồn theo loại đón rồi (PICKUP, CREATE); 012 FR-022,"
                            + " Phụ lục 27 ¹⁹"),
            Map.entry(
                    "com.eldercare.backend.family.internal.pickup.service.PickupService.createException",
                    "(PICKUP, CREATE) và Tạo của ít nhất một lệnh nguồn; 012 FR-022, FR-024"),
            Map.entry(
                    "com.eldercare.backend.family.internal.pickup.service.PickupService.confirm",
                    "người đại diện Hiệu lực qua cổng (PICKUP, UPDATE, chú thích ²); 012 FR-024"),
            Map.entry(
                    "com.eldercare.backend.family.internal.pickup.service.PickupService.reject",
                    "người đại diện (PICKUP, UPDATE) hoặc Quản lý viện (PICKUP, APPROVE); 012 FR-024"),
            Map.entry(
                    "com.eldercare.backend.family.internal.pickup.service.PickupService.cancel",
                    "Chờ xác nhận: người lập; Hiệu lực: người đại diện hoặc Quản lý viện kèm lý do; 012 FR-024"),
            Map.entry(
                    "com.eldercare.backend.family.internal.visit.service.VisitService.register",
                    "(VISIT_REGISTRATION, CREATE); người thân cần quyền đăng ký thăm, Hành chính đăng ký thay; 012 FR-029"),
            Map.entry(
                    "com.eldercare.backend.family.internal.visit.service.VisitService.cancel",
                    "(VISIT_REGISTRATION, UPDATE); người thân chỉ lượt của mình, Hành chính kèm lý do; 012 FR-035"),
            Map.entry(
                    "com.eldercare.backend.family.internal.visit.service.VisitService.checkIn",
                    "(VISIT_REGISTRATION, UPDATE), chỉ nhân viên; 012 FR-033, FR-067"),
            Map.entry(
                    "com.eldercare.backend.family.internal.visit.service.VisitService.checkOut",
                    "(VISIT_REGISTRATION, UPDATE), chỉ nhân viên; 012 FR-034, FR-067"),
            Map.entry(
                    "com.eldercare.backend.family.internal.feedback.service.FeedbackService.submit",
                    "(FEEDBACK, CREATE); người thân cho chính mình, Hành chính ghi thay; 012 FR-058"),
            Map.entry(
                    "com.eldercare.backend.family.internal.feedback.service.FeedbackService.startHandling",
                    "người phụ trách: (FEEDBACK, UPDATE), Quản lý viện (FEEDBACK, APPROVE); 012 FR-066"),
            Map.entry(
                    "com.eldercare.backend.family.internal.feedback.service.FeedbackService.reply",
                    "người phụ trách: (FEEDBACK, UPDATE), Quản lý viện (FEEDBACK, APPROVE); 012 FR-066"),
            Map.entry(
                    "com.eldercare.backend.family.internal.feedback.service.FeedbackService.addNote",
                    "người phụ trách: (FEEDBACK, UPDATE), Quản lý viện (FEEDBACK, APPROVE); 012 FR-065"),
            Map.entry(
                    "com.eldercare.backend.family.internal.feedback.service.FeedbackService.reassign",
                    "Trưởng tầng, Hành chính (FEEDBACK, UPDATE), Quản lý viện (FEEDBACK, APPROVE); 012 FR-060"),
            Map.entry(
                    "com.eldercare.backend.family.internal.feedback.service.FeedbackService.changePriority",
                    "người phụ trách: (FEEDBACK, UPDATE), Quản lý viện (FEEDBACK, APPROVE); 012 FR-062"),
            Map.entry(
                    "com.eldercare.backend.family.internal.feedback.service.FeedbackService.agreeToClose",
                    "người gửi (FEEDBACK, UPDATE, phạm vi quan hệ); 012 FR-066"),
            Map.entry(
                    "com.eldercare.backend.family.internal.feedback.service.FeedbackService.reopen",
                    "người gửi (FEEDBACK, UPDATE, phạm vi quan hệ) kèm lý do; 012 FR-061, FR-066"),
            Map.entry(
                    "com.eldercare.backend.family.internal.feedback.service.FeedbackService.changeType",
                    "người phụ trách (FEEDBACK, UPDATE hoặc APPROVE trong phạm vi) kèm lý do; 012 FR-058b, FR-066"),
            Map.entry(
                    "com.eldercare.backend.family.internal.feedback.service.FeedbackService.linkOpinion",
                    "người phụ trách (FEEDBACK, UPDATE hoặc APPROVE trong phạm vi); 012 BR-M10-12"),
            Map.entry(
                    "com.eldercare.backend.family.internal.stay.service.FamilyStayService.register",
                    "(FAMILY_STAY, CREATE) theo người cao tuổi, chỉ Hành chính; 012 FR-040, Phụ lục 27 chú thích 20"),
            Map.entry(
                    "com.eldercare.backend.family.internal.stay.service.FamilyStayService.confirm",
                    "(FAMILY_STAY, VIEW) rồi Trưởng tầng được giao của tầng, tầng không có thì Quản lý viện; 012 FR-045"),
            Map.entry(
                    "com.eldercare.backend.family.internal.stay.service.FamilyStayService.reject",
                    "(FAMILY_STAY, VIEW) rồi Trưởng tầng được giao của tầng, tầng không có thì Quản lý viện, kèm lý do"),
            Map.entry(
                    "com.eldercare.backend.family.internal.stay.service.FamilyStayService.start",
                    "(FAMILY_STAY, UPDATE) theo người cao tuổi, Hành chính hoặc Trưởng tầng; 012 FR-045"),
            Map.entry(
                    "com.eldercare.backend.family.internal.stay.service.FamilyStayService.cancel",
                    "(FAMILY_STAY, UPDATE) theo người cao tuổi, chỉ Hành chính, kèm lý do; 012 FR-045"),
            Map.entry(
                    "com.eldercare.backend.family.internal.stay.service.FamilyStayService.extend",
                    "(FAMILY_STAY, UPDATE) theo người cao tuổi, chỉ Hành chính, kèm lý do; 012 FR-045"),
            Map.entry(
                    "com.eldercare.backend.family.internal.stay.service.FamilyStayService.end",
                    "(FAMILY_STAY, UPDATE) theo người cao tuổi, Hành chính hoặc Trưởng tầng; 012 FR-045"));

    /**
     * Lệnh nút SOS của 007 tự kiểm bằng {@code BoundDeviceApi.identify} (token thiết bị, không có phiên) thay cho
     * {@code @RequiresPermission} (002 T093; FR-071, research A-15): mọi lệnh của lớp {@code SosController}.
     */
    static final String SOS_CONTROLLER = "SosController";

    @ArchTest
    static final ArchRule BR_70_everyBusinessCommandRequiresPermission = methods()
            .that()
            .areAnnotatedWith(BusinessCommand.class)
            .should(new ArchCondition<JavaMethod>("có @RequiresPermission hoặc có trong danh sách lệnh tự kiểm quyền") {
                @Override
                public void check(JavaMethod method, ConditionEvents events) {
                    boolean ok = method.isAnnotatedWith(RequiresPermission.class)
                            || SELF_CHECKED.containsKey(method.getOwner().getName() + "." + method.getName())
                            || method.getOwner().getSimpleName().equals(SOS_CONTROLLER);
                    events.add(new SimpleConditionEvent(method, ok, method.getFullName()));
                }
            })
            .because("lệnh chỉ chạy sau khi kiểm quyền ba lớp (BR-M15-01, FR-041)");

    @ArchTest
    static final ArchRule FR_035a_businessCommandDoesNotUseHistoryFilter = methods()
            .that()
            .areAnnotatedWith(BusinessCommand.class)
            .should(new ArchCondition<JavaMethod>("không gọi ScopeApi.historyFilter") {
                @Override
                public void check(JavaMethod method, ConditionEvents events) {
                    method.getMethodCallsFromSelf().stream()
                            .filter(call -> call.getTarget().getName().equals("historyFilter")
                                    && call.getTargetOwner().isAssignableTo(ScopeApi.class))
                            .forEach(call -> events.add(SimpleConditionEvent.violated(call, call.getDescription())));
                }
            })
            .because("bộ lọc lịch sử chỉ dùng cho tra cứu, lệnh dùng phạm vi hiện hành (FR-035a)");
}
