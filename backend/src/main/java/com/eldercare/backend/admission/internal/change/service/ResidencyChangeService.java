package com.eldercare.backend.admission.internal.change.service;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.ScopeApi;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.spi.StaffProfileApi;
import com.eldercare.backend.administration.account.api.spi.StaffStatus;
import com.eldercare.backend.administration.approval.api.ApprovalRequestApi;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestDetails;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.administration.approval.api.dto.CreateRequest;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogRecord;
import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.api.dto.ContractStatus;
import com.eldercare.backend.admission.api.events.AddendumSigningAppointmentNotice;
import com.eldercare.backend.admission.api.events.CareLevelReassessmentRequested;
import com.eldercare.backend.admission.api.events.RepresentativeRequestNeedsCompletion;
import com.eldercare.backend.admission.api.spi.RepresentativePort;
import com.eldercare.backend.admission.internal.change.domain.Addendum;
import com.eldercare.backend.admission.internal.change.domain.ChangeType;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeDigest;
import com.eldercare.backend.admission.internal.change.domain.ResidentOpinion;
import com.eldercare.backend.admission.internal.change.domain.RoomTypeOption;
import com.eldercare.backend.admission.internal.change.domain.ServiceOption;
import com.eldercare.backend.admission.internal.change.persistence.AddendumStore;
import com.eldercare.backend.admission.internal.change.persistence.ResidentOpinionStore;
import com.eldercare.backend.admission.internal.contract.domain.Contract;
import com.eldercare.backend.admission.internal.contract.domain.ContractVersion;
import com.eldercare.backend.admission.internal.contract.persistence.ContractStore;
import com.eldercare.backend.admission.internal.contract.service.ContractService;
import com.eldercare.backend.admission.internal.transition.service.ResidencyLock;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.data.BusinessCommand;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.file.FileApi;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.web.VersionEtag;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Lập và xem yêu cầu thay đổi lưu trú (FR-037 → FR-040, FR-043; api-004 tag {@code change-requests}). Yêu cầu là một yêu cầu
 * phê duyệt của 000, loại {@code M02.RESIDENCY_CHANGE}; lệnh này luôn lập ở Nháp, gửi duyệt, duyệt, từ chối, hủy qua 000.
 * Hệ thống chỉ điền giá trị trước và ảnh hưởng chi phí (FR-038), không tự lập yêu cầu (Q-306). Phụ lục do {@link
 * ResidencyChangeHandler} tạo khi yêu cầu được duyệt.
 */
@Service
public class ResidencyChangeService {

    /** Yêu cầu kèm các số liệu tính lúc đọc. */
    public record View(
            ApprovalRequestDetails details,
            ResidencyChangeContent content,
            Long addendumId,
            String requestedBy,
            boolean requestedAtFacility,
            ResidencyChangeHandler.CareLevelReview careLevelReview,
            boolean financeVisible,
            Target target,
            Optional<Addendum> addendum,
            Optional<com.eldercare.backend.resident.api.dto.AssessmentSummary> assessed,
            Optional<ResidentOpinion> currentOpinion,
            boolean currentOpinionOutdated,
            List<String> warnings,
            String returnReason,
            String newBedLocation) {}

    /** Hành động Trả về nháp do 000 ghi nhật ký kèm lý do (FR-043e); đọc lại để Hành chính thấy lý do trên chi tiết. */
    private static final AuditAction RETURNED_TO_DRAFT = new AuditAction("REQUEST_RETURNED_TO_DRAFT", true);

    private static final String APPROVAL_ENTITY = "M15.APPROVAL_REQUEST";

    private final ContractStore contracts;
    private final AddendumStore addenda;
    private final ResidencyChangeRules rules;
    private final ResidencyChangeHandler handler;
    private final ApplicationEventPublisher events;
    private final BusinessTime time;
    private final ObjectProvider<ApprovalRequestApi> approvals;
    private final ObjectProvider<CurrentUser> currentUser;
    private final ObjectProvider<AccountApi> accounts;
    private final ObjectProvider<PermissionApi> permissions;
    private final FileApi files;
    private final ObjectProvider<RepresentativePort> representatives;
    private final AuditLogApi auditLog;
    private final ResidencyLock residencyLock;
    private final ObjectProvider<StaffProfileApi> staff;
    private final ResidentOpinionStore opinions;
    private final ObjectProvider<ScopeApi> scopes;

    ResidencyChangeService(
            ResidencyLock residencyLock,
            ObjectProvider<StaffProfileApi> staff,
            ResidentOpinionStore opinions,
            ObjectProvider<ScopeApi> scopes,
            ObjectProvider<RepresentativePort> representatives,
            AuditLogApi auditLog,
            ContractStore contracts,
            AddendumStore addenda,
            ResidencyChangeRules rules,
            ResidencyChangeHandler handler,
            ApplicationEventPublisher events,
            BusinessTime time,
            ObjectProvider<ApprovalRequestApi> approvals,
            ObjectProvider<CurrentUser> currentUser,
            ObjectProvider<AccountApi> accounts,
            ObjectProvider<PermissionApi> permissions,
            FileApi files) {
        this.residencyLock = residencyLock;
        this.staff = staff;
        this.opinions = opinions;
        this.scopes = scopes;
        this.representatives = representatives;
        this.auditLog = auditLog;
        this.files = files;
        this.contracts = contracts;
        this.addenda = addenda;
        this.rules = rules;
        this.handler = handler;
        this.events = events;
        this.time = time;
        this.approvals = approvals;
        this.currentUser = currentUser;
        this.accounts = accounts;
        this.permissions = permissions;
    }

    /**
     * Hợp đồng của yêu cầu: {@code contractId} nếu có; không thì hợp đồng Hiệu lực của {@code residentId} (Bác sĩ không
     * xem được hợp đồng nên lập theo người cao tuổi, FR-039). Không có hợp đồng Hiệu lực thì 409 {@code CONTRACT_NOT_ACTIVE}.
     */
    public long contractFor(Long contractId, Long residentId) {
        if (contractId != null) {
            return contractId;
        }
        if (residentId == null) {
            throw new InvalidValueException("Cần contractId hoặc residentId");
        }
        return contracts.ofResident(residentId).stream()
                .filter(c -> c.status() == ContractStatus.ACTIVE)
                .map(Contract::id)
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.CONFLICT,
                        "CONTRACT_NOT_ACTIVE",
                        "Người cao tuổi hiện không có hợp đồng nào đang trong trạng thái Hiệu lực."));
    }

    /** Đối tượng của hợp đồng để kiểm quyền; không có hợp đồng thì 404. */
    public Target targetOf(long contractId) {
        Contract contract = contracts.find(contractId).orElseThrow(NotFoundException::new);
        return ContractService.target(contract.id(), contract.residentId());
    }

    /**
     * Lập yêu cầu ở Nháp. {@code input} là {@code {contractId, changeTypes, newValue, reference?}}; ngày hiệu lực mong muốn
     * không sớm hơn ngày bắt đầu hợp đồng gốc (FR-040), hợp đồng phải Hiệu lực (FR-037).
     */
    // [BF-08 B2] Kiểm lý do + quyền, tự điền giá trị trước khi đổi, tạo yêu cầu Nháp
    @BusinessCommand(requiresReason = true)
    @RequiresPermission(function = Function.RESIDENCY_CHANGE_REQUEST, operation = Operation.CREATE)
    @Transactional
    public View create(Target target, JsonNode input, LocalDate requestedEffectiveDate, Reason reason) {
        ResidencyChangeContent change = ResidencyChangeContent.parse(input);
        Contract contract = contracts.find(change.contractId()).orElseThrow(NotFoundException::new);
        ObjectNode content = withSystemValues(input, change, contract, requestedEffectiveDate);
        // Dấu quyết định của người đại diện chỉ do lệnh continue-after-assessment ghi (Q-565)
        content.remove(ResidencyChangeHandler.CONTINUED_AFTER_ASSESSMENT);
        ApprovalRequestView request = approvals
                .getObject()
                .create(new CreateRequest(ResidencyChangeHandler.TYPE, content, requestedEffectiveDate, reason, false));
        addenda.addAttributes(
                request.id(), contract.id(), contract.residentId(), change.changeTypes(), request.requesterId());
        handler.created(change, request.id());
        CurrentUser user = currentUser.getObject();
        if (handler.careLevelReview(request).isPresent()) {
            // Q-564: đổi mức (tăng hay hạ) chờ Bác sĩ đánh giá lại trước, Hành chính hoàn thiện sau
            events.publishEvent(new CareLevelReassessmentRequested(request.id(), contract.residentId(), time.now()));
        } else if (user.type() == AccountType.FAMILY_MEMBER) {
            events.publishEvent(
                    new RepresentativeRequestNeedsCompletion(request.id(), contract.residentId(), time.now()));
        }
        return view(approvals.getObject().detail(request.id()));
    }

    /**
     * Sửa yêu cầu còn Nháp (T043, T047; FR-038, FR-039): cùng kiểm như lúc lập, điền lại giá trị trước và ảnh hưởng chi
     * phí, rồi sửa qua {@code ApprovalRequestApi.editDraft} trong transaction này (người sửa theo {@code mayActOnDraft},
     * Nháp, {@code If-Match}, nhật ký do 000 kiểm). Không xem được hoặc không phải loại này thì 404. Quyền lập như lệnh
     * lập, trên hợp đồng của nội dung mới ({@code target}).
     */
    @BusinessCommand(requiresReason = true)
    @RequiresPermission(function = Function.RESIDENCY_CHANGE_REQUEST, operation = Operation.CREATE)
    @Transactional
    public View edit(
            Target target,
            long approvalRequestId,
            String ifMatch,
            JsonNode input,
            LocalDate requestedEffectiveDate,
            Reason reason) {
        ApprovalRequestView current =
                approvals.getObject().detail(approvalRequestId).request();
        if (!ResidencyChangeHandler.TYPE.equals(current.type())) {
            throw new NotFoundException();
        }
        if (!handler.mayActOnDraft(currentUser.getObject(), current)) {
            throw new PermissionDeniedException("Chỉ người yêu cầu được thực hiện lệnh này");
        }
        ResidencyChangeContent change = ResidencyChangeContent.parse(input);
        Contract contract = contracts.find(change.contractId()).orElseThrow(NotFoundException::new);
        ObjectNode content = withSystemValues(input, change, contract, requestedEffectiveDate);
        // Q-564: giữ lựa chọn tiếp tục của gia đình khi sửa nháp mà không đổi mức đề nghị
        JsonNode continued = current.content().get(ResidencyChangeHandler.CONTINUED_AFTER_ASSESSMENT);
        if (continued != null
                && !content.has(ResidencyChangeHandler.CONTINUED_AFTER_ASSESSMENT)
                && java.util.Objects.equals(
                        ResidencyChangeContent.parse(current.content()).careLevel(), change.careLevel())) {
            content.set(ResidencyChangeHandler.CONTINUED_AFTER_ASSESSMENT, continued);
        }
        approvals.getObject().editDraft(approvalRequestId, ifMatch, content, requestedEffectiveDate, reason);
        addenda.replaceAttributes(
                approvalRequestId,
                contract.id(),
                contract.residentId(),
                change.changeTypes(),
                currentUser.getObject().accountId());
        return view(approvals.getObject().detail(approvalRequestId));
    }

    /** Quyết định của gia đình sau khi Bác sĩ đánh giá khác mức đề nghị (Q-564); rút đề nghị thì hủy yêu cầu như thường. */
    public enum CareLevelDecision {
        /** Giữ mức gia đình đề nghị dù Bác sĩ đánh giá khác. */
        KEEP_REQUESTED,
        /** Đồng ý theo mức Bác sĩ đánh giá: mức đề nghị của yêu cầu đổi thành mức đó. */
        FOLLOW_ASSESSMENT
    }

    /**
     * Q-564 (D chốt 2026-12-19): Bác sĩ đánh giá lại khác mức đề nghị; Bác sĩ trao đổi với gia đình rồi ghi quyết định ngay
     * lúc xác nhận đánh giá: giữ mức đề nghị, hoặc theo mức Bác sĩ (mức đề nghị đổi thành mức đánh giá, tính lại chi phí).
     * Rút đề nghị thì hủy yêu cầu như thường. Chỉ Bác sĩ ghi (D bỏ phần Hành chính ghi thay 2026-12-20, Q-565); yêu cầu
     * phải đang chờ quyết định (409 {@code CARE_LEVEL_DECISION_NOT_PENDING}). Ghi quyết định vào nội dung để Hành chính
     * xem; Hành chính được báo hoàn thiện rồi gửi duyệt.
     */
    @BusinessCommand(requiresReason = false)
    @Transactional
    public View continueAfterAssessment(long approvalRequestId, CareLevelDecision decision, String note) {
        ApprovalRequestView current =
                approvals.getObject().detail(approvalRequestId).request();
        if (!ResidencyChangeHandler.TYPE.equals(current.type())) {
            throw new NotFoundException();
        }
        CurrentUser user = currentUser.getObject();
        // Gia đình không tự ghi (D chốt 2026-12-19): Bác sĩ trao đổi rồi ghi; không còn Hành chính ghi thay (D
        // 2026-12-20)
        if (user.type() == AccountType.FAMILY_MEMBER || !user.roles().contains(Role.DOCTOR)) {
            throw new PermissionDeniedException("Chỉ Bác sĩ được ghi quyết định của người đại diện");
        }
        if (!"DRAFT".equals(current.status())
                || handler.careLevelReview(current)
                        .filter(r -> r == ResidencyChangeHandler.CareLevelReview.AWAITING_FAMILY_DECISION)
                        .isEmpty()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "CARE_LEVEL_DECISION_NOT_PENDING",
                    "Yêu cầu không ở bước chờ người đại diện quyết định sau khi Bác sĩ đánh giá lại.");
        }
        var assessed = handler.reassessment(current).orElseThrow();
        ObjectNode content = (ObjectNode) current.content().deepCopy();
        // Mức người đại diện đề nghị trước khi ghi quyết định, để chú thích "đề nghị ban đầu" khi theo mức Bác sĩ
        // (Q-565)
        String requestedBefore = content.path("newValue").path("careLevel").asString("");
        CareLevelDecision chosen = decision == null ? CareLevelDecision.KEEP_REQUESTED : decision;
        if (chosen == CareLevelDecision.FOLLOW_ASSESSMENT) {
            // Mức đề nghị đổi thành mức Bác sĩ đánh giá; giá trị trước và chi phí tính lại như khi sửa nháp. Q-571: mức
            // đó trùng mức hợp đồng thì bỏ phần đổi mức, các thay đổi khác giữ nguyên (chỉ có đổi mức thì web gọi Hủy)
            if (assessed.careLevel()
                    .name()
                    .equals(content.path("previousValue").path("careLevel").asString(""))) {
                var types = (ArrayNode) content.get("changeTypes");
                for (int i = types.size() - 1; i >= 0; i--) {
                    if (ChangeType.CARE_LEVEL.name().equals(types.get(i).asString())) types.remove(i);
                }
                ((ObjectNode) content.get("newValue")).remove("careLevel");
            } else {
                ((ObjectNode) content.get("newValue"))
                        .put("careLevel", assessed.careLevel().name());
            }
            ResidencyChangeContent change = ResidencyChangeContent.parse(content);
            Contract contract = contracts.find(change.contractId()).orElseThrow(NotFoundException::new);
            content = withSystemValues(content, change, contract, current.requestedEffectiveDate());
        }
        ObjectNode marker = content.putObject(ResidencyChangeHandler.CONTINUED_AFTER_ASSESSMENT);
        marker.put("assessmentId", assessed.id())
                .put("decision", chosen.name())
                .put("requestedCareLevel", requestedBefore)
                .put("decidedBy", user.accountId())
                .put("decidedAt", time.now().toString());
        if (note != null && !note.isBlank()) {
            marker.put("note", note.trim());
        }
        approvals
                .getObject()
                .editDraft(
                        approvalRequestId,
                        "\"" + current.version() + "\"",
                        content,
                        current.requestedEffectiveDate(),
                        current.reason() == null ? null : new Reason(current.reason()));
        events.publishEvent(new RepresentativeRequestNeedsCompletion(
                approvalRequestId, current.target().residentId(), time.now()));
        return view(approvals.getObject().detail(approvalRequestId));
    }

    /** Thân lệnh Ghi ý kiến người cao tuổi (FR-043h). */
    public record OpinionInput(
            ResidentOpinion.Opinion opinion, ResidentOpinion.Source source, String note, Long evidenceFileId) {}

    /** Chủ sở hữu tệp bằng chứng của ý kiến (Q-475): id là id của ý kiến. */
    public static final String OPINION_EVIDENCE_OWNER_TYPE = "M02.RESIDENCY_CHANGE_OPINION_EVIDENCE";

    /** Ý kiến kèm dấu "ghi trước khi nội dung thay đổi" (R18). */
    public record OpinionView(ResidentOpinion opinion, String recordedBy, boolean outdated) {}

    /**
     * Ghi ý kiến người cao tuổi về yêu cầu (FR-043h, Q-417): Hành chính, Bác sĩ; Điều dưỡng khi người cao tuổi trong phạm vi
     * phân công (403 với người khác); yêu cầu ở Nháp, Chờ duyệt (409 {@code REQUEST_NOT_OPEN}); ghi thêm, bản mới là hiện
     * hành; lưu dấu nội dung thực chất lúc ghi.
     */
    @BusinessCommand(requiresReason = false)
    @Transactional
    public List<OpinionView> recordOpinion(long approvalRequestId, OpinionInput input) {
        ApprovalRequestView request = opinionTarget(approvalRequestId, true);
        if (input == null || input.opinion() == null || input.source() == null) {
            throw new InvalidValueException("Cần ý kiến và nguồn của ý kiến");
        }
        String note = input.note() == null || input.note().isBlank()
                ? null
                : input.note().strip();
        if (note != null && note.length() > ResidentOpinion.NOTE_MAX) {
            throw new InvalidValueException("Ghi chú tối đa " + ResidentOpinion.NOTE_MAX + " ký tự");
        }
        requireOpinionEvidence(input.opinion(), input.source(), note, input.evidenceFileId());
        if (!("DRAFT".equals(request.status()) || "PENDING_APPROVAL".equals(request.status()))) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "REQUEST_NOT_OPEN",
                    "Chỉ ghi ý kiến người cao tuổi khi yêu cầu còn Nháp hoặc Chờ duyệt");
        }
        long opinionId = opinions.insert(
                approvalRequestId,
                request.target().residentId(),
                input.opinion(),
                input.source(),
                note,
                input.evidenceFileId(),
                ResidencyChangeDigest.of(request.content(), request.requestedEffectiveDate()),
                currentUser.getObject().accountId(),
                time.now());
        if (input.evidenceFileId() != null) {
            files.attach(input.evidenceFileId(), OPINION_EVIDENCE_OWNER_TYPE, opinionId);
        }
        return opinionViews(request);
    }

    /**
     * Q-475 cho ý kiến ở yêu cầu điều chỉnh (chủ dự án chốt 2026-11-30): người cao tuổi tự nói Đồng ý, Không đồng ý thì
     * cần tệp bản ký hoặc điểm chỉ; nhân viên ghi nhận hoặc Chưa nói được thì cần ghi chú hoàn cảnh, người chứng kiến.
     */
    static void requireOpinionEvidence(
            ResidentOpinion.Opinion opinion, ResidentOpinion.Source source, String note, Long evidenceFileId) {
        boolean selfStated =
                source == ResidentOpinion.Source.RESIDENT && opinion != ResidentOpinion.Opinion.UNABLE_TO_EXPRESS;
        if (selfStated && evidenceFileId == null) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "OPINION_EVIDENCE_REQUIRED",
                    "Người cao tuổi tự nói ý kiến thì cần tệp bản ký hoặc điểm chỉ (Q-475)");
        }
        if (!selfStated && (note == null || note.isBlank())) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "OPINION_NOTE_REQUIRED",
                    "Ghi hoàn cảnh ghi nhận ý kiến và người chứng kiến (Q-475)");
        }
    }

    /** Người xem được ý kiến của yêu cầu thì tải được tệp bằng chứng (Q-475). */
    @Transactional(readOnly = true)
    public boolean mayViewOpinion(long opinionId) {
        return opinions.requestOf(opinionId)
                .map(requestId -> {
                    try {
                        opinionTarget(requestId, false);
                        return true;
                    } catch (PermissionDeniedException | NotFoundException e) {
                        return false;
                    }
                })
                .orElse(false);
    }

    /**
     * Lịch sử ý kiến người cao tuổi của yêu cầu, mới nhất trước (FR-043h); người ghi được và Quản lý viện (người duyệt cần
     * xem ý kiến khi quyết định) xem được.
     */
    @Transactional(readOnly = true)
    public List<OpinionView> opinions(long approvalRequestId) {
        return opinionViews(opinionTarget(approvalRequestId, false));
    }

    private List<OpinionView> opinionViews(ApprovalRequestView request) {
        return opinions.ofRequest(request.id()).stream()
                .map(o -> new OpinionView(
                        o, accounts.getObject().fullName(o.recordedBy()).orElse(null), handler.outdated(request, o)))
                .toList();
    }

    /**
     * Yêu cầu để ghi, xem ý kiến: Điều dưỡng không xem được yêu cầu phê duyệt (000 FR-042) nên đọc thẳng, quyền xét theo vai
     * trò và phạm vi người cao tuổi. Ghi: Hành chính, Bác sĩ, Điều dưỡng phụ trách (FR-043h); xem: thêm Quản lý viện. Không
     * phải loại này thì 404.
     */
    private ApprovalRequestView opinionTarget(long approvalRequestId, boolean write) {
        ApprovalRequestView request =
                approvals.getObject().find(approvalRequestId).orElseThrow(NotFoundException::new);
        if (!ResidencyChangeHandler.TYPE.equals(request.type())
                || request.target().residentId() == null) {
            throw new NotFoundException();
        }
        CurrentUser user = currentUser.getObject();
        boolean allowed = user.type() != AccountType.FAMILY_MEMBER
                && (user.roles().contains(Role.OFFICE_STAFF)
                        || (!write && user.roles().contains(Role.NURSING_HOME_MANAGER))
                        || user.roles().contains(Role.DOCTOR)
                        || (user.roles().contains(Role.NURSING_STAFF)
                                && scopes.getObject().inScope(user, request.target())));
        if (!allowed) {
            throw new PermissionDeniedException(
                    write
                            ? "Chỉ Hành chính, Bác sĩ, Điều dưỡng phụ trách ghi ý kiến người cao tuổi"
                            : "Chỉ Hành chính, Bác sĩ, Điều dưỡng phụ trách, Quản lý viện xem ý kiến người cao tuổi");
        }
        return request;
    }

    /** Thân lệnh Ghi nhận phụ lục đã ký (FR-043d). */
    public record SignatureInput(
            LocalDate signedDate,
            Long signedByFamilyMemberId,
            Long facilitySignatoryStaffId,
            Long fileId,
            String note) {}

    /**
     * Ghi nhận phụ lục đã ký (FR-043d, Q-420): chỉ Hành chính (Q-554, Quản lý viện chỉ xem phụ lục); yêu cầu Đã duyệt, phụ lục Chờ ký (409 {@code
     * ADDENDUM_NOT_PENDING_SIGNATURE}); ngày ký không sau hôm nay, không trước ngày duyệt (422 {@code SIGNED_DATE_INVALID});
     * người ký là người đại diện hiệu lực tại ngày ký (409 {@code SIGNER_NOT_REPRESENTATIVE}); người ký phía viện (nếu có)
     * là nhân viên đang làm việc (422 {@code FACILITY_SIGNATORY_INVALID}); tệp gắn vào hợp đồng như bản scan hợp đồng.
     * Phụ lục chuyển Chờ hiệu lực; ký muộn hơn ngày hiệu lực đang có thì dời ngày hiệu lực của yêu cầu, phụ lục và giữ
     * giường. Đã tới ngày hiệu lực thì yêu cầu áp dụng ngay sau khi lệnh commit (Q-534), không chờ job. {@code If-Match} là ETag của yêu cầu.
     */
    // [BF-08 B5] Chỉ Hành chính; kiểm ngày ký, người đại diện → phụ lục Chờ hiệu lực, ký muộn thì dời ngày
    @BusinessCommand(requiresReason = false)
    @RequiresPermission(function = Function.RESIDENCY_CHANGE_REQUEST, operation = Operation.CREATE)
    @Transactional
    public View recordSignature(Target target, long approvalRequestId, String ifMatch, SignatureInput input) {
        CurrentUser user = currentUser.getObject();
        if (user.type() == AccountType.FAMILY_MEMBER || !user.roles().contains(Role.OFFICE_STAFF)) {
            throw new PermissionDeniedException("Chỉ Hành chính ghi nhận phụ lục đã ký (Q-554)");
        }
        if (input == null
                || input.signedDate() == null
                || input.signedByFamilyMemberId() == null
                || input.fileId() == null) {
            throw new InvalidValueException("Cần ngày ký, người đại diện ký và bản scan phụ lục đã ký");
        }
        ApprovalRequestView request =
                approvals.getObject().detail(approvalRequestId).request();
        if (!ResidencyChangeHandler.TYPE.equals(request.type())) {
            throw new NotFoundException();
        }
        long residentId = request.target().residentId();
        residencyLock.lock(residentId);
        VersionEtag.requireMatch(ifMatch, request.version(), null);
        Addendum addendum = addenda.lockByRequest(approvalRequestId).orElse(null);
        if (!"APPROVED".equals(request.status())
                || addendum == null
                || addendum.status() != Addendum.Status.PENDING_SIGNATURE) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "ADDENDUM_NOT_PENDING_SIGNATURE",
                    "Phụ lục của yêu cầu này không ở Chờ ký; chỉ ghi nhận bản đã ký một lần, sau khi yêu cầu được duyệt");
        }
        // D chốt 2026-12-19 (Q-559, Q-562): người đại diện gửi đề nghị trên app thì phải hẹn ngày ký trước khi ghi nhận
        // bản đã ký; người nhà đến viện làm trực tiếp thì ký tại chỗ, không cần hẹn
        if (addendum.signingAppointmentDate() == null && !handler.requestedAtFacility(request.requesterId())) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "SIGNING_APPOINTMENT_REQUIRED",
                    "Yêu cầu do người đại diện gửi trên app: hẹn ngày ký với gia đình trước khi ghi nhận phụ lục đã ký");
        }
        LocalDate approvedOn = request.decidedAt() == null
                ? addendum.createdAt().atZone(BusinessTime.ZONE).toLocalDate()
                : request.decidedAt().atZone(BusinessTime.ZONE).toLocalDate();
        LocalDate signed = input.signedDate();
        if (signed.isAfter(time.today()) || signed.isBefore(approvedOn)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "SIGNED_DATE_INVALID",
                    "Ngày ký phải từ ngày duyệt " + day(approvedOn) + " tới hôm nay");
        }
        if (!representatives.getObject().isActiveRepresentative(input.signedByFamilyMemberId(), residentId, signed)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "SIGNER_NOT_REPRESENTATIVE",
                    "Người ký phải là người đại diện hiện tại của người cao tuổi vào ngày ký");
        }
        if (input.facilitySignatoryStaffId() != null && !working(input.facilitySignatoryStaffId(), signed)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "FACILITY_SIGNATORY_INVALID",
                    "Người ký phía viện phải là nhân viên đang làm việc");
        }
        files.attach(input.fileId(), ContractService.SCAN_OWNER_TYPE, addendum.contractId());
        addenda.markSigned(
                addendum.id(),
                signed,
                input.fileId(),
                input.signedByFamilyMemberId(),
                input.facilitySignatoryStaffId(),
                user.accountId(),
                time.now(),
                input.note());
        LocalDate before = request.actualEffectiveDate();
        if (signed.isAfter(before)) {
            // Ngày hiệu lực thực tế là ngày muộn nhất trong ngày mong muốn, ngày duyệt, ngày ký; không tính lùi (Q-420)
            approvals
                    .getObject()
                    .postponeEffectiveDate(approvalRequestId, signed, new Reason("Ký phụ lục ngày " + day(signed)));
            addenda.postponeEffective(addendum.id(), signed);
            handler.moveReservation(request, signed);
        }
        Map<String, Object> after = new java.util.LinkedHashMap<>();
        after.put("status", Addendum.Status.PENDING_EFFECTIVE.name());
        after.put("signedDate", signed.toString());
        after.put("signedByFamilyMemberId", input.signedByFamilyMemberId());
        after.put("effectiveDate", (signed.isAfter(before) ? signed : before).toString());
        if (input.facilitySignatoryStaffId() != null) {
            after.put("facilitySignatoryStaffId", input.facilitySignatoryStaffId());
        }
        auditLog.write(AuditLogEntry.builder()
                .action(ResidencyChangeHandler.ADDENDUM_SIGNED)
                .entity(ResidencyChangeHandler.ADDENDUM_ENTITY, addendum.id())
                .resident(residentId)
                .before(Map.of("status", Addendum.Status.PENDING_SIGNATURE.name()))
                .after(after)
                .build());
        if (!(signed.isAfter(before) ? signed : before).isAfter(time.today())) {
            // Q-534: đã tới ngày hiệu lực thì phụ lục có hiệu lực ngay sau khi lệnh ký commit, không chờ job
            approvals.getObject().applyAfterCommit(approvalRequestId);
        }
        return view(approvals.getObject().detail(approvalRequestId));
    }

    /**
     * Hẹn ngày ký phụ lục (FR-043m, Q-559): chỉ Hành chính (403); yêu cầu Đã duyệt, phụ lục Chờ ký (409 {@code
     * ADDENDUM_NOT_PENDING_SIGNATURE}); ngày không trước hôm nay (422 {@code SIGNING_APPOINTMENT_DATE_INVALID}). Đặt lại
     * ghi đè ngày cũ. Báo mọi người đại diện hiện tại, ghi nhật ký; không đổi ngày hiệu lực.
     */
    // [BF-08 B5] Hẹn ngày ký phụ lục, báo người đại diện
    @BusinessCommand(requiresReason = true)
    @RequiresPermission(function = Function.RESIDENCY_CHANGE_REQUEST, operation = Operation.CREATE)
    @Transactional
    public View appointSigning(Target target, long approvalRequestId, LocalDate date, Reason reason) {
        CurrentUser user = currentUser.getObject();
        if (user.type() == AccountType.FAMILY_MEMBER || !user.roles().contains(Role.OFFICE_STAFF)) {
            throw new PermissionDeniedException("Chỉ Hành chính hẹn ngày ký phụ lục (Q-559)");
        }
        if (date == null) {
            throw new InvalidValueException("Cần ngày hẹn ký");
        }
        ApprovalRequestView request =
                approvals.getObject().detail(approvalRequestId).request();
        if (!ResidencyChangeHandler.TYPE.equals(request.type())) {
            throw new NotFoundException();
        }
        long residentId = request.target().residentId();
        residencyLock.lock(residentId);
        Addendum addendum = addenda.lockByRequest(approvalRequestId).orElse(null);
        if (!"APPROVED".equals(request.status())
                || addendum == null
                || addendum.status() != Addendum.Status.PENDING_SIGNATURE) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "ADDENDUM_NOT_PENDING_SIGNATURE",
                    "Chỉ hẹn ngày ký khi phụ lục của yêu cầu đang Chờ ký");
        }
        if (date.isBefore(time.today())) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "SIGNING_APPOINTMENT_DATE_INVALID",
                    "Ngày hẹn ký không được trước hôm nay");
        }
        addenda.setSigningAppointment(addendum.id(), date);
        Map<String, Object> before = new java.util.LinkedHashMap<>();
        if (addendum.signingAppointmentDate() != null) {
            before.put(
                    "signingAppointmentDate", addendum.signingAppointmentDate().toString());
        }
        auditLog.write(AuditLogEntry.builder()
                .action(ResidencyChangeHandler.ADDENDUM_SIGNING_APPOINTED)
                .entity(ResidencyChangeHandler.ADDENDUM_ENTITY, addendum.id())
                .resident(residentId)
                .before(before)
                .after(Map.of("signingAppointmentDate", date.toString()))
                .reason(reason)
                .build());
        events.publishEvent(new AddendumSigningAppointmentNotice(
                approvalRequestId, addendum.id(), residentId, addendum.addendumNo(), date, time.now()));
        return view(approvals.getObject().detail(approvalRequestId));
    }

    /**
     * Hồ sơ nhân viên có và đang làm việc. Kiểm tồn tại bằng {@code fullName} trước: {@code status} ném 404 trong
     * transaction của 008, sẽ đánh dấu rollback cả lệnh.
     */
    private boolean working(long staffId, LocalDate date) {
        StaffProfileApi profiles = staff.getObject();
        return profiles.fullName(staffId).isPresent() && profiles.status(staffId, date) == StaffStatus.WORKING;
    }

    private static String day(LocalDate date) {
        return "%02d/%02d/%d".formatted(date.getDayOfMonth(), date.getMonthValue(), date.getYear());
    }

    /**
     * Hợp đồng phải Hiệu lực (FR-037), ngày hiệu lực mong muốn không sớm hơn ngày bắt đầu hợp đồng gốc (FR-040); trả nội
     * dung kèm giá trị trước và ảnh hưởng chi phí do hệ thống điền (FR-038).
     */
    private ObjectNode withSystemValues(
            JsonNode input, ResidencyChangeContent change, Contract contract, LocalDate requestedEffectiveDate) {
        if (contract.status() != ContractStatus.ACTIVE) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "CONTRACT_NOT_ACTIVE",
                    "Yêu cầu điều chỉnh hợp đồng cần hợp đồng đang trong trạng thái Hiệu lực.");
        }
        if (requestedEffectiveDate == null) {
            throw new InvalidValueException("requestedEffectiveDate là ngày bắt buộc");
        }
        if (requestedEffectiveDate.isBefore(contract.content().startDate())) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "EFFECTIVE_DATE_BEFORE_CONTRACT_START",
                    "Ngày hiệu lực mong muốn không được sớm hơn ngày bắt đầu của hợp đồng gốc.");
        }
        ContractVersion base = handler.base(contract.id())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.CONFLICT, "CONTRACT_NOT_ACTIVE", "Hợp đồng chưa có nội dung đã ký"));
        LocalDate effective = requestedEffectiveDate.isAfter(time.today()) ? requestedEffectiveDate : time.today();
        ObjectNode content = ((ObjectNode) input.deepCopy());
        content.set("previousValue", rules.previousValue(base.content(), change));
        content.set("costImpact", rules.costImpact(base.content(), change, effective));
        return content;
    }

    /** Xem một yêu cầu; không phải loại này hoặc không xem được thì 404. */
    @Transactional(readOnly = true)
    public View get(long approvalRequestId) {
        ApprovalRequestDetails details = approvals.getObject().detail(approvalRequestId);
        if (!ResidencyChangeHandler.TYPE.equals(details.request().type())) {
            throw new NotFoundException();
        }
        return view(details);
    }

    /**
     * Danh sách yêu cầu lọc theo hợp đồng, trạng thái của yêu cầu phê duyệt ("Đổi api" 004, A duyệt 2026-11-07), mới nhất
     * trước. Nguồn là chỉ mục thuộc tính (FR-046); yêu cầu người dùng không xem được ({@code detail} 404) bị bỏ qua. Không
     * mở transaction bao ngoài: {@code detail} 404 trong transaction chung đánh dấu rollback-only, cả danh sách lỗi 500 (người
     * thân xem lịch sử yêu cầu, FR-039).
     */
    /**
     * Loại phòng kèm phí lưu trú để đề nghị đổi loại phòng (Q-548): quyền lập yêu cầu; người thân phải là người đại diện
     * hiệu lực của người cao tuổi trong hợp đồng.
     */
    @RequiresPermission(function = Function.RESIDENCY_CHANGE_REQUEST, operation = Operation.CREATE)
    @Transactional(readOnly = true)
    public List<RoomTypeOption> roomTypeOptions(Target target, long contractId, BillingPeriod wanted) {
        handler.requireRepresentativeIfFamily(contractId);
        return handler.roomTypeOptions(contractId, wanted);
    }

    /** Q-550: dịch vụ người đại diện đề nghị thêm được; người thân phải là người đại diện hiệu lực (403). */
    @RequiresPermission(function = Function.RESIDENCY_CHANGE_REQUEST, operation = Operation.CREATE)
    @Transactional(readOnly = true)
    public List<ServiceOption> serviceOptions(Target target, long contractId) {
        handler.requireRepresentativeIfFamily(contractId);
        return handler.serviceOptions(contractId);
    }

    // [BF-08 B1] Lấy mã mọi yêu cầu (allRequests) → detail + canView lọc theo quyền
    public List<View> list(Long contractId, Set<String> statuses) {
        Stream<Long> ids = contractId == null
                ? addenda.allRequests().stream()
                : contracts
                        .find(contractId)
                        .map(c -> addenda.requestsOf(c.residentId()).stream())
                        .orElseGet(Stream::empty)
                        .filter(id -> addenda.contractOf(id)
                                .filter(contractId::equals)
                                .isPresent());
        List<View> views = new ArrayList<>();
        ids.forEach(id -> {
            try {
                ApprovalRequestDetails details = approvals.getObject().detail(id);
                if (ResidencyChangeHandler.TYPE.equals(details.request().type())
                        && (statuses == null
                                || statuses.isEmpty()
                                || statuses.contains(details.request().status()))) {
                    views.add(view(details));
                }
            } catch (NotFoundException hidden) {
                // không xem được thì không liệt kê (FR-042 của 000)
            }
        });
        return views;
    }

    /** Phụ lục của hợp đồng (FR-047), mới theo ngày hiệu lực. */
    @RequiresPermission(function = Function.ADMISSION_CONTRACT_DEPOSIT, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public List<Addendum> addendaOf(Target target, long contractId) {
        return addenda.ofContract(contractId);
    }

    private View view(ApprovalRequestDetails details) {
        ApprovalRequestView request = details.request();
        ResidencyChangeContent content = ResidencyChangeContent.parse(request.content());
        Optional<Addendum> addendum = addenda.findByRequest(request.id());
        Optional<ResidentOpinion> currentOpinion = opinions.current(request.id());
        return new View(
                details,
                content,
                addendum.map(Addendum::id).orElse(null),
                accounts.getObject().fullName(request.requesterId()).orElse(null),
                handler.requestedAtFacility(request.requesterId()),
                handler.careLevelReview(request).orElse(null),
                financeVisible(request.target()),
                request.target(),
                addendum,
                request.target() == null || request.target().residentId() == null
                        ? Optional.empty()
                        : handler.assessedLevel(request.target().residentId()),
                currentOpinion,
                currentOpinion.map(o -> handler.outdated(request, o)).orElse(false),
                // D chốt 2026-12-18: bỏ ý kiến người cao tuổi khỏi BF-08 (Q-547, thay Q-417), không còn cảnh báo thiếu
                // hoặc cũ
                List.of(),
                returnReason(request),
                handler.newBedLocation(request).orElse(null));
    }

    /**
     * Lý do của lần Trả về nháp gần nhất khi yêu cầu đang Nháp, hoặc ý kiến từ chối khi Từ chối (kiểm thử BF-08 2026-12-20).
     */
    private String returnReason(ApprovalRequestView request) {
        if ("REJECTED".equals(request.status())) {
            return request.decisionComment();
        }
        // D 2026-12-21: yêu cầu bị hủy (vd. Hành chính ghi "không có phòng trống") thì người đại diện thấy lý do hủy
        if ("CANCELLED".equals(request.status())) {
            return request.closingReason();
        }
        if (!"DRAFT".equals(request.status())) {
            return null;
        }
        return auditLog.recorded(RETURNED_TO_DRAFT, APPROVAL_ENTITY, String.valueOf(request.id()), null).stream()
                .findFirst()
                .map(AuditLogRecord::reason)
                .orElse(null);
    }

    /**
     * "Ảnh hưởng chi phí" là nội dung tài chính (FR-028): chỉ người xem được phần tài chính của hợp đồng thấy. Nhóm {@code
     * FINANCE} của 002 không thu hẹp vai trò nào ({@code field_visibility_rule}), nên quyền xem hợp đồng làm căn cứ.
     */
    private boolean financeVisible(Target target) {
        return permissions
                .getObject()
                .hasPermission(
                        currentUser.getObject(),
                        new PermissionKey(Function.ADMISSION_CONTRACT_DEPOSIT, Operation.VIEW),
                        target)
                .allowed();
    }
}
