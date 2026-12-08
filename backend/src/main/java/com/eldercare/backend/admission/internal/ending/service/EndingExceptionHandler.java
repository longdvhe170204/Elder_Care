package com.eldercare.backend.admission.internal.ending.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.administration.approval.api.dto.ResultRef;
import com.eldercare.backend.administration.approval.api.spi.RequestTypeHandler;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.auditlog.api.dto.Basis;
import com.eldercare.backend.admission.api.events.EndingExceptionApproved;
import com.eldercare.backend.admission.internal.death.service.PostDeathTaskService;
import com.eldercare.backend.admission.internal.ending.domain.EndingConditionCode;
import com.eldercare.backend.admission.internal.ending.persistence.ResidencyEndingStore;
import com.eldercare.backend.admission.internal.transition.service.ResidencyLock;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Loại yêu cầu {@code M02.ENDING_EXCEPTION} (FR-064, Q-379, Q-313; research T-09): ngoại lệ cho một điều kiện (a) → (d),
 * (h) của hồ sơ kết thúc. Nội dung {@code {residencyEndingId, conditionCode}}. Hành chính lập; Kế toán chỉ với ý tiền của (h)
 * ({@code END_H_SETTLEMENT}, Phụ lục 27 chú thích 39); Quản lý viện duyệt. Mục quyết toán của danh sách việc sau qua đời
 * (FR-071a, Q-387) dùng cùng loại với nội dung {@code {residentId, basis = POST_DEATH, conditionCode}} và chỉ nhận {@code
 * END_H_SETTLEMENT}; dòng ngoại lệ khi đó không gắn hồ sơ kết thúc. {@code END_E_HANDOVER} và {@code
 * END_H_SETTLEMENT_CONFIRMATION} không có ngoại lệ (422). Có ngày hiệu lực là ngày duyệt nên áp dụng ngay: thêm dòng ngoại lệ
 * và báo 017 tính lại điều kiện quyết toán. Hồ sơ không còn Đang chuẩn bị thì không duyệt, không áp dụng được.
 */
@Component
class EndingExceptionHandler implements RequestTypeHandler {

    static final String TYPE = "M02.ENDING_EXCEPTION";
    /** Đối tượng của yêu cầu ngoại lệ ý tiền (h); chú thích 39 cho phép Kế toán khi đối tượng này. */
    static final String SETTLEMENT_ENTITY = "M02.ENDING_EXCEPTION.SETTLEMENT";

    static final AuditAction APPROVED = new AuditAction("M02_ENDING_EXCEPTION_APPROVED", false);

    private final ResidencyEndingStore store;
    private final PostDeathTaskService postDeathTasks;
    private final ResidencyLock residencyLock;
    private final AuditLogApi auditLog;
    private final ApplicationEventPublisher events;
    private final BusinessTime time;
    private final ObjectProvider<CurrentUser> currentUser;

    EndingExceptionHandler(
            ResidencyEndingStore store,
            PostDeathTaskService postDeathTasks,
            ResidencyLock residencyLock,
            AuditLogApi auditLog,
            ApplicationEventPublisher events,
            BusinessTime time,
            ObjectProvider<CurrentUser> currentUser) {
        this.store = store;
        this.postDeathTasks = postDeathTasks;
        this.residencyLock = residencyLock;
        this.auditLog = auditLog;
        this.events = events;
        this.time = time;
        this.currentUser = currentUser;
    }

    @Override
    public String typeCode() {
        return TYPE;
    }

    @Override
    public void validateContent(JsonNode content) {
        if (!postDeath(content)) {
            throw new InvalidValueException("Hồ sơ kết thúc lưu trú không có ngoại lệ (BF-10)");
        }
        residentId(content);
        if (code(content) != EndingConditionCode.END_H_SETTLEMENT) {
            throw new InvalidValueException(
                    "Danh sách việc sau qua đời chỉ có ngoại lệ cho mục quyết toán số dư và tiền cọc (FR-071a)");
        }
        CurrentUser user = currentUser.getObject();
        if (!user.roles().contains(Role.OFFICE_STAFF) && !user.roles().contains(Role.ACCOUNTANT)) {
            throw new PermissionDeniedException("Hành chính hoặc Kế toán lập ngoại lệ mục quyết toán (FR-071a)");
        }
    }

    /** Hành chính, Kế toán (chú thích 39) lập (Phụ lục 27 dòng "Kết thúc lưu trú, qua đời", ô T). */
    @Override
    public PermissionKey createPermission() {
        return new PermissionKey(Function.RESIDENCY_END_DEATH, Operation.CREATE);
    }

    /** Quản lý viện duyệt (ô D). */
    @Override
    public PermissionKey approvePermission() {
        return new PermissionKey(Function.RESIDENCY_END_DEATH, Operation.APPROVE);
    }

    @Override
    public Target scope(JsonNode content) {
        return new Target(SETTLEMENT_ENTITY, null, residentId(content), null);
    }

    @Override
    public List<UnmetCondition> checkOnApprove(ApprovalRequestView request) {
        return notPreparing(request);
    }

    @Override
    public List<UnmetCondition> checkApplyConditions(ApprovalRequestView request) {
        return notPreparing(request);
    }

    /** DBR: mỗi yêu cầu cho đúng một dòng ngoại lệ. Ngoại lệ của mục quyết toán sau qua đời: không gắn hồ sơ kết thúc, báo 017 tính lại (FR-071a). */
    @Override
    public ResultRef apply(ApprovalRequestView request, LocalDate actualEffectiveDate) {
        long residentId = residentId(request.content());
        residencyLock.lock(residentId);
        long id =
                store.insertException(null, residentId, EndingConditionCode.END_H_SETTLEMENT, request.id(), time.now());
        auditLog.write(AuditLogEntry.builder()
                .action(APPROVED)
                .entity(PostDeathTaskService.ENTITY_TYPE, postDeathTasks.recordIdOf(residentId))
                .resident(residentId)
                .after(Map.of("conditionCode", EndingConditionCode.END_H_SETTLEMENT.name(), "exceptionId", id))
                .basis(new Basis(null, request.id(), null, null))
                .build());
        events.publishEvent(new EndingExceptionApproved(null, residentId, EndingConditionCode.END_H_SETTLEMENT.name()));
        return new ResultRef("M02.ENDING_CONDITION_EXCEPTION", String.valueOf(id));
    }

    private List<UnmetCondition> notPreparing(ApprovalRequestView request) {
        return postDeathTasks.settlementExceptionAllowed(residentId(request.content()))
                ? List.of()
                : List.of(new UnmetCondition(
                        "POST_DEATH_SETTLEMENT_NOT_OPEN",
                        "Danh sách việc sau qua đời đã đóng hoặc mục quyết toán đã xong nên không áp dụng ngoại lệ"
                                + " (FR-071a, FR-072)"));
    }

    private static boolean postDeath(JsonNode content) {
        JsonNode basis = content == null ? null : content.get("basis");
        return basis != null && basis.isString() && ResidencyEndingService.POST_DEATH_BASIS.equals(basis.asString());
    }

    private static long residentId(JsonNode content) {
        JsonNode id = content == null ? null : content.get("residentId");
        if (id == null || !id.isIntegralNumber() || id.asLong() <= 0) {
            throw new InvalidValueException("Nội dung cần residentId là mã số nguyên dương");
        }
        return id.asLong();
    }

    private static EndingConditionCode code(JsonNode content) {
        JsonNode code = content == null ? null : content.get("conditionCode");
        if (code == null || !code.isString()) {
            throw new InvalidValueException("Nội dung cần conditionCode");
        }
        return ResidencyEndingService.exceptionCode(code.asString());
    }
}
