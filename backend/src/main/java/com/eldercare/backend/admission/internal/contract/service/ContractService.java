package com.eldercare.backend.admission.internal.contract.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.approval.api.ApprovalRequestApi;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.administration.approval.api.dto.CreateRequest;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.admission.api.UnitPriceApi;
import com.eldercare.backend.admission.api.dto.ContractStatus;
import com.eldercare.backend.admission.api.dto.UnitPriceView;
import com.eldercare.backend.admission.api.events.ContractSigned;
import com.eldercare.backend.admission.api.events.ContractStatusChanged;
import com.eldercare.backend.admission.api.events.DepositAmountChanged;
import com.eldercare.backend.admission.api.spi.RepresentativePort;
import com.eldercare.backend.admission.internal.contract.domain.CareSupplementRule;
import com.eldercare.backend.admission.internal.contract.domain.Contract;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent.ArrivalLine;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent.ServiceLine;
import com.eldercare.backend.admission.internal.contract.domain.NonStandardTerm;
import com.eldercare.backend.admission.internal.contract.domain.ServiceKind;
import com.eldercare.backend.admission.internal.contract.persistence.ContractStore;
import com.eldercare.backend.admission.internal.domain.DayCareRule;
import com.eldercare.backend.admission.internal.transition.service.ResidencyLock;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.data.BusinessCommand;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.common.error.VersionMismatchException;
import com.eldercare.backend.common.file.FileApi;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.web.VersionEtag;
import com.eldercare.backend.resident.api.CareLevelApi;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import com.eldercare.backend.resident.api.dto.Warning;
import com.eldercare.backend.roombedallocation.api.ResidentLocationApi;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/**
 * Hợp đồng lưu trú (004 US3; FR-019 → FR-029, FR-036, DBR-02, DBR-06): lập, sửa Nháp, gửi duyệt điều khoản khác chuẩn,
 * Ghi nhận đã ký (Nháp → Hiệu lực, Q-482), Hủy. Hành chính thực hiện mọi lệnh (FR-028, Phụ lục 27 chú thích 26); Kế toán có ô T ở
 * dòng này chỉ để thu cọc ở 017 nên không được lệnh nào ở đây. Mọi lệnh khóa theo người trước, rồi dòng
 * hợp đồng (research T-03). Bán trú kiểm sức chứa khu nghỉ khi Ghi nhận đã ký (research T-10). Trước đây chờ 003 công bố giao
 * diện nên chưa có (FR-021, research T-10).
 */
@Service
public class ContractService {

    public static final String ENTITY_TYPE = "M02.CONTRACT";
    public static final String SCAN_OWNER_TYPE = "M02.CONTRACT_SCAN";

    static final AuditAction CREATED = new AuditAction("M02_CONTRACT_CREATED", false);
    static final AuditAction UPDATED = new AuditAction("M02_CONTRACT_UPDATED", false);
    static final AuditAction TERMS_SUBMITTED = new AuditAction("M02_CONTRACT_TERMS_SUBMITTED", true);
    static final AuditAction SIGNED = new AuditAction("M02_CONTRACT_SIGNED", false);
    static final AuditAction CANCELLED = new AuditAction("M02_CONTRACT_CANCELLED", true);

    /** Thân hợp đồng kèm cảnh báo FR-025 (không chặn). */
    public record Result(Contract contract, List<Warning> warnings) {}

    private static final Set<ResidentStatus> ELIGIBLE = Set.of(
            ResidentStatus.ADMISSION_IN_PROGRESS,
            ResidentStatus.IN_RESIDENCE,
            ResidentStatus.TEMPORARILY_ABSENT,
            ResidentStatus.OFF_SITE_ACTIVITY,
            ResidentStatus.HOSPITALIZED);

    private final ContractStore store;
    private final ResidencyLock residencyLock;
    private final ResidentApi residents;
    private final CareLevelApi careLevels;
    private final UnitPriceApi prices;
    private final ParameterApi parameters;
    private final FileApi files;
    private final AuditLogApi auditLog;
    private final BusinessTime time;
    private final ApplicationEventPublisher events;
    private final ObjectProvider<CurrentUser> currentUser;
    private final ObjectProvider<RepresentativePort> representatives;
    private final ObjectProvider<ApprovalRequestApi> approvals;

    private final DayCareCapacityCheck capacity;
    private final ObjectProvider<ResidentLocationApi> locations;
    private final ContractDocumentData documentData;

    ContractService(
            ContractDocumentData documentData,
            DayCareCapacityCheck capacity,
            ObjectProvider<ResidentLocationApi> locations,
            ContractStore store,
            ResidencyLock residencyLock,
            ResidentApi residents,
            CareLevelApi careLevels,
            UnitPriceApi prices,
            ParameterApi parameters,
            FileApi files,
            AuditLogApi auditLog,
            BusinessTime time,
            ApplicationEventPublisher events,
            ObjectProvider<CurrentUser> currentUser,
            ObjectProvider<RepresentativePort> representatives,
            ObjectProvider<ApprovalRequestApi> approvals) {
        this.documentData = documentData;
        this.capacity = capacity;
        this.locations = locations;
        this.store = store;
        this.residencyLock = residencyLock;
        this.residents = residents;
        this.careLevels = careLevels;
        this.prices = prices;
        this.parameters = parameters;
        this.files = files;
        this.auditLog = auditLog;
        this.time = time;
        this.events = events;
        this.currentUser = currentUser;
        this.representatives = representatives;
        this.approvals = approvals;
    }

    public static Target target(long contractId, long residentId) {
        return new Target(ENTITY_TYPE, String.valueOf(contractId), residentId, null);
    }

    /** Đối tượng kiểm quyền của lệnh lập: người cao tuổi, chưa có hợp đồng. */
    public static Target targetForResident(long residentId) {
        return new Target(ENTITY_TYPE, null, residentId, null);
    }

    /** Đối tượng kiểm quyền của một hợp đồng; không có thì 404. */
    @Transactional(readOnly = true)
    public Target targetOf(long contractId) {
        Contract contract = store.find(contractId).orElseThrow(NotFoundException::new);
        return target(contract.id(), contract.residentId());
    }

    // ---- Đọc ------------------------------------------------------------------------------------------------------

    @RequiresPermission(function = Function.ADMISSION_CONTRACT_DEPOSIT, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public Contract get(Target target, long contractId) {
        return store.find(contractId).orElseThrow(NotFoundException::new);
    }

    @RequiresPermission(function = Function.ADMISSION_CONTRACT_DEPOSIT, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public List<Contract> list(Target target, Long residentId, Set<ContractStatus> statuses, Boolean overdue) {
        return store.list(residentId, statuses, overdue);
    }

    /** Điều khoản khác chuẩn của hợp đồng Nháp (FR-025a); hợp đồng khác Nháp không còn điều khoản cần duyệt. */
    @RequiresPermission(function = Function.ADMISSION_CONTRACT_DEPOSIT, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public List<NonStandardTerm> nonStandardTerms(Target target, long contractId) {
        Contract contract = store.find(contractId).orElseThrow(NotFoundException::new);
        return nonStandardTerms(contract);
    }

    List<NonStandardTerm> nonStandardTerms(Contract contract) {
        ContractContent content = contract.content();
        return NonStandardTermDetector.detect(
                content,
                serviceId -> prices.unitPriceAt(serviceId, content.startDate(), false)
                        .map(UnitPriceView::unitPrice));
    }

    // ---- Lệnh -----------------------------------------------------------------------------------------------------

    /** Lập hợp đồng Nháp (FR-019): người cao tuổi Đang tiếp nhận hoặc đang lưu trú, đã có người đại diện (012). */
    @BusinessCommand(requiresReason = false)
    @RequiresPermission(function = Function.ADMISSION_CONTRACT_DEPOSIT, operation = Operation.CREATE)
    @Transactional
    public Result create(Target target, ContractContent content) {
        requireOffice();
        long residentId = target.residentId();
        residencyLock.lock(residentId);
        if (!ELIGIBLE.contains(residents.status(residentId))) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "RESIDENT_NOT_ELIGIBLE_FOR_CONTRACT",
                    "Chỉ lập hợp đồng cho người cao tuổi Đang tiếp nhận hoặc đang lưu trú (FR-019)");
        }
        RepresentativePort port = representatives.getIfAvailable();
        if (port == null || !port.hasRepresentative(residentId)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "REPRESENTATIVE_REQUIRED",
                    "Người cao tuổi chưa có người đại diện hiệu lực để lập hợp đồng (FR-019, 012)");
        }
        requireAssessedLevel(residentId, content.careLevel());
        ContractContent normalized = normalize(content);
        validate(normalized);
        normalized = withDeposit(normalized);
        long id = store.insert(
                residentId,
                normalized,
                time.today().getYear(),
                currentUser.getObject().accountId(),
                time.now());
        Contract created = store.find(id).orElseThrow();
        auditLog.write(AuditLogEntry.builder()
                .action(CREATED)
                .entity(ENTITY_TYPE, id)
                .resident(residentId)
                .after(snapshot(created))
                .build());
        return new Result(created, warnings(created));
    }

    /**
     * Sửa nội dung Nháp (FR-020): chỉ khi Nháp và không chờ duyệt điều khoản (409 {@code CONTRACT_LOCKED}); {@code
     * If-Match} sai thì 412. Nội dung đổi làm bản duyệt điều khoản mất hiệu lực (FR-025a).
     */
    @BusinessCommand(requiresReason = false)
    @RequiresPermission(function = Function.ADMISSION_CONTRACT_DEPOSIT, operation = Operation.UPDATE)
    @Transactional
    public Result update(Target target, long contractId, String ifMatch, long residentId, ContractContent content) {
        requireOffice();
        Contract current = lockedContract(contractId);
        if (current.status() != ContractStatus.DRAFT || current.awaitingTermsApproval()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "CONTRACT_LOCKED",
                    "Nội dung hợp đồng chỉ sửa được khi Nháp và không chờ duyệt điều khoản (FR-020, FR-023)");
        }
        VersionEtag.requireMatch(ifMatch, current.version(), current);
        if (residentId != current.residentId()) {
            throw new InvalidValueException("residentId của hợp đồng không đổi được");
        }
        requireAssessedLevel(residentId, content.careLevel());
        ContractContent normalized = normalize(content);
        validate(normalized);
        normalized = withDeposit(normalized);
        Long approvalId = current.termsApprovalRequestId();
        String approvedHash = current.contentHash();
        if (approvalId != null && !ContractSnapshot.hash(residentId, normalized).equals(approvedHash)) {
            approvalId = null;
            approvedHash = null;
        }
        if (store.updateContent(contractId, current.version(), normalized, approvalId, approvedHash) == 0) {
            throw new VersionMismatchException(current);
        }
        Contract updated = store.find(contractId).orElseThrow();
        auditLog.write(AuditLogEntry.builder()
                .action(UPDATED)
                .entity(ENTITY_TYPE, contractId)
                .resident(residentId)
                .before(snapshot(current))
                .after(snapshot(updated))
                .build());
        return new Result(updated, warnings(updated));
    }

    /**
     * Gửi Quản lý viện duyệt điều khoản khác chuẩn (FR-025a): lập yêu cầu {@code M02.CONTRACT_TERMS_APPROVAL} ở Chờ duyệt
     * và khóa nội dung tới khi yêu cầu có quyết định.
     */
    @BusinessCommand
    @RequiresPermission(function = Function.ADMISSION_CONTRACT_DEPOSIT, operation = Operation.UPDATE)
    @Transactional
    public ApprovalRequestView submitTermsForApproval(Target target, long contractId, Reason reason) {
        requireOffice();
        Contract contract = lockedContract(contractId);
        requireStatus(contract, ContractStatus.DRAFT);
        if (contract.awaitingTermsApproval()) {
            throw locked();
        }
        List<NonStandardTerm> terms = nonStandardTerms(contract);
        if (terms.isEmpty()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "NO_NON_STANDARD_TERMS",
                    "Hợp đồng không có điều khoản khác chuẩn nên không cần duyệt (FR-025a)");
        }
        String hash = ContractSnapshot.hash(contract.residentId(), contract.content());
        ObjectNode content = JsonNodeFactory.instance.objectNode();
        content.put("contractId", contractId);
        content.put("contentHash", hash);
        ArrayNode list = content.putArray("terms");
        for (NonStandardTerm term : terms) {
            ObjectNode item = list.addObject();
            item.put("type", term.type().name());
            item.put("description", term.description());
            item.put("standardValue", term.standardValue());
            item.put("proposedValue", term.proposedValue());
        }
        ApprovalRequestView request = approvals
                .getObject()
                .create(new CreateRequest(ContractTermsRequestHandler.TYPE, content, time.today(), reason, true));
        store.awaitTerms(contractId, request.id(), hash);
        auditLog.write(AuditLogEntry.builder()
                .action(TERMS_SUBMITTED)
                .entity(ENTITY_TYPE, contractId)
                .resident(contract.residentId())
                .details(Map.of("approvalRequestId", request.id()))
                .reason(reason)
                .build());
        return request;
    }

    /**
     * Ghi nhận đã ký (FR-021, FR-022, FR-036): ngày ký, người đại diện hiệu lực (DBR-02), bản scan; không chồng thời gian
     * với hợp đồng Hiệu lực khác; ghi phiên bản nội dung 0 với đơn giá của mọi khoản và đánh dấu phiên bản giá đã tham chiếu.
     * Ngày ký không sau hôm nay, không trước ngày lập hợp đồng (422 {@code SIGNED_DATE_INVALID}, như phụ lục FR-043d).
     * Q-482: không còn Gửi ký, Chờ ký; lệnh chạy từ Nháp và kiểm luôn các điều kiện trước đây của Gửi ký (nội dung bắt buộc,
     * dịch vụ chăm sóc theo mức, đủ đơn giá để tính cọc, điều khoản khác chuẩn đã duyệt). Sổ cọc 017 mở khi hợp đồng Hiệu lực.
     */
    @BusinessCommand(requiresReason = false)
    @RequiresPermission(function = Function.ADMISSION_CONTRACT_DEPOSIT, operation = Operation.UPDATE)
    @Transactional
    public Result recordSigned(
            Target target, long contractId, LocalDate signedDate, long signingRepresentativeId, long scanFileId) {
        requireOffice();
        Contract contract = lockedContract(contractId);
        requireStatus(contract, ContractStatus.DRAFT);
        List<UnmetCondition> unmet = signConditions(contract);
        if (!unmet.isEmpty()) {
            throw new ConditionNotMetException(unmet);
        }
        LocalDate createdOn = contract.createdAt().atZone(BusinessTime.ZONE).toLocalDate();
        if (signedDate.isAfter(time.today()) || signedDate.isBefore(createdOn)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "SIGNED_DATE_INVALID",
                    "Ngày ký phải từ ngày lập hợp đồng "
                            + createdOn.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                            + " tới hôm nay");
        }
        long residentId = contract.residentId();
        RepresentativePort port = representatives.getIfAvailable();
        if (port == null || !port.isActiveRepresentative(signingRepresentativeId, residentId, signedDate)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INVALID_SIGNING_REPRESENTATIVE",
                    "Người ký không phải người đại diện hiệu lực của người cao tuổi (DBR-02)");
        }
        ContractContent content = contract.content();
        if (store.overlapsActive(residentId, contractId, content.startDate(), content.endDate())) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "CONTRACT_OVERLAP",
                    "Người cao tuổi đã có hợp đồng Hiệu lực chồng khoảng thời gian (FR-022, DBR-06)");
        }
        if (content.residenceType() == ResidenceType.DAY_CARE) {
            List<UnmetCondition> over =
                    capacity.violations(content.arrivalSchedule(), content.startDate(), content.endDate());
            if (!over.isEmpty()) {
                throw new ConditionNotMetException(over);
            }
        } else if (!locations.getObject().hasAllocationStartingBy(residentId, content.startDate())) {
            throw new ConditionNotMetException(List.of(new UnmetCondition(
                    "BED_ALLOCATION_REQUIRED",
                    "Hợp đồng nội trú cần phân bổ giường (đang hiệu lực hoặc tương lai) bắt đầu không muộn hơn ngày bắt đầu"
                            + " hợp đồng (FR-021)")));
        }
        Map<Long, BigDecimal> recorded = recordPrices(contract, true);
        files.attach(scanFileId, SCAN_OWNER_TYPE, contractId);
        store.markSigned(contractId, signedDate, signingRepresentativeId, scanFileId, content.endDate());
        store.setRecordedPrices(contractId, recorded);
        store.insertVersion(
                contractId, 0, content.startDate(), ContractSnapshot.of(residentId, content, recorded), content);
        Contract signed = store.find(contractId).orElseThrow();
        auditLog.write(AuditLogEntry.builder()
                .action(SIGNED)
                .entity(ENTITY_TYPE, contractId)
                .resident(residentId)
                .before(Map.of("status", contract.status().name()))
                .after(signedSnapshot(signed, recorded))
                .build());
        events.publishEvent(
                new ContractStatusChanged(contractId, residentId, ContractStatus.DRAFT, ContractStatus.ACTIVE, null));
        // 017 mở sổ cọc ở sự kiện trên rồi tính trạng thái đặt cọc theo khoản cọc của hợp đồng (Q-482, FR-030, FR-033a)
        events.publishEvent(new DepositAmountChanged(
                contractId,
                content.noDepositRequired() || content.depositAmount() == null
                        ? BigDecimal.ZERO
                        : content.depositAmount()));
        // Q-466 bước 2: báo Kế toán thu cọc khi hợp đồng có yêu cầu cọc
        events.publishEvent(new ContractSigned(
                contractId,
                residentId,
                !content.noDepositRequired()
                        && content.depositAmount() != null
                        && content.depositAmount().signum() > 0));
        return new Result(signed, List.of());
    }

    @BusinessCommand
    @RequiresPermission(function = Function.ADMISSION_CONTRACT_DEPOSIT, operation = Operation.UPDATE)
    @Transactional
    public Result cancel(Target target, long contractId, Reason reason) {
        requireOffice();
        Contract contract = lockedContract(contractId);
        requireStatus(contract, ContractStatus.DRAFT);
        transition(contract, ContractStatus.CANCELLED, CANCELLED, reason);
        return new Result(store.find(contractId).orElseThrow(), List.of());
    }

    /**
     * Bản hợp đồng PDF để in, ký (Q-482). Hợp đồng Nháp chỉ xuất được khi đã đạt các điều kiện của Ghi nhận đã ký trừ giường
     * và bản scan (409 {@code CONDITION_NOT_MET}), để bản đem ký trùng nội dung sẽ ghi nhận; hợp đồng đã ký xuất lại được;
     * hợp đồng Đã hủy thì 409 {@code INVALID_TRANSITION}. Hành chính; người đại diện hiệu lực (Q-558, chú thích ⁷ của ô
     * người thân ở lớp quyền chặn người thân khác) chỉ tải hợp đồng đã ký, hợp đồng Nháp thì 404.
     */
    @RequiresPermission(function = Function.ADMISSION_CONTRACT_DEPOSIT, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public byte[] document(Target target, long contractId) {
        Contract contract = store.find(contractId).orElseThrow(NotFoundException::new);
        if (currentUser.getObject().type() == AccountType.FAMILY_MEMBER) {
            if (contract.status() == ContractStatus.DRAFT) {
                throw new NotFoundException();
            }
        } else {
            requireOffice();
        }
        if (contract.status() == ContractStatus.CANCELLED) {
            throw invalidTransition(contract);
        }
        if (contract.status() == ContractStatus.DRAFT) {
            List<UnmetCondition> unmet = signConditions(contract);
            if (!unmet.isEmpty()) {
                throw new ConditionNotMetException(unmet);
            }
        }
        return ContractDocument.pdf(documentData.of(contract, recordPrices(contract, false)));
    }

    // ---- Chi tiết -------------------------------------------------------------------------------------------------

    /** Khóa người rồi hợp đồng (research T-03); không có hợp đồng thì 404. */
    private Contract lockedContract(long contractId) {
        Contract found = store.find(contractId).orElseThrow(NotFoundException::new);
        residencyLock.lock(found.residentId());
        return store.lock(contractId).orElseThrow(NotFoundException::new);
    }

    private void transition(Contract contract, ContractStatus to, AuditAction action, Reason reason) {
        if (store.transition(contract.id(), contract.status(), to) == 0) {
            throw invalidTransition(contract);
        }
        auditLog.write(AuditLogEntry.builder()
                .action(action)
                .entity(ENTITY_TYPE, contract.id())
                .resident(contract.residentId())
                .before(Map.of("status", contract.status().name()))
                .after(Map.of("status", to.name()))
                .reason(reason)
                .build());
        events.publishEvent(new ContractStatusChanged(
                contract.id(), contract.residentId(), contract.status(), to, reason == null ? null : reason.value()));
    }

    private void requireStatus(Contract contract, ContractStatus expected) {
        if (contract.status() != expected) {
            throw invalidTransition(contract);
        }
    }

    private static BusinessException invalidTransition(Contract contract) {
        return new BusinessException(
                HttpStatus.CONFLICT,
                "INVALID_TRANSITION",
                "Lệnh không áp dụng được cho hợp đồng ở trạng thái " + contract.status() + " (FR-020)");
    }

    private static BusinessException locked() {
        return new BusinessException(
                HttpStatus.CONFLICT,
                "CONTRACT_LOCKED",
                "Hợp đồng đang chờ duyệt điều khoản khác chuẩn nên nội dung bị khóa (FR-025a)");
    }

    /** Chỉ Hành chính thực hiện lệnh hợp đồng; Kế toán có ô T ở dòng này để thu cọc ở 017 (Phụ lục 27 chú thích 26). */
    private void requireOffice() {
        if (!currentUser.getObject().roles().contains(Role.OFFICE_STAFF)) {
            throw new PermissionDeniedException("Chỉ Hành chính thực hiện lệnh hợp đồng (FR-028)");
        }
    }

    private void validate(ContractContent content) {
        ContractRules.validate(content);
        for (ServiceLine line : content.services()) {
            if (!store.serviceExists(line.serviceId())) {
                throw new InvalidValueException("Dịch vụ " + line.serviceId() + " không tồn tại");
            }
            // Q-509: phụ phí chăm sóc chỉ đi với mức Chăm sóc đặc biệt
            if (!CareSupplementRule.allowed(content.careLevel())
                    && store.serviceKind(line.serviceId())
                            .filter(kind -> CareSupplementRule.TYPE.equals(kind.type()))
                            .isPresent()) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_CONTENT, CareSupplementRule.CODE, CareSupplementRule.MESSAGE);
            }
        }
    }

    /**
     * Số lượng mặc định 1. Khoản cọc trong thân lệnh bị bỏ qua (Q-479): hệ thống tính lại ở {@link #withDeposit} sau khi
     * nội dung hợp lệ.
     */
    private static ContractContent normalize(ContractContent content) {
        List<ServiceLine> services = content.services().stream()
                .map(line -> line.quantity() == null
                        ? new ServiceLine(line.serviceId(), line.inPackage(), BigDecimal.ONE, line.customUnitPrice())
                        : line)
                .toList();
        return depositOf(content.withLines(services, content.arrivalSchedule()), null);
    }

    /**
     * Q-478 (thay Q-300, FR-025): hợp đồng chỉ lập, sửa được khi đã có lần đánh giá Đã xác nhận, và mức của hợp đồng là mức
     * chăm sóc hiện hành; Hành chính không chọn mức.
     */
    private void requireAssessedLevel(long residentId, CareLevel level) {
        Optional<CareLevel> current = careLevels.current(residentId);
        if (current.isEmpty()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INITIAL_ASSESSMENT_REQUIRED",
                    "Cần đánh giá đầu vào Đã xác nhận trước khi lập hợp đồng (Q-478)");
        }
        if (current.get() != level) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "CARE_LEVEL_NOT_FROM_ASSESSMENT",
                    "Mức chăm sóc của hợp đồng phải là mức của lần đánh giá Đã xác nhận gần nhất (" + current.get()
                            + ", Q-478)");
        }
    }

    /** Q-479, FR-030: khoản cần đặt cọc = CFG-M02-19 tháng × phí cố định một tháng; thiếu đơn giá thì để trống. */
    private ContractContent withDeposit(ContractContent content) {
        int months = parameters.read(ParameterCode.CFG_M02_19).asInt();
        BigDecimal amount = DepositAmount.of(
                content,
                months,
                serviceId -> store.serviceKind(serviceId).orElseThrow(),
                serviceId -> prices.unitPriceAt(serviceId, content.startDate(), false)
                        .map(UnitPriceView::unitPrice));
        return depositOf(content, amount);
    }

    private static ContractContent depositOf(ContractContent c, BigDecimal amount) {
        return new ContractContent(
                c.residenceType(),
                c.startDate(),
                c.endDate(),
                c.careLevel(),
                c.roomTypeId(),
                c.bedId(),
                c.residencyFeeBillingPeriod(),
                c.services(),
                false,
                amount,
                c.bedHoldPolicy(),
                c.arrivalSchedule(),
                c.terminationCondition());
    }

    /** Điều kiện chặn Gửi ký (FR-019, FR-025, FR-025a). */
    private List<UnmetCondition> signConditions(Contract contract) {
        ContractContent content = contract.content();
        List<UnmetCondition> unmet = new ArrayList<>();
        if (DayCareRule.incompatible(content.residenceType(), content.careLevel())) {
            unmet.add(condition(DayCareRule.CODE, DayCareRule.MESSAGE, "FR-019"));
        }
        boolean inpatient = content.residenceType() != ResidenceType.DAY_CARE;
        if (inpatient && content.roomTypeId() == null && content.bedId() == null) {
            unmet.add(condition("CONTRACT_ROOM_REQUIRED", "Hợp đồng nội trú cần loại phòng hoặc giường", "FR-019"));
        }
        if (!inpatient && content.arrivalSchedule().isEmpty()) {
            unmet.add(condition(
                    "CONTRACT_ARRIVAL_SCHEDULE_REQUIRED", "Hợp đồng bán trú cần lịch đến theo buổi", "FR-019"));
        }
        if (!content.noDepositRequired() && content.depositAmount() == null) {
            unmet.add(condition(
                    "CONTRACT_DEPOSIT_REQUIRED",
                    "Chưa tính được khoản cần đặt cọc: dịch vụ phí cố định thiếu đơn giá tại ngày bắt đầu",
                    "FR-030, Q-479"));
        }
        if (!hasExactlyOneMatchingCareService(content)) {
            unmet.add(condition(
                    "CONTRACT_CARE_SERVICE_REQUIRED",
                    "Hợp đồng cần đúng một dịch vụ chăm sóc, đúng mức " + content.careLevel() + " của hợp đồng",
                    "FR-025, Q-297"));
        }
        if (inpatient && content.roomTypeId() != null && hasResidencyFeeOfOtherRoomType(content)) {
            unmet.add(condition(
                    "CONTRACT_RESIDENCY_FEE_MISMATCH",
                    "Phí lưu trú phải theo đúng loại phòng và kỳ tính phí " + content.residencyFeeBillingPeriod()
                            + " của hợp đồng",
                    "FR-019, FR-034, Q-462"));
        }
        if (!inpatient && hasDayCareFeeOfOtherPeriod(content)) {
            unmet.add(condition(
                    "CONTRACT_DAY_CARE_FEE_MISMATCH",
                    "Dịch vụ buổi bán trú phải có kỳ tính trùng kỳ tính phí " + content.residencyFeeBillingPeriod()
                            + " của hợp đồng",
                    "FR-019, Q-462"));
        }
        if (!nonStandardTerms(contract).isEmpty() && !termsApproved(contract)) {
            unmet.add(condition(
                    "TERMS_APPROVAL_REQUIRED",
                    "Điều khoản khác chuẩn chưa được Quản lý viện duyệt cho đúng nội dung hiện tại",
                    "FR-025a"));
        }
        return unmet;
    }

    private static UnmetCondition condition(String code, String description, String basis) {
        return new UnmetCondition(code, description, basis, "004", false);
    }

    private boolean hasExactlyOneMatchingCareService(ContractContent content) {
        List<ServiceKind> care = content.services().stream()
                .map(line -> store.serviceKind(line.serviceId()).orElseThrow())
                .filter(kind -> "CARE".equals(kind.type()))
                .toList();
        return care.size() == 1 && care.get(0).careLevel() == content.careLevel();
    }

    /**
     * Dòng phí lưu trú gắn loại phòng khác loại phòng của hợp đồng (chủ dự án duyệt 2026-11-21), hoặc có kỳ tính khác kỳ
     * tính phí của hợp đồng (Q-462: loại phòng có thể có phí giá tháng và phí giá ngày).
     */
    private boolean hasResidencyFeeOfOtherRoomType(ContractContent content) {
        return content.services().stream()
                .map(line -> store.serviceKind(line.serviceId()).orElseThrow())
                .anyMatch(kind -> "RESIDENCY_FEE".equals(kind.type())
                        && ((kind.roomTypeId() != null && !kind.roomTypeId().equals(content.roomTypeId()))
                                || kind.billingPeriod() != content.residencyFeeBillingPeriod()));
    }

    /** Q-462: dòng buổi bán trú có kỳ tính khác kỳ tính phí của hợp đồng (giá buổi cho hợp đồng giá tháng, hoặc ngược lại). */
    private boolean hasDayCareFeeOfOtherPeriod(ContractContent content) {
        return content.services().stream()
                .map(line -> store.serviceKind(line.serviceId()).orElseThrow())
                .anyMatch(kind -> "DAY_CARE_SESSION".equals(kind.type())
                        && kind.billingPeriod() != content.residencyFeeBillingPeriod());
    }

    private boolean termsApproved(Contract contract) {
        return contract.termsApprovalRequestId() != null
                && !contract.awaitingTermsApproval()
                && ContractSnapshot.hash(contract.residentId(), contract.content())
                        .equals(contract.contentHash());
    }

    /**
     * Đơn giá ghi lúc ký (FR-036): giá riêng nếu có, không thì đơn giá chuẩn tại ngày bắt đầu, và đánh dấu phiên bản giá đã
     * tham chiếu. Dịch vụ không có giá hiệu lực ngày đó thì chặn.
     */
    /** {@code markReferenced}: Ghi nhận đã ký đánh dấu phiên bản giá đã tham chiếu; xuất PDF chỉ đọc (Q-482). */
    private Map<Long, BigDecimal> recordPrices(Contract contract, boolean markReferenced) {
        LocalDate start = contract.content().startDate();
        Map<Long, BigDecimal> recorded = new LinkedHashMap<>();
        List<UnmetCondition> missing = new ArrayList<>();
        for (ServiceLine line : contract.content().services()) {
            if (line.customUnitPrice() != null) {
                recorded.put(line.serviceId(), line.customUnitPrice());
                continue;
            }
            Optional<UnitPriceView> price = prices.unitPriceAt(line.serviceId(), start, markReferenced);
            if (price.isEmpty()) {
                missing.add(condition(
                        "SERVICE_PRICE_MISSING",
                        "Dịch vụ " + line.serviceId() + " không có đơn giá hiệu lực tại ngày bắt đầu " + start,
                        "FR-036"));
            } else {
                recorded.put(line.serviceId(), price.get().unitPrice());
            }
        }
        if (!missing.isEmpty()) {
            throw new ConditionNotMetException(missing);
        }
        return recorded;
    }

    /**
     * Cảnh báo không chặn (FR-025): mức khác mức hiện hành (Bác sĩ đánh giá lại sau khi lập hợp đồng; Q-478 chặn lúc lập,
     * sửa); dịch vụ hoặc đơn giá không hiệu lực tại ngày bắt đầu.
     */
    List<Warning> warnings(Contract contract) {
        ContractContent content = contract.content();
        List<Warning> warnings = new ArrayList<>();
        Optional<CareLevel> current = careLevels.current(contract.residentId());
        if (current.isPresent() && current.get() != content.careLevel()) {
            warnings.add(new Warning(
                    "CONTRACT_CARE_LEVEL_MISMATCH",
                    "Mức chăm sóc hợp đồng (" + content.careLevel() + ") khác mức hiện hành (" + current.get() + ")"));
        }
        for (ServiceLine line : content.services()) {
            boolean active =
                    store.serviceKind(line.serviceId()).map(ServiceKind::active).orElse(false);
            boolean priced = line.customUnitPrice() != null
                    || prices.unitPriceAt(line.serviceId(), content.startDate(), false)
                            .isPresent();
            if (!active || !priced) {
                warnings.add(new Warning(
                        "SERVICE_PRICE_NOT_EFFECTIVE",
                        "Dịch vụ " + line.serviceId() + " hoặc đơn giá không hiệu lực tại ngày bắt đầu "
                                + content.startDate()));
            }
        }
        return warnings;
    }

    // ---- Chụp cho nhật ký -----------------------------------------------------------------------------------------

    static Map<String, Object> snapshot(Contract contract) {
        ContractContent content = contract.content();
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("residentId", contract.residentId());
        map.put("status", contract.status().name());
        map.put("residenceType", content.residenceType().name());
        map.put("startDate", content.startDate().toString());
        map.put("endDate", content.endDate() == null ? null : content.endDate().toString());
        map.put("careLevel", content.careLevel().name());
        map.put("roomTypeId", content.roomTypeId());
        map.put("bedId", content.bedId());
        map.put("residencyFeeBillingPeriod", content.residencyFeeBillingPeriod().name());
        map.put(
                "services",
                content.services().stream()
                        .map(line -> line.serviceId() + ":"
                                + line.quantity().stripTrailingZeros().toPlainString() + ":" + line.customUnitPrice())
                        .toList());
        map.put("noDepositRequired", content.noDepositRequired());
        map.put("depositAmount", content.depositAmount());
        map.put("bedHoldPolicy", content.bedHoldPolicy());
        map.put(
                "arrivalSchedule",
                content.arrivalSchedule().stream()
                        .map(ContractService::describe)
                        .toList());
        map.put("terminationCondition", content.terminationCondition());
        return map;
    }

    private static Map<String, Object> signedSnapshot(Contract contract, Map<Long, BigDecimal> recorded) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("status", contract.status().name());
        map.put("signedDate", contract.signedDate().toString());
        map.put("signingRepresentativeId", contract.signingRepresentativeId());
        map.put("scanFileId", contract.scanFileId());
        map.put("recordedUnitPrices", recorded.toString());
        return map;
    }

    private static String describe(ArrivalLine line) {
        return (line.dayOfWeek() == null ? line.date() : "thứ " + line.dayOfWeek()) + " " + line.arrivalTime() + "-"
                + line.departureTime();
    }
}
