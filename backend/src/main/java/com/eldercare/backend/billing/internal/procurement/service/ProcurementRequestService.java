package com.eldercare.backend.billing.internal.procurement.service;

import static com.eldercare.backend.billing.api.dto.ProcurementStatus.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.FieldVisibilityApi;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.ScopeApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.InfoGroup;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.dto.Visibility;
import com.eldercare.backend.administration.account.api.spi.DutyApi;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.billing.api.dto.ProcurementStatus;
import com.eldercare.backend.billing.api.events.ProcurementRequestChanged;
import com.eldercare.backend.billing.api.spi.ProcurementIntakePort;
import com.eldercare.backend.billing.internal.procurement.domain.*;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementRequestRow.Line;
import com.eldercare.backend.billing.internal.procurement.persistence.ProcurementRequestStore;
import com.eldercare.backend.billing.internal.procurement.persistence.UrgentItemStore;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.data.BusinessCommand;
import com.eldercare.backend.common.error.*;
import com.eldercare.backend.common.file.FileApi;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.web.VersionEtag;
import com.eldercare.backend.medication.api.PrescriptionApi;
import com.eldercare.backend.roombedallocation.api.dto.ProcurementType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 019 T007 (FR-008 → FR-008c, FR-020, FR-021; BR-M11-17 → 19; Q-284, Q-290, Q-292, Q-293, Q-299; research W-05): vòng đời
 * yêu cầu mua sắm theo bảng data-model mục 3. Quyền vai trò kiểm ở {@link RequiresPermission} (chú thích ³⁷, ³⁸ chỉ mô
 * tả ở lớp vai trò); điều kiện Phụ trách bộ phận, người lập, Kế toán khác người ghi đã mua kiểm ở đây. Hệ thống không tự
 * lập yêu cầu (Q-306). Loại MEDICATION (FR-008d, Q-337): Điều dưỡng của bộ phận cũng lập, gửi, rút lại, hủy được với
 * người cao tuổi trong phạm vi phân công; mọi người lập phải xem được nhóm HEALTH của người cao tuổi; dòng gắn đơn nguồn
 * viện chưa kết thúc của đúng người đó, kiểm qua {@link PrescriptionApi#unendedFacilityPrescriptions} của M07 (chủ dự án
 * duyệt 2026-11-08 thay {@code ProcurementPrescriptionPort}).
 */
@Service
public class ProcurementRequestService {
    public static final String ENTITY = "M11.PROCUREMENT_REQUEST";
    public static final String RECEIPT = "M11.PROCUREMENT_RECEIPT";

    private final ProcurementRequestStore store;
    private final ObjectProvider<DutyApi> duties;
    private final CurrentUser user;
    private final BusinessTime time;
    private final ParameterApi parameters;
    private final FileApi files;
    private final AuditLogApi audit;
    private final ApplicationEventPublisher events;
    private final ProcurementNotices notices;
    private final PermissionApi permissions;
    private final ScopeApi scope;
    private final FieldVisibilityApi visibility;
    private final ObjectProvider<PrescriptionApi> prescriptions;
    private final ObjectProvider<ProcurementIntakePort> intakes;
    private final UrgentItemStore urgentItems;

    public ProcurementRequestService(
            ProcurementRequestStore store,
            ObjectProvider<DutyApi> duties,
            CurrentUser user,
            BusinessTime time,
            ParameterApi parameters,
            FileApi files,
            AuditLogApi audit,
            ApplicationEventPublisher events,
            ProcurementNotices notices,
            PermissionApi permissions,
            ScopeApi scope,
            FieldVisibilityApi visibility,
            ObjectProvider<PrescriptionApi> prescriptions,
            ObjectProvider<ProcurementIntakePort> intakes,
            UrgentItemStore urgentItems) {
        this.store = store;
        this.duties = duties;
        this.user = user;
        this.time = time;
        this.parameters = parameters;
        this.files = files;
        this.audit = audit;
        this.events = events;
        this.notices = notices;
        this.permissions = permissions;
        this.scope = scope;
        this.visibility = visibility;
        this.prescriptions = prescriptions;
        this.intakes = intakes;
        this.urgentItems = urgentItems;
    }

    /** Đối tượng kiểm quyền; yêu cầu loại thuốc gắn người cao tuổi của dòng đầu để Điều dưỡng qua lớp phạm vi. */
    public Target target(long id) {
        var resident = store.find(id)
                .filter(r -> r.type() == ProcurementType.MEDICATION)
                .flatMap(r -> r.lines().stream()
                        .map(Line::residentId)
                        .filter(Objects::nonNull)
                        .findFirst())
                .orElse(null);
        return new Target(ENTITY, Long.toString(id), resident, null);
    }

    // ---- Nháp --------------------------------------------------------------------------------------------------

    /**
     * Lập yêu cầu Nháp: Phụ trách bộ phận của bộ phận đó (FR-008; Q-292, Q-293, Q-299), hoặc Điều dưỡng với loại thuốc
     * (FR-008d). Tự kiểm quyền (RequiresPermissionArchTest.SELF_CHECKED): khóa (PURCHASE_REQUEST, CREATE) không gắn đối
     * tượng, hoặc với loại thuốc trên từng người cao tuổi của dòng, để người ngoài phạm vi nhận 403.
     */
    @BusinessCommand(requiresReason = false)
    @Transactional
    public long create(ProcurementContent draft) {
        var content = normalize(draft);
        requireCreatePermission(content);
        requireAuthor(content.type(), content.departmentId());
        checkMedicationLines(content);
        checkUrgentLines(content);
        long id = store.insert(content, staff(), time.now());
        record(id, "CREATE", null, DRAFT, null, Map.of("type", content.type(), "total", content.estimatedTotal()));
        publish(id, content.departmentId(), content.type(), null, DRAFT, "create", List.of());
        return id;
    }

    /** Sửa Nháp (FR-008), người lập; If-Match theo phiên bản. */
    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void update(Target target, long id, String ifMatch, ProcurementContent draft) {
        var row = locked(id);
        requireStatus(row, DRAFT);
        VersionEtag.requireMatch(ifMatch, row.version(), Map.of("id", id, "version", row.version()));
        requireCreator(row);
        var content = normalize(draft);
        if (content.departmentId() != row.departmentId())
            throw new InvalidValueException("Không đổi bộ phận của yêu cầu; hủy và lập yêu cầu mới");
        requireAuthor(row.type(), row.departmentId());
        checkMedicationLines(content);
        checkUrgentLines(content);
        store.updateContent(id, content);
        record(id, "UPDATE_DRAFT", DRAFT, DRAFT, null, Map.of("total", content.estimatedTotal()));
    }

    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void submit(Target target, long id) {
        var row = locked(id);
        requireStatus(row, DRAFT);
        requireCreator(row);
        requireAuthor(row.type(), row.departmentId());
        move(
                row,
                PENDING_APPROVAL,
                "submit",
                null,
                Map.of("submitted_at", time.now()),
                List.of(ProcurementNotices.manager()));
    }

    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void withdraw(Target target, long id) {
        var row = locked(id);
        requireStatus(row, PENDING_APPROVAL);
        requireCreator(row);
        move(row, DRAFT, "withdraw", null, Map.of(), List.of());
    }

    /** Nháp: người lập hủy; Đã duyệt: Phụ trách bộ phận hủy kèm lý do khi chưa có nguồn gắn (Q-290). */
    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void cancel(Target target, long id, ProcurementCommandInput input) {
        var row = locked(id);
        requireStatus(row, DRAFT, APPROVED);
        if (row.status() == DRAFT) {
            requireCreator(row);
            move(row, CANCELLED, "cancel", input.reason(), Map.of(), List.of());
            return;
        }
        var reason = new Reason(input.reason());
        requireDepartmentLead(row.departmentId());
        if (!row.linkedSources().isEmpty())
            throw conflict(
                    "HAS_LINKED_SOURCES", "Yêu cầu đã có tài sản hoặc kết quả bảo trì gắn; ghi đã mua phần đã làm");
        if (row.advance() != null) {
            move(
                    row,
                    CANCELLED,
                    "cancel",
                    reason.value(),
                    Map.of(),
                    List.of(ProcurementNotices.accountant()),
                    "đã hủy sau khi đã đưa tiền, Kế toán cần thu lại số tiền đã đưa");
            return;
        }
        move(row, CANCELLED, "cancel", reason.value(), Map.of(), List.of());
    }

    // ---- Duyệt ---------------------------------------------------------------------------------------------------

    /** Quản lý viện duyệt, có thể giảm; giảm thì bắt buộc lý do (FR-008). */
    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.APPROVE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void approve(Target target, long id, ProcurementCommandInput input) {
        var row = locked(id);
        requireStatus(row, PENDING_APPROVAL);
        long approved = input.approvedAmount() == null ? row.estimatedTotal() : input.approvedAmount();
        // BF-18 (2026-12-04): duyệt 0 đồng thực chất là từ chối mà thiếu lý do từ chối; muốn không chi thì dùng Từ chối
        if (approved <= 0 || approved > row.estimatedTotal())
            throw new InvalidValueException(
                    "Số được duyệt lớn hơn 0 và không quá tổng dự kiến; không chi thì Từ chối kèm lý do");
        String reduction = approved < row.estimatedTotal() ? new Reason(input.reason()).value() : null;
        var columns = new LinkedHashMap<String, Object>();
        columns.put("approved_amount", approved);
        columns.put("reduction_reason", reduction);
        columns.put("decided_by_staff_id", staff());
        columns.put("approved_at", time.now());
        move(row, APPROVED, "approve", reduction, columns, List.of(ProcurementNotices.creator(row.createdByStaffId())));
    }

    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.APPROVE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void reject(Target target, long id, ProcurementCommandInput input) {
        var row = locked(id);
        requireStatus(row, PENDING_APPROVAL);
        var reason = new Reason(input.reason());
        var columns = new LinkedHashMap<String, Object>();
        columns.put("decided_by_staff_id", staff());
        move(
                row,
                REJECTED,
                "reject",
                reason.value(),
                columns,
                List.of(ProcurementNotices.creator(row.createdByStaffId())));
    }

    // ---- Ghi đã mua ----------------------------------------------------------------------------------------------

    /** FR-008a: chứng từ bắt buộc; vượt số được duyệt quá CFG-M11-07 bị chặn; chỉ Phụ trách bộ phận. */
    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void recordPurchased(Target target, long id, ProcurementCommandInput input) {
        var row = locked(id);
        requireStatus(row, APPROVED);
        requireDepartmentLead(row.departmentId());
        // BR-M11-25 (Q-470): tự ứng tiền túi chỉ khi chưa ghi đã đưa tiền; yêu cầu mua gấp theo bảng luôn tự ứng
        boolean selfAdvanced = Boolean.TRUE.equals(input.selfAdvanced());
        if (selfAdvanced && row.advance() != null)
            throw conflict(
                    "ADVANCE_ALREADY_RECORDED", "Đã ghi đã đưa tiền cho yêu cầu này, không đánh dấu tự ứng tiền túi");
        selfAdvanced = selfAdvanced || row.urgentList();
        if (input.actualAmount() == null
                || input.actualAmount() < 0
                || input.purchasedOn() == null
                || input.supplier() == null
                || input.supplier().isBlank())
            throw new InvalidValueException("Cần số tiền thực tế, ngày mua, nhà cung cấp");
        var receipts = input.receiptFileIds() == null ? List.<Long>of() : List.copyOf(input.receiptFileIds());
        if (receipts.isEmpty() || receipts.stream().anyMatch(Objects::isNull))
            throw conflict("RECEIPT_REQUIRED", "Ghi đã mua cần chứng từ (ảnh hóa đơn hoặc phiếu bán hàng)");
        // BF-18 (2026-12-04): như mua gấp, ngày mua không sau hôm nay
        if (input.purchasedOn().isAfter(time.today()))
            throw conflict("PURCHASE_DATE_IN_FUTURE", "Ngày mua không sau hôm nay");
        // BR-M11-18 (Q-468): vượt quá CFG-M11-07 vẫn ghi được, bắt buộc lý do; Quản lý viện chấp nhận phần vượt trước
        // khi
        // Kế toán đối chiếu (giống mua hộ, BR-M11-07).
        var percent = parameters.read(ParameterCode.CFG_M11_07).asPercent();
        boolean excess = !ApprovedAmountCheck.withinLimit(row.approvedAmount(), input.actualAmount(), percent);
        String excessReason = excess ? new Reason(input.reason()).value() : null;
        for (long file : receipts) files.attach(file, RECEIPT, id);
        var columns = new LinkedHashMap<String, Object>();
        columns.put("actual_amount", input.actualAmount());
        columns.put("purchased_on", input.purchasedOn());
        columns.put("supplier", input.supplier().strip());
        columns.put("receipt_file_ids", receipts);
        columns.put("purchase_recorded_by_staff_id", staff());
        columns.put("purchase_recorded_at", time.now());
        columns.put("excess_reason", excessReason);
        columns.put("excess_approved_at", null);
        columns.put("excess_approved_by_staff_id", null);
        columns.put("self_advanced", selfAdvanced);
        move(
                row,
                PENDING_RECONCILIATION,
                "record-purchased",
                excessReason,
                columns,
                excess
                        ? List.of(ProcurementNotices.accountant(), ProcurementNotices.manager())
                        : List.of(ProcurementNotices.accountant()));
    }

    // ---- Đối chiếu -----------------------------------------------------------------------------------------------

    /** FR-008b: Kế toán, khác người ghi đã mua; loại tài sản thì tổng nguyên giá phải bằng số thực tế. */
    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void confirmMatch(Target target, long id) {
        var row = locked(id);
        requireStatus(row, PENDING_RECONCILIATION);
        requireReconciler(row);
        if (row.excessAwaitingApproval())
            throw conflict("EXCESS_NOT_APPROVED", "Phần vượt số được duyệt chưa được Quản lý viện chấp nhận");
        if (!ReceiptMatch.matches(row.type(), row.actualAmount(), row.linkedSourceTotal()))
            throw conflict(
                    "RECEIPT_MISMATCH",
                    "Tổng nguyên giá tài sản gắn (" + row.linkedSourceTotal() + ") khác số tiền thực tế ("
                            + row.actualAmount() + ")");
        var columns = new LinkedHashMap<String, Object>();
        columns.put("reconciliation_result", "MATCHED");
        columns.put("reconciled_by_staff_id", staff());
        // BR-M11-25: yêu cầu tự ứng chưa đóng cho tới khi Kế toán thanh toán cho người mua
        if (row.selfAdvanced()) {
            columns.put("awaiting_reimbursement_at", time.now());
            move(
                    row,
                    AWAITING_REIMBURSEMENT,
                    "confirm-match",
                    null,
                    columns,
                    List.of(ProcurementNotices.creator(row.createdByStaffId())));
            return;
        }
        move(row, RECONCILED, "confirm-match", null, columns, List.of());
    }

    /** Thiếu hoặc sai chứng từ: về Đã duyệt để Phụ trách bộ phận ghi đã mua lại. */
    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void returnForReconciliation(Target target, long id, ProcurementCommandInput input) {
        var row = locked(id);
        requireStatus(row, PENDING_RECONCILIATION);
        var reason = new Reason(input.reason());
        requireReconciler(row);
        var columns = new LinkedHashMap<String, Object>();
        for (var column : List.of(
                "actual_amount",
                "purchased_on",
                "supplier",
                "receipt_file_ids",
                "purchase_recorded_by_staff_id",
                "purchase_recorded_at",
                "excess_reason",
                "excess_approved_at",
                "excess_approved_by_staff_id")) columns.put(column, null);
        columns.put("self_advanced", row.urgentList());
        move(
                row,
                APPROVED,
                "return-for-reconciliation",
                reason.value(),
                columns,
                List.of(ProcurementNotices.creator(row.createdByStaffId())));
    }

    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void recordDiscrepancy(Target target, long id, ProcurementCommandInput input) {
        var row = locked(id);
        requireStatus(row, PENDING_RECONCILIATION);
        var reason = new Reason(input.reason());
        if (input.discrepancyAmount() == null || input.discrepancyAmount() == 0)
            throw new InvalidValueException("Cần số tiền lệch");
        requireReconciler(row);
        var columns = new LinkedHashMap<String, Object>();
        columns.put("reconciliation_result", "DISCREPANCY");
        columns.put("discrepancy_amount", input.discrepancyAmount());
        columns.put("reconciled_by_staff_id", staff());
        move(row, DISCREPANCY, "record-discrepancy", reason.value(), columns, List.of(ProcurementNotices.manager()));
    }

    /**
     * Quản lý viện chấp nhận lệch (đóng yêu cầu) hoặc yêu cầu bộ phận hoàn tiền (yêu cầu ở lại Lệch cho tới khi Kế toán xác
     * nhận đã hoàn, Q-468).
     */
    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.APPROVE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void resolveDiscrepancy(Target target, long id, ProcurementCommandInput input) {
        var row = locked(id);
        requireStatus(row, DISCREPANCY);
        if (row.discrepancyResolution() != null)
            throw conflict("STATE_CHANGED", "Yêu cầu đã có cách xử lý lệch: " + row.discrepancyResolution());
        var reason = new Reason(input.reason());
        if (!"ACCEPT_DISCREPANCY".equals(input.resolution()) && !"REQUEST_REFUND".equals(input.resolution()))
            throw new InvalidValueException("Cần cách xử lý: ACCEPT_DISCREPANCY hoặc REQUEST_REFUND");
        if ("REQUEST_REFUND".equals(input.resolution()) && row.selfAdvanced())
            throw conflict(
                    "SELF_ADVANCED_NO_REFUND",
                    "Yêu cầu tự ứng không có tiền của viện để hoàn; chấp nhận lệch để Kế toán thanh toán theo chứng từ");
        var columns = new LinkedHashMap<String, Object>();
        columns.put("discrepancy_resolution", input.resolution());
        if ("REQUEST_REFUND".equals(input.resolution())) columns.put("refund_requested_at", time.now());
        var recipients = new ArrayList<RecipientGroup>(List.of(ProcurementNotices.creator(row.createdByStaffId())));
        if (row.reconciledByStaffId() != null) recipients.add(ProcurementNotices.reconciler(row.reconciledByStaffId()));
        var next = "REQUEST_REFUND".equals(input.resolution())
                ? DISCREPANCY
                : row.selfAdvanced() ? AWAITING_REIMBURSEMENT : RECONCILED;
        if (next == AWAITING_REIMBURSEMENT) columns.put("awaiting_reimbursement_at", time.now());
        move(row, next, "resolve-discrepancy", reason.value(), columns, recipients);
    }

    /** Quản lý viện chấp nhận phần vượt số được duyệt (BR-M11-18, Q-468); Kế toán đối chiếu được sau lệnh này. */
    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.APPROVE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void approveExcess(Target target, long id, ProcurementCommandInput input) {
        var row = locked(id);
        requireStatus(row, PENDING_RECONCILIATION);
        if (!row.excessAwaitingApproval())
            throw conflict("STATE_CHANGED", "Yêu cầu không có phần vượt đang chờ chấp nhận");
        var reason = new Reason(input.reason());
        var columns = new LinkedHashMap<String, Object>();
        columns.put("excess_approved_at", time.now());
        columns.put("excess_approved_by_staff_id", staff());
        move(
                row,
                PENDING_RECONCILIATION,
                "approve-excess",
                reason.value(),
                columns,
                List.of(ProcurementNotices.accountant(), ProcurementNotices.creator(row.createdByStaffId())));
    }

    /** Kế toán xác nhận bộ phận đã hoàn tiền theo yêu cầu của Quản lý viện; yêu cầu mới đóng (BR-M11-19, Q-468). */
    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void confirmRefund(Target target, long id) {
        var row = locked(id);
        requireStatus(row, DISCREPANCY);
        if (!"REQUEST_REFUND".equals(row.discrepancyResolution()))
            throw conflict("STATE_CHANGED", "Yêu cầu không ở trạng thái chờ hoàn tiền");
        if (!user.roles().contains(Role.ACCOUNTANT))
            throw new PermissionDeniedException("PERMISSION_DENIED", "Chỉ Kế toán xác nhận đã hoàn tiền", Map.of());
        var columns = new LinkedHashMap<String, Object>();
        columns.put("refund_confirmed_at", time.now());
        columns.put("refund_confirmed_by_staff_id", staff());
        move(
                row,
                RECONCILED,
                "confirm-refund",
                null,
                columns,
                List.of(ProcurementNotices.creator(row.createdByStaffId())));
    }

    // ---- Chi tiền và mua gấp (BR-M11-24, BR-M11-25; Q-469, Q-470)
    // ----------------------------------------------------

    /**
     * Đường tạm ứng: Kế toán ghi đã đưa tiền cho bộ phận. Chỉ yêu cầu Đã duyệt, một lần, số tiền không quá số được duyệt,
     * ngày từ ngày duyệt tới hôm nay; người nhận là Phụ trách bộ phận lúc ghi. Việc đưa tiền làm ngoài hệ thống (Q-385).
     */
    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void recordAdvance(Target target, long id, ProcurementCommandInput input) {
        var row = locked(id);
        requireStatus(row, APPROVED);
        requireAccountant("Chỉ Kế toán ghi đã đưa tiền");
        if (row.advance() != null) throw conflict("ADVANCE_ALREADY_RECORDED", "Yêu cầu đã có ghi đã đưa tiền");
        if (row.selfAdvanced())
            throw conflict("SELF_ADVANCED_NO_ADVANCE", "Yêu cầu mua gấp theo bảng là tự ứng, không đưa tiền trước");
        if (input.advanceAmount() == null || input.advanceAmount() <= 0)
            throw new InvalidValueException("Số tiền đã đưa phải lớn hơn 0");
        String method = method(input.method());
        LocalDate on = input.advancedOn();
        if (on == null || on.isAfter(time.today()))
            throw new InvalidValueException("Cần ngày đưa tiền, không sau hôm nay");
        if (on.isBefore(LocalDate.ofInstant(row.approvedAt(), BusinessTime.ZONE)))
            throw conflict("ADVANCE_DATE_BEFORE_APPROVAL", "Ngày đưa tiền không trước ngày Quản lý viện duyệt");
        if (input.advanceAmount() > row.approvedAmount())
            throw conflict("ADVANCE_ABOVE_APPROVED", "Số tiền đã đưa không quá số được duyệt");
        long recipient = duties.getObject()
                .departmentLead(row.departmentId())
                .orElseThrow(() -> conflict(
                        "DEPARTMENT_LEAD_MISSING", "Bộ phận chưa có Phụ trách bộ phận; Quản lý viện cần chỉ định"));
        var columns = new LinkedHashMap<String, Object>();
        columns.put("advance_amount", input.advanceAmount());
        columns.put("advance_on", on);
        columns.put("advance_method", method);
        columns.put("advance_recorded_by_staff_id", staff());
        columns.put("advance_recipient_staff_id", recipient);
        move(
                row,
                APPROVED,
                "record-advance",
                null,
                columns,
                List.of(ProcurementNotices.creator(row.createdByStaffId())));
    }

    /**
     * BR-M11-24 (Q-469): Phụ trách bộ phận ghi đã mua trước khi Quản lý viện duyệt, chỉ khi mọi dòng chọn từ bảng Hàng được
     * phép mua gấp của đúng bộ phận (còn Hiệu lực, cùng loại, trong hạn mức), không phải tài sản, có lý do, chứng từ, số
     * thực tế không quá tổng dự kiến cộng CFG-M11-07, ngày mua không trước ngày lập, không sau hôm nay. Thỏa thì yêu cầu mặc
     * nhiên được duyệt theo bảng, là tự ứng, sang thẳng Chờ đối chiếu; Quản lý viện và Kế toán được báo.
     */
    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void recordUrgentPurchase(Target target, long id, ProcurementCommandInput input) {
        var row = locked(id);
        requireStatus(row, DRAFT, PENDING_APPROVAL);
        requireDepartmentLead(row.departmentId());
        if (row.type() == ProcurementType.ASSET)
            throw conflict("ASSET_NOT_URGENT", "Tài sản mua mới không mua gấp theo bảng; chờ Quản lý viện duyệt");
        String reason = new Reason(input.reason()).value();
        if (input.actualAmount() == null
                || input.actualAmount() <= 0
                || input.purchasedOn() == null
                || input.supplier() == null
                || input.supplier().isBlank())
            throw new InvalidValueException("Cần số tiền thực tế, ngày mua, nhà cung cấp");
        var receipts = input.receiptFileIds() == null ? List.<Long>of() : List.copyOf(input.receiptFileIds());
        if (receipts.isEmpty() || receipts.stream().anyMatch(Objects::isNull))
            throw conflict("RECEIPT_REQUIRED", "Ghi đã mua cần chứng từ (ảnh hóa đơn hoặc phiếu bán hàng)");
        for (var line : row.lines()) {
            if (line.urgentItemId() == null)
                throw conflict(
                        "URGENT_ITEM_REQUIRED",
                        "Mọi dòng phải chọn từ bảng Hàng được phép mua gấp; dòng \"" + line.name() + "\" chưa chọn");
            checkUrgentLine(row.departmentId(), row.type(), line);
        }
        var percent = parameters.read(ParameterCode.CFG_M11_07).asPercent();
        if (!ApprovedAmountCheck.withinLimit(row.estimatedTotal(), input.actualAmount(), percent))
            throw conflict(
                    "ACTUAL_ABOVE_ESTIMATE", "Số thực tế vượt tổng dự kiến quá mức cho phép; chờ Quản lý viện duyệt");
        if (input.purchasedOn().isBefore(LocalDate.ofInstant(row.createdAt(), BusinessTime.ZONE)))
            throw conflict("PURCHASE_DATE_BEFORE_REQUEST", "Ngày mua không trước ngày lập yêu cầu");
        if (input.purchasedOn().isAfter(time.today()))
            throw conflict("PURCHASE_DATE_IN_FUTURE", "Ngày mua không sau hôm nay");
        for (long file : receipts) files.attach(file, RECEIPT, id);
        var now = time.now();
        var columns = new LinkedHashMap<String, Object>();
        columns.put("approval_basis", "URGENT_LIST");
        columns.put("urgent_reason", reason);
        columns.put("self_advanced", true);
        columns.put("approved_amount", row.estimatedTotal());
        columns.put("approved_at", now);
        columns.put("actual_amount", input.actualAmount());
        columns.put("purchased_on", input.purchasedOn());
        columns.put("supplier", input.supplier().strip());
        columns.put("receipt_file_ids", receipts);
        columns.put("purchase_recorded_by_staff_id", staff());
        columns.put("purchase_recorded_at", now);
        move(
                row,
                PENDING_RECONCILIATION,
                "record-urgent-purchase",
                reason,
                columns,
                List.of(ProcurementNotices.accountant(), ProcurementNotices.manager()));
    }

    /**
     * Đường tự ứng: Kế toán (không phải người ghi đã mua) xác nhận đã thanh toán cho người mua. Số tiền lớn hơn 0 và không
     * quá số đã ghi mua, ít hơn thì bắt buộc lý do; ngày không trước ngày mua, không sau hôm nay. Yêu cầu sang Đã đối chiếu.
     */
    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void confirmReimbursement(Target target, long id, ProcurementCommandInput input) {
        var row = locked(id);
        requireStatus(row, AWAITING_REIMBURSEMENT);
        requireAccountant("Chỉ Kế toán xác nhận đã thanh toán cho người mua");
        requireReconciler(row);
        if (input.reimbursedAmount() == null || input.reimbursedAmount() <= 0)
            throw new InvalidValueException("Số tiền thanh toán phải lớn hơn 0");
        String method = method(input.method());
        LocalDate on = input.reimbursedOn();
        if (on == null || on.isAfter(time.today()))
            throw new InvalidValueException("Cần ngày thanh toán, không sau hôm nay");
        if (input.reimbursedAmount() > row.actualAmount())
            throw conflict("REIMBURSEMENT_ABOVE_ACTUAL", "Số tiền thanh toán không quá số đã ghi mua");
        if (on.isBefore(row.purchasedOn()))
            throw conflict("REIMBURSEMENT_DATE_BEFORE_PURCHASE", "Ngày thanh toán không trước ngày mua");
        String reason = input.reimbursedAmount() < row.actualAmount()
                ? new Reason(input.reason()).value()
                : input.reason() == null || input.reason().isBlank()
                        ? null
                        : input.reason().strip();
        var columns = new LinkedHashMap<String, Object>();
        columns.put("reimbursed_amount", input.reimbursedAmount());
        columns.put("reimbursed_on", on);
        columns.put("reimbursement_method", method);
        columns.put("reimbursement_reason", reason);
        columns.put("reimbursed_by_staff_id", staff());
        move(
                row,
                RECONCILED,
                "confirm-reimbursement",
                reason,
                columns,
                List.of(ProcurementNotices.creator(row.createdByStaffId())));
    }

    /** Dòng chọn từ bảng ở lúc lập, sửa: mục phải tồn tại, đúng bộ phận, còn Hiệu lực, cùng loại, trong hạn mức. */
    private void checkUrgentLines(ProcurementContent content) {
        for (var line : content.lines()) {
            if (line.urgentItemId() == null) continue;
            if (content.type() == ProcurementType.ASSET)
                throw conflict("ASSET_NOT_URGENT", "Tài sản mua mới không mua gấp theo bảng");
            checkUrgentLine(content.departmentId(), content.type(), line);
        }
    }

    private void checkUrgentLine(long departmentId, ProcurementType type, Line line) {
        var item = urgentItems
                .find(line.urgentItemId())
                .orElseThrow(() -> new InvalidValueException("Mục mua gấp không tồn tại"));
        if (item.departmentId() != departmentId)
            throw conflict("URGENT_ITEM_OTHER_DEPARTMENT", "Mục \"" + item.name() + "\" thuộc bộ phận khác");
        if (!item.active()) throw conflict("URGENT_ITEM_INACTIVE", "Mục \"" + item.name() + "\" đã ngừng hiệu lực");
        if (!item.type().name().equals(type.name()))
            throw conflict(
                    "URGENT_ITEM_TYPE_MISMATCH",
                    "Mục \"" + item.name() + "\" khác loại với yêu cầu (" + item.type() + ")");
        if (line.amount() > item.maxAmount())
            throw conflict(
                    "URGENT_LIMIT_EXCEEDED",
                    "Dòng \"" + line.name() + "\" vượt hạn mức mua gấp của mục \"" + item.name() + "\" ("
                            + item.maxAmount() + ")");
    }

    private void requireAccountant(String message) {
        if (!user.roles().contains(Role.ACCOUNTANT))
            throw new PermissionDeniedException("PERMISSION_DENIED", message, Map.of());
    }

    private static String method(String value) {
        if (!"CASH".equals(value) && !"BANK_TRANSFER".equals(value))
            throw new InvalidValueException("Hình thức phải là CASH hoặc BANK_TRANSFER");
        return value;
    }

    /** Mọi dòng chọn từ bảng và không phải tài sản: hiện nút "ghi đã mua gấp". */
    private static boolean urgentEligible(ProcurementRequestRow row) {
        return row.type() != ProcurementType.ASSET
                && !row.lines().isEmpty()
                && row.lines().stream().allMatch(l -> l.urgentItemId() != null);
    }

    // ---- Đọc -----------------------------------------------------------------------------------------------------

    /**
     * Quản lý viện, Kế toán: mọi yêu cầu; Phụ trách bộ phận: yêu cầu của bộ phận mình; người khác: yêu cầu do mình lập
     * (api-019 GET /procurement-requests).
     */
    @Transactional(readOnly = true)
    public List<ProcurementRequestRow> list(Long departmentId, ProcurementStatus status) {
        // Quyền xem theo vai trò không gắn đối tượng (Điều dưỡng phạm vi ASSIGNED, ⁴⁴); hàng lọc theo người dùng bên
        // dưới
        if (!permissions.permissions(user).contains(new PermissionKey(Function.PURCHASE_REQUEST, Operation.VIEW)))
            throw new PermissionDeniedException("Không có quyền xem yêu cầu mua sắm");
        if (user.roles().contains(Role.NURSING_HOME_MANAGER) || user.roles().contains(Role.ACCOUNTANT))
            return store.list(null, null, departmentId, status);
        long staff = staff();
        var api = duties.getObject();
        Set<Long> led = api.departmentOf(staff, time.now())
                .filter(d -> api.departmentLead(d).filter(l -> l == staff).isPresent())
                .map(Set::of)
                .orElse(Set.of());
        return store.list(led, staff, departmentId, status);
    }

    /**
     * "Đã nhận" của api-019 (FR-008d, 11.7): chỉ loại MEDICATION; mọi dòng có lần tiếp nhận Đạt theo
     * {@link ProcurementIntakePort} (006 cài); thiếu bean thì chưa biết ({@code null}).
     */
    /**
     * Lệnh người xem làm được trên yêu cầu (api-019 {@code allowedCommands}, chủ dự án duyệt 2026-11-10; chỉ để hiện nút,
     * lệnh vẫn kiểm lại khi gọi). Theo đúng điều kiện trạng thái, quyền và người thực hiện của từng lệnh ở trên;
     * {@code update} là sửa Nháp (PUT).
     */
    public List<String> allowedCommands(ProcurementRequestRow row) {
        Long me = user.staffId().orElse(null);
        if (me == null) return List.of();
        var granted = permissions.allowedCommands(
                user,
                target(row.id()),
                Map.of(
                        "UPDATE", new PermissionKey(Function.PURCHASE_REQUEST, Operation.UPDATE),
                        "APPROVE", new PermissionKey(Function.PURCHASE_REQUEST, Operation.APPROVE)));
        boolean update = granted.contains("UPDATE");
        boolean approve = granted.contains("APPROVE");
        boolean creator = row.createdByStaffId() == me;
        boolean lead = duties.getObject()
                .departmentLead(row.departmentId())
                .filter(l -> l.longValue() == me)
                .isPresent();
        boolean author = lead || nurseAuthor(row.type(), row.departmentId());
        boolean reconciler =
                user.roles().contains(Role.ACCOUNTANT) && !Objects.equals(row.purchaseRecordedByStaffId(), me);
        boolean accountantRole = user.roles().contains(Role.ACCOUNTANT);
        var commands = new ArrayList<String>();
        switch (row.status()) {
            case DRAFT -> {
                if (update && creator && author) commands.addAll(List.of("update", "submit"));
                if (update && creator) commands.add("cancel");
                if (update && lead && urgentEligible(row)) commands.add("record-urgent-purchase");
            }
            case PENDING_APPROVAL -> {
                if (update && creator) commands.add("withdraw");
                if (approve) commands.addAll(List.of("approve", "reject"));
                if (update && lead && urgentEligible(row)) commands.add("record-urgent-purchase");
            }
            case APPROVED -> {
                if (update && lead) commands.addAll(List.of("record-purchased", "cancel"));
                if (update && accountantRole && row.advance() == null && !row.selfAdvanced())
                    commands.add("record-advance");
            }
            case AWAITING_REIMBURSEMENT -> {
                if (update && reconciler) commands.add("confirm-reimbursement");
            }
            case PENDING_RECONCILIATION -> {
                if (approve && row.excessAwaitingApproval()) commands.add("approve-excess");
                if (update && reconciler) {
                    if (!row.excessAwaitingApproval()) commands.add("confirm-match");
                    commands.addAll(List.of("return-for-reconciliation", "record-discrepancy"));
                }
            }
            case DISCREPANCY -> {
                if (row.discrepancyResolution() == null) {
                    if (approve) commands.add("resolve-discrepancy");
                } else if ("REQUEST_REFUND".equals(row.discrepancyResolution())
                        && user.roles().contains(Role.ACCOUNTANT)) commands.add("confirm-refund");
            }
            default -> {}
        }
        return List.copyOf(commands);
    }

    public Boolean received(ProcurementRequestRow row) {
        if (row.type() != ProcurementType.MEDICATION) return null;
        var source = intakes.getIfAvailable();
        if (source == null) return null;
        var passed = source.passedLineIds(row.id());
        for (int i = 0; i < row.lines().size(); i++)
            if (!passed.contains(ProcurementLineId.of(row.id(), i))) return false;
        return true;
    }

    // ---- Dùng chung ----------------------------------------------------------------------------------------------

    /** Tổng dự kiến = tổng thành tiền các dòng, thành tiền làm tròn tới đồng (FR-008). */
    private ProcurementContent normalize(ProcurementContent draft) {
        if (draft.type() == null) throw new InvalidValueException("Cần loại yêu cầu");
        new Reason(draft.reason());
        if (draft.lines() == null || draft.lines().isEmpty()) throw new InvalidValueException("Cần ít nhất một dòng");
        if (draft.lines().size() > ProcurementLineId.MAX_LINES)
            throw new InvalidValueException("Tối đa " + ProcurementLineId.MAX_LINES + " dòng mỗi yêu cầu");
        if (draft.type() == ProcurementType.MEDICATION)
            throw new InvalidValueException("Viện không cấp thuốc nên không lập yêu cầu mua sắm loại thuốc (Q-461)");
        if (draft.priority() != null && !Set.of("NORMAL", "URGENT").contains(draft.priority()))
            throw new InvalidValueException("Mức ưu tiên không hợp lệ");
        if (draft.originalRequestId() != null && !store.exists(draft.originalRequestId()))
            throw new InvalidValueException("Yêu cầu gốc không tồn tại");
        boolean medication = draft.type() == ProcurementType.MEDICATION;
        var lines = new ArrayList<Line>();
        long total = 0;
        for (var line : draft.lines()) {
            if (line == null
                    || line.name() == null
                    || line.name().isBlank()
                    || line.quantity() == null
                    || line.quantity().signum() <= 0
                    || line.estimatedUnitPrice() < 0)
                throw new InvalidValueException("Dòng cần tên, số lượng dương, đơn giá dự kiến không âm");
            if (medication
                    && (line.residentId() == null
                            || line.prescriptionId() == null
                            || blank(line.activeIngredient())
                            || blank(line.strength())
                            || blank(line.dosageForm())
                            || blank(line.unit())))
                throw new InvalidValueException(
                        "Dòng thuốc cần người cao tuổi, đơn thuốc, hoạt chất, hàm lượng, dạng, đơn vị (FR-008d)");
            long amount = line.quantity()
                    .multiply(BigDecimal.valueOf(line.estimatedUnitPrice()))
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValueExact();
            total += amount;
            lines.add(new Line(
                    line.name().strip(),
                    line.quantity(),
                    line.estimatedUnitPrice(),
                    amount,
                    line.residentId(),
                    line.prescriptionId(),
                    line.activeIngredient(),
                    line.strength(),
                    line.dosageForm(),
                    line.unit(),
                    line.urgentItemId()));
        }
        return new ProcurementContent(
                draft.departmentId(),
                draft.type(),
                draft.priority(),
                draft.neededBy(),
                draft.relatedFileIds(),
                List.copyOf(lines),
                total,
                draft.reason().strip(),
                draft.neededOn(),
                draft.reference(),
                draft.originalRequestId());
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private void requireCreatePermission(ProcurementContent content) {
        var key = new PermissionKey(Function.PURCHASE_REQUEST, Operation.CREATE);
        if (permissions.hasPermission(user, key, Target.UNSPECIFIED).allowed()) return;
        boolean perResident = content.type() == ProcurementType.MEDICATION
                && content.lines().stream()
                        .allMatch(l -> permissions
                                .hasPermission(user, key, new Target(ENTITY, null, l.residentId(), null))
                                .allowed());
        if (!perResident) throw new PermissionDeniedException("Không có quyền lập yêu cầu mua sắm");
    }

    /** Điều dưỡng của bộ phận với loại thuốc (FR-008d); còn lại Phụ trách bộ phận (FR-008). */
    private boolean nurseAuthor(ProcurementType type, long departmentId) {
        return type == ProcurementType.MEDICATION
                && user.roles().contains(Role.NURSING_STAFF)
                && duties.getObject()
                        .departmentOf(staff(), time.now())
                        .filter(d -> d == departmentId)
                        .isPresent();
    }

    private void requireAuthor(ProcurementType type, long departmentId) {
        if (!nurseAuthor(type, departmentId)) requireDepartmentLead(departmentId);
    }

    /**
     * FR-008d, research W-05: người lập xem được HEALTH của người cao tuổi của dòng (không cấp thêm quyền); Điều dưỡng
     * không là Phụ trách bộ phận chỉ với người trong phạm vi phân công; đơn là đơn nguồn viện chưa kết thúc của người đó.
     */
    private void checkMedicationLines(ProcurementContent content) {
        if (content.type() != ProcurementType.MEDICATION) return;
        var source = prescriptions.getIfAvailable();
        if (source == null)
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE, "SOURCE_UNAVAILABLE", "Chưa có nguồn đơn thuốc của 006");
        boolean lead = duties.getObject()
                .departmentLead(content.departmentId())
                .filter(l -> l == staff())
                .isPresent();
        for (var line : content.lines()) {
            var resident = new Target("M01.RESIDENT", Long.toString(line.residentId()), line.residentId(), null);
            if (!lead && !scope.inScope(user, resident))
                throw new PermissionDeniedException("Người cao tuổi ngoài phạm vi phân công");
            if (visibility.canView(user, InfoGroup.HEALTH, resident) != Visibility.FULL)
                throw new PermissionDeniedException("Người lập không xem được thông tin thuốc của người cao tuổi này");
            if (source.unendedFacilityPrescriptions(line.residentId()).stream()
                    .noneMatch(p -> p.prescriptionId() == line.prescriptionId()))
                throw new ConditionNotMetException(List.of(new UnmetCondition(
                        "PRESCRIPTION_NOT_FACILITY_UNENDED",
                        "Đơn không phải đơn nguồn viện Hiệu lực, Tạm dừng, Chờ hiệu lực của người cao tuổi của dòng",
                        "FR-008d",
                        "M11",
                        false)));
        }
    }

    /** Q-292: bộ phận chưa có Phụ trách thì chặn và nhắc Quản lý viện; Phụ trách khác người dùng thì 403. */
    private void requireDepartmentLead(long departmentId) {
        long staff = staff();
        var lead = duties.getObject().departmentLead(departmentId);
        if (lead.isEmpty()) {
            notices.departmentLeadMissing(departmentId);
            throw conflict("DEPARTMENT_LEAD_MISSING", "Bộ phận chưa có Phụ trách bộ phận; Quản lý viện cần chỉ định");
        }
        if (lead.get() != staff)
            throw new PermissionDeniedException(
                    "NOT_DEPARTMENT_LEAD", "Chỉ Phụ trách bộ phận của bộ phận này thực hiện lệnh", Map.of());
    }

    private void requireCreator(ProcurementRequestRow row) {
        if (row.createdByStaffId() != staff())
            throw new PermissionDeniedException("PERMISSION_DENIED", "Chỉ người lập thực hiện lệnh này", Map.of());
    }

    /** BR-M11-19, Q-293: người ghi đã mua không đối chiếu; chỉ Kế toán đối chiếu. */
    private void requireReconciler(ProcurementRequestRow row) {
        if (Objects.equals(row.purchaseRecordedByStaffId(), staff()))
            throw conflict("PURCHASE_RECORDER_CANNOT_RECONCILE", "Người ghi đã mua không đối chiếu yêu cầu này");
        if (!user.roles().contains(Role.ACCOUNTANT))
            throw new PermissionDeniedException("PERMISSION_DENIED", "Chỉ Kế toán đối chiếu chứng từ", Map.of());
    }

    private ProcurementRequestRow locked(long id) {
        return store.lock(id).orElseThrow(NotFoundException::new);
    }

    private static void requireStatus(ProcurementRequestRow row, ProcurementStatus... allowed) {
        if (!Arrays.asList(allowed).contains(row.status()))
            throw conflict(
                    "STATE_CHANGED", "Yêu cầu đang ở trạng thái " + row.status() + ", không thực hiện được lệnh");
    }

    private long staff() {
        return user.staffId()
                .orElseThrow(() -> new PermissionDeniedException("Chỉ tài khoản nhân viên thực hiện lệnh mua sắm"));
    }

    private void move(
            ProcurementRequestRow row,
            ProcurementStatus to,
            String command,
            String reason,
            Map<String, Object> columns,
            List<RecipientGroup> recipients) {
        move(row, to, command, reason, columns, recipients, null);
    }

    private void move(
            ProcurementRequestRow row,
            ProcurementStatus to,
            String command,
            String reason,
            Map<String, Object> columns,
            List<RecipientGroup> recipients,
            String titleText) {
        var now = time.now();
        boolean last = to == RECONCILED || to == REJECTED || to == CANCELLED;
        store.transition(row.id(), to, reason, last ? now : null, columns);
        record(row.id(), command.toUpperCase(Locale.ROOT).replace('-', '_'), row.status(), to, reason, columns);
        var notifications = notices.request(
                "PROCUREMENT_REQUEST_" + to.name(),
                row.id(),
                Integer.toString(row.version() + 1),
                "Yêu cầu mua sắm #" + row.id() + ": " + (titleText != null ? titleText : title(to, command)),
                recipients);
        publish(row.id(), row.departmentId(), row.type(), row.status(), to, command, notifications);
    }

    private static String title(ProcurementStatus to, String command) {
        if ("resolve-discrepancy".equals(command) && to == DISCREPANCY)
            return "Quản lý viện yêu cầu bộ phận hoàn tiền, Kế toán xác nhận khi đã hoàn";
        if ("approve-excess".equals(command))
            return "phần vượt số được duyệt đã được chấp nhận, chờ đối chiếu chứng từ";
        if ("record-urgent-purchase".equals(command))
            return "đã mua gấp theo bảng Hàng được phép mua gấp, chờ đối chiếu chứng từ";
        if ("record-advance".equals(command)) return "Kế toán đã ghi đã đưa tiền cho bộ phận";
        if ("confirm-reimbursement".equals(command)) return "đã thanh toán cho người mua, đã đối chiếu";
        return switch (to) {
            case DRAFT -> "đã rút lại về Nháp";
            case PENDING_APPROVAL -> "chờ duyệt chi phí";
            case APPROVED -> "đã duyệt, cần ghi đã mua";
            case PENDING_RECONCILIATION -> "chờ đối chiếu chứng từ";
            case DISCREPANCY -> "lệch chứng từ, cần xử lý";
            case AWAITING_REIMBURSEMENT -> "đã đối chiếu, chờ Kế toán thanh toán cho người mua";
            case RECONCILED -> "đã đối chiếu";
            case REJECTED -> "bị từ chối";
            case CANCELLED -> "đã hủy";
        };
    }

    private void publish(
            long id,
            long departmentId,
            ProcurementType type,
            ProcurementStatus from,
            ProcurementStatus to,
            String command,
            List<NotificationRequest> notifications) {
        events.publishEvent(
                new ProcurementRequestChanged(id, departmentId, type, from, to, command, time.now(), notifications));
    }

    private void record(
            long id, String action, ProcurementStatus from, ProcurementStatus to, String reason, Map<String, ?> after) {
        var data = new LinkedHashMap<String, Object>();
        after.forEach((k, v) -> data.put(k, v instanceof List<?> list ? List.copyOf(list) : v));
        data.put("status", to.name());
        var entry = AuditLogEntry.builder()
                .action(new AuditAction("PROCUREMENT_" + action, reason != null))
                .entity(ENTITY, id)
                .before(from == null ? Map.of() : Map.of("status", from.name()))
                .after(data);
        if (reason != null) entry.reason(new Reason(reason));
        audit.write(entry.build());
    }

    private static BusinessException conflict(String code, String message) {
        return new BusinessException(HttpStatus.CONFLICT, code, message);
    }
}
