package com.eldercare.backend.admission.internal.change.service;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.approval.api.ApprovalRequestApi;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.administration.approval.api.dto.ApprovalStatus;
import com.eldercare.backend.administration.approval.api.dto.ExtendedTransitions;
import com.eldercare.backend.administration.approval.api.dto.ResultRef;
import com.eldercare.backend.administration.approval.api.spi.RequestTypeHandler;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.auditlog.api.dto.Basis;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.admission.api.UnitPriceApi;
import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.api.dto.ServiceType;
import com.eldercare.backend.admission.api.dto.ServiceView;
import com.eldercare.backend.admission.api.dto.UnitPriceView;
import com.eldercare.backend.admission.api.events.AddendumApplied;
import com.eldercare.backend.admission.api.events.AddendumAppliedNotice;
import com.eldercare.backend.admission.api.events.AddendumPendingSignatureNotice;
import com.eldercare.backend.admission.api.events.DepositAmountChanged;
import com.eldercare.backend.admission.api.events.ResidenceTypeChanged;
import com.eldercare.backend.admission.api.events.ResidencyChangeOutcomeNotice;
import com.eldercare.backend.admission.api.events.ResidencyChangeReturnedToDraft;
import com.eldercare.backend.admission.api.events.ResidencyChangeSubmittedNotice;
import com.eldercare.backend.admission.api.spi.RepresentativePort;
import com.eldercare.backend.admission.internal.change.domain.Addendum;
import com.eldercare.backend.admission.internal.change.domain.ChangeType;
import com.eldercare.backend.admission.internal.change.domain.RegistrableServiceTypes;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent.ServiceChange;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeDigest;
import com.eldercare.backend.admission.internal.change.domain.ResidentOpinion;
import com.eldercare.backend.admission.internal.change.domain.RoomTypeOption;
import com.eldercare.backend.admission.internal.change.domain.ServiceOption;
import com.eldercare.backend.admission.internal.change.persistence.AddendumStore;
import com.eldercare.backend.admission.internal.contract.domain.CareSupplementRule;
import com.eldercare.backend.admission.internal.contract.domain.Contract;
import com.eldercare.backend.admission.internal.contract.domain.ContractVersion;
import com.eldercare.backend.admission.internal.contract.persistence.ContractStore;
import com.eldercare.backend.admission.internal.contract.service.ContractService;
import com.eldercare.backend.admission.internal.contract.service.DepositAmount;
import com.eldercare.backend.admission.internal.domain.ResidencyFeeBillingPeriods;
import com.eldercare.backend.admission.internal.transition.service.ResidencyLock;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.AssessmentApi;
import com.eldercare.backend.resident.api.CareLevelApi;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.AssessmentSummary;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import com.eldercare.backend.roombedallocation.api.BedAllocationCommandApi;
import com.eldercare.backend.roombedallocation.api.LocationStructureApi;
import com.eldercare.backend.roombedallocation.api.RoomPolicyApi;
import com.eldercare.backend.roombedallocation.api.RoomTypeAvailabilityApi;
import com.eldercare.backend.roombedallocation.api.dto.RoomTypeRef;
import com.eldercare.backend.roombedallocation.api.spi.CareLevelCode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Loại yêu cầu {@code M02.RESIDENCY_CHANGE} (FR-037 → FR-047, DBR-07; research T-06): thay đổi lưu trú qua yêu cầu có duyệt
 * thành phụ lục. Duyệt tạo phụ lục Chờ hiệu lực và khóa thuộc tính (FR-046); tới ngày hiệu lực {@link #apply} thêm phiên
 * bản nội dung, đổi mức chăm sóc qua 001, đổi ngày kết thúc và phát sự kiện trong một transaction (FR-042). Quản lý viện
 * duyệt mọi yêu cầu, không còn thay đổi nhỏ (Q-492); đổi mức chăm sóc của 001 chuyển yêu
 * cầu sang {@code SUPERSEDED} qua chuyển mở rộng (FR-036a).
 */
@Component
class ResidencyChangeHandler implements RequestTypeHandler {

    static final String TYPE = "M02.RESIDENCY_CHANGE";
    static final String ADDENDUM_ENTITY = "M02.ADDENDUM";
    static final String SUPERSEDE = "SUPERSEDE";
    static final String SUPERSEDED = "SUPERSEDED";
    /** Bớt dòng phí lưu trú trong loại Dịch vụ (Q-464 (8); D chốt 2026-12-14). */
    static final String RESIDENCY_FEE_NOT_ALLOWED = "RESIDENCY_FEE_NOT_ALLOWED";

    static final String RESIDENCY_FEE_NOT_ALLOWED_TEXT =
            "Phí lưu trú luôn thu khi người cao tuổi còn ở; muốn đổi thì dùng loại thay đổi Loại phòng hoặc Loại lưu trú.";
    /** Bớt dòng phí bán trú trong loại Dịch vụ (Q-566; D chốt 2026-12-20). */
    static final String DAY_CARE_FEE_NOT_ALLOWED = "DAY_CARE_FEE_NOT_ALLOWED";

    static final String DAY_CARE_FEE_NOT_ALLOWED_TEXT =
            "Phí bán trú luôn thu khi người cao tuổi còn bán trú; muốn đổi thì dùng loại thay đổi Loại lưu trú.";
    static final String RESIDENCE_TYPE_UNCHANGED = "RESIDENCE_TYPE_UNCHANGED";
    static final String ARRIVAL_SCHEDULE_UNCHANGED = "ARRIVAL_SCHEDULE_UNCHANGED";
    static final String ARRIVAL_SCHEDULE_DUPLICATE_DAY = "ARRIVAL_SCHEDULE_DUPLICATE_DAY";
    static final String SAME_ROOM_TYPE = "BED_CHANGE_SAME_ROOM_TYPE";
    static final String CARE_LEVEL_NOT_FROM_ASSESSMENT = "CARE_LEVEL_NOT_FROM_ASSESSMENT";
    static final String CARE_LEVEL_NEEDS_ROOM_CHANGE = "CARE_LEVEL_NEEDS_ROOM_CHANGE";
    static final String BED_NOT_CHOSEN = "BED_NOT_CHOSEN";
    static final AuditAction ADDENDUM_CREATED = new AuditAction("M02_ADDENDUM_CREATED", false);
    static final AuditAction ADDENDUM_APPLIED = new AuditAction("M02_ADDENDUM_APPLIED", false);
    static final AuditAction ADDENDUM_NOT_APPLIED = new AuditAction("M02_ADDENDUM_NOT_APPLIED", false);
    static final AuditAction ADDENDUM_CANCELLED = new AuditAction("M02_ADDENDUM_CANCELLED", false);
    static final AuditAction ADDENDUM_SIGNED = new AuditAction("M02_ADDENDUM_SIGNED", false);
    static final AuditAction ADDENDUM_SIGNING_APPOINTED = new AuditAction("M02_ADDENDUM_SIGNING_APPOINTED", true);

    private final ContractStore contracts;
    private final AddendumStore addenda;
    private final ResidencyChangeRules rules;
    private final ResidencyLock residencyLock;
    private final AddendumClosing closing;
    private final CareLevelApi careLevels;
    private final UnitPriceApi prices;
    private final AuditLogApi auditLog;
    private final ApplicationEventPublisher events;
    private final BusinessTime time;
    private final ObjectProvider<CurrentUser> currentUser;
    private final ObjectProvider<RepresentativePort> representatives;
    private final ObjectProvider<AccountApi> accounts;

    private final ObjectProvider<BedAllocationCommandApi> beds;
    private final ObjectProvider<LocationStructureApi> structure;
    private final ObjectProvider<ApprovalRequestApi> approvals;
    private final ObjectProvider<AssessmentApi> assessments;
    private final ParameterApi parameters;
    private final ObjectProvider<ResidentApi> residents;
    private final ObjectProvider<RoomPolicyApi> roomPolicy;
    private final ObjectProvider<RoomTypeAvailabilityApi> roomTypes;

    ResidencyChangeHandler(
            ObjectProvider<AssessmentApi> assessments,
            ObjectProvider<BedAllocationCommandApi> beds,
            ObjectProvider<LocationStructureApi> structure,
            ObjectProvider<ApprovalRequestApi> approvals,
            ContractStore contracts,
            AddendumStore addenda,
            ResidencyChangeRules rules,
            ResidencyLock residencyLock,
            AddendumClosing closing,
            CareLevelApi careLevels,
            UnitPriceApi prices,
            AuditLogApi auditLog,
            ApplicationEventPublisher events,
            BusinessTime time,
            ObjectProvider<CurrentUser> currentUser,
            ObjectProvider<RepresentativePort> representatives,
            ObjectProvider<AccountApi> accounts,
            ObjectProvider<ResidentApi> residents,
            ParameterApi parameters,
            ObjectProvider<RoomPolicyApi> roomPolicy,
            ObjectProvider<RoomTypeAvailabilityApi> roomTypes) {
        this.roomTypes = roomTypes;
        this.parameters = parameters;
        this.assessments = assessments;
        this.beds = beds;
        this.structure = structure;
        this.approvals = approvals;
        this.contracts = contracts;
        this.addenda = addenda;
        this.rules = rules;
        this.residencyLock = residencyLock;
        this.closing = closing;
        this.careLevels = careLevels;
        this.prices = prices;
        this.auditLog = auditLog;
        this.events = events;
        this.time = time;
        this.currentUser = currentUser;
        this.representatives = representatives;
        this.accounts = accounts;
        this.residents = residents;
        this.roomPolicy = roomPolicy;
    }

    @Override
    public String typeCode() {
        return TYPE;
    }

    /**
     * Q-564: Bác sĩ (không kiêm Hành chính) không lập yêu cầu điều chỉnh, kể cả qua đường lập chung của 000; chặn ở
     * đây vì {@link #validateContent} cho Bác sĩ qua khi sửa nháp kèm dấu quyết định (Q-565).
     */
    @Override
    public Optional<Boolean> creatorInOwnScope(CurrentUser user, JsonNode content) {
        if (user.roles().contains(Role.DOCTOR) && !user.roles().contains(Role.OFFICE_STAFF)) {
            return Optional.of(false);
        }
        return Optional.empty();
    }

    /**
     * Hình dạng nội dung (422) và ai được lập loại nào (FR-039): Bác sĩ chỉ loại đổi mức chăm sóc; người thân phải là
     * người đại diện hiệu lực của người cao tuổi.
     */
    @Override
    public void validateContent(JsonNode content) {
        ResidencyChangeContent change = ResidencyChangeContent.parse(content);
        CurrentUser user = currentUser.getObject();
        // Q-564 (D chốt 2026-12-19): điều chỉnh hợp đồng chỉ bắt đầu từ gia đình (gửi đề nghị, hoặc Hành chính lập tại
        // quầy); Bác sĩ đánh giá lại khi có đề nghị, không tự lập yêu cầu. Bác sĩ ghi quyết định của người đại diện
        // (Q-565) sửa nháp kèm dấu continuedAfterAssessment; lúc lập, dấu này bị bỏ khỏi nội dung nên không giả được
        if (user.roles().contains(Role.DOCTOR)
                && !user.roles().contains(Role.OFFICE_STAFF)
                && !content.has(CONTINUED_AFTER_ASSESSMENT)) {
            throw new PermissionDeniedException(
                    "Bác sĩ không lập yêu cầu điều chỉnh; gia đình gửi đề nghị hoặc Hành chính lập tại viện (Q-564).");
        }
        requireRepresentativeIfFamily(change.contractId());
        // Q-550 (D chốt 2026-12-18, thay phần cổng của Q-492): người đại diện chỉ đề nghị thêm dịch vụ qua cổng
        if (user.type() == AccountType.FAMILY_MEMBER
                && change.has(ChangeType.SERVICE)
                && change.services().stream().anyMatch(l -> l.action() != ServiceChange.Action.ADD)) {
            throw new PermissionDeniedException(
                    "Người đại diện chỉ đề nghị thêm dịch vụ qua cổng; bớt dịch vụ vui lòng liên hệ Hành chính (Q-550).");
        }
        List<UnmetCondition> serviceTypes = serviceTypeConditions(change);
        if (!serviceTypes.isEmpty()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    RegistrableServiceTypes.CODE,
                    serviceTypes.stream().map(UnmetCondition::description).collect(Collectors.joining("; ")));
        }
        List<UnmetCondition> careLevel = careLevelConditions(change);
        if (!careLevel.isEmpty()) {
            throw new ConditionNotMetException(careLevel);
        }
        List<UnmetCondition> supplements = supplementLevelConditions(change);
        if (!supplements.isEmpty()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    CareSupplementRule.CODE,
                    supplements.getFirst().description());
        }
        roomTypeWish(content, change);
        List<UnmetCondition> roomType = roomTypeConditions(change);
        if (!roomType.isEmpty()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    SAME_ROOM_TYPE,
                    roomType.stream().map(UnmetCondition::description).collect(Collectors.joining("; ")));
        }
        List<UnmetCondition> residenceType = residenceTypeConditions(change);
        if (!residenceType.isEmpty()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    RESIDENCE_TYPE_UNCHANGED,
                    residenceType.stream().map(UnmetCondition::description).collect(Collectors.joining("; ")));
        }
        List<UnmetCondition> billingPeriod = billingPeriodConditions(change);
        if (!billingPeriod.isEmpty()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    ResidencyFeeBillingPeriods.NOT_ALLOWED,
                    billingPeriod.stream().map(UnmetCondition::description).collect(Collectors.joining("; ")));
        }
        List<UnmetCondition> arrivalSchedule = arrivalScheduleConditions(change);
        if (!arrivalSchedule.isEmpty()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    arrivalSchedule.getFirst().code(),
                    arrivalSchedule.stream().map(UnmetCondition::description).collect(Collectors.joining("; ")));
        }
    }

    /**
     * Q-548 (D chốt 2026-12-18): loại phòng người đại diện đề nghị phải là loại phòng đang Hiệu lực (422
     * {@code INVALID_VALUE}) và khác loại phòng của hợp đồng (422 {@code BED_CHANGE_SAME_ROOM_TYPE}).
     */
    private void roomTypeWish(JsonNode content, ResidencyChangeContent change) {
        Long wish = ResidencyChangeContent.preferredRoomTypeId(content);
        if (wish == null || !change.has(ChangeType.BED)) {
            return;
        }
        if (structure.getObject().roomType(wish).isEmpty()) {
            throw new InvalidValueException("preferredRoomTypeId không phải loại phòng đang hiệu lực");
        }
        JsonNode current = base(change.contractId())
                .map(v -> v.content().get("roomTypeId"))
                .orElse(null);
        if (current != null
                && current.isIntegralNumber()
                && current.asLong() == wish
                && !currentRoomRejectsNewLevel(change)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    SAME_ROOM_TYPE,
                    "Loại phòng đề nghị trùng loại phòng của hợp đồng hiện hành");
        }
    }

    /** Người thân chỉ thao tác trên hợp đồng của người mình là người đại diện hiệu lực (FR-039); nhân viên bỏ qua. */
    public void requireRepresentativeIfFamily(long contractId) {
        CurrentUser user = currentUser.getObject();
        if (user.type() != AccountType.FAMILY_MEMBER) {
            return;
        }
        Contract contract = contracts.find(contractId).orElseThrow(NotFoundException::new);
        RepresentativePort port = representatives.getIfAvailable();
        boolean representative = port != null
                && user.familyMemberId()
                        .map(id -> port.isActiveRepresentative(id, contract.residentId(), time.today()))
                        .orElse(false);
        if (!representative) {
            throw new PermissionDeniedException(
                    "Chỉ người đại diện hợp pháp đang có hiệu lực mới được lập yêu cầu qua cổng thông tin gia đình.");
        }
    }

    /**
     * Q-548 (D chốt 2026-12-18): loại phòng đang Hiệu lực kèm phí lưu trú theo kỳ tính phí hiện hành của hợp đồng, để người
     * đại diện chọn loại phòng mong muốn; đánh dấu loại phòng hiện tại. Hợp đồng bán trú chuyển sang nội trú thì giá theo
     * kỳ tính phí gia đình chọn ({@code wanted}, D chốt 2026-12-19); bán trú không nêu kỳ thì rỗng.
     */
    public List<RoomTypeOption> roomTypeOptions(long contractId) {
        return roomTypeOptions(contractId, null);
    }

    public List<RoomTypeOption> roomTypeOptions(long contractId, BillingPeriod wanted) {
        Optional<ContractVersion> base = base(contractId);
        if (base.isEmpty()) {
            return List.of();
        }
        JsonNode period = base.get().content().get("residencyFeeBillingPeriod");
        boolean dayCare = baseType(base.get()) == ResidenceType.DAY_CARE;
        BillingPeriod billing = wanted != null
                ? wanted
                : !dayCare && period != null && period.isString() ? BillingPeriod.valueOf(period.asString()) : null;
        if (billing == null) {
            return List.of();
        }
        JsonNode current = base.get().content().get("roomTypeId");
        LocalDate today = time.today();
        // D chốt 2026-12-21: chỉ loại phòng còn giường Trống chuyển tới được (tầng đúng mức chăm sóc, giới tính...);
        // hợp
        // đồng bán trú chưa có giường nên chưa lọc
        RoomTypeAvailabilityApi bedApi = roomTypes.getIfAvailable();
        Contract contract = contracts.find(contractId).orElse(null);
        Set<Long> freeTypes = null;
        if (bedApi != null && contract != null) {
            if (!dayCare) {
                freeTypes = bedApi.roomTypeIdsWithFreeBed(contract.residentId(), today);
            } else if (billing == BillingPeriod.MONTH || billing == BillingPeriod.DAY) {
                // bán trú sang nội trú: chưa có giường, xét theo điều kiện đặt trước phân bổ đầu tiên (mục 1.4a)
                freeTypes = bedApi.roomTypeIdsWithFreeBedForFirstAllocation(
                        contract.residentId(), today, billing == BillingPeriod.DAY);
            }
        }
        final Set<Long> free = freeTypes;
        boolean pending =
                bedApi != null && contract != null && !dayCare && bedApi.hasPendingTransfer(contract.residentId());
        return structure.getObject().activeRoomTypes().stream()
                .map(t -> new RoomTypeOption(
                        t.id(),
                        t.name(),
                        current != null && current.isIntegralNumber() && current.asLong() == t.id(),
                        prices.residencyFeeServiceOf(t.id(), billing)
                                .flatMap(s -> prices.unitPriceAt(s.id(), today, false))
                                .map(UnitPriceView::unitPrice)
                                .orElse(null),
                        billing,
                        free == null || free.contains(t.id()),
                        pending))
                .toList();
    }

    /** Q-550: dịch vụ đăng ký được (FR-043k), đang hiệu lực, chưa có trong hợp đồng hiện hành, kèm đơn giá hôm nay. */
    public List<ServiceOption> serviceOptions(long contractId) {
        Optional<ContractVersion> base = base(contractId);
        if (base.isEmpty()) {
            return List.of();
        }
        Set<Long> current = new HashSet<>();
        for (var line : base.get().content().path("services")) {
            current.add(line.path("serviceId").asLong());
        }
        LocalDate today = time.today();
        // D yêu cầu 2026-12-19: chưa ở mức Chăm sóc đặc biệt thì không đưa phụ phí chăm sóc (Q-509), tránh chọn được mà
        // gửi bị từ chối CARE_SUPPLEMENT_REQUIRES_SPECIAL
        boolean supplementsAllowed = CareSupplementRule.allowed(
                levelOf(base.get().content().path("careLevel").asString("")));
        return RegistrableServiceTypes.REGISTRABLE.stream()
                .filter(type -> supplementsAllowed || !CareSupplementRule.TYPE.equals(type))
                .sorted()
                .flatMap(type -> prices.activeServicesOf(ServiceType.valueOf(type)).stream())
                .filter(s -> !current.contains(s.id()))
                .map(s -> new ServiceOption(
                        s.id(),
                        s.name(),
                        s.unit(),
                        prices.unitPriceAt(s.id(), today, false)
                                .map(UnitPriceView::unitPrice)
                                .orElse(null),
                        s.billingPeriod()))
                .toList();
    }

    /**
     * Q-548: yêu cầu Loại phòng chưa có giường (người đại diện chỉ đề nghị loại phòng) thì Hành chính chọn giường trước khi
     * gửi duyệt (409).
     */
    List<UnmetCondition> bedChoiceConditions(ResidencyChangeContent change) {
        if (!change.has(ChangeType.BED) || change.newBedId() != null) {
            return List.of();
        }
        return List.of(new UnmetCondition(
                BED_NOT_CHOSEN,
                "Gia đình đề nghị đổi loại phòng: chọn giường thuộc loại phòng này trước khi gửi duyệt"));
    }

    /**
     * Lịch đến mới không được trùng thứ/ngày giữa các dòng và không được trùng hoàn toàn lịch đến hiện hành của hợp
     * đồng bán trú (khi không đồng thời đổi loại lưu trú). Kiểm khi lập, sửa (422 qua {@link #validateContent}), gửi
     * duyệt và duyệt (409 cùng mã).
     */
    List<UnmetCondition> arrivalScheduleConditions(ResidencyChangeContent change) {
        if (!change.has(ChangeType.ARRIVAL_SCHEDULE) || change.arrivalSchedule().isEmpty()) {
            return List.of();
        }
        Set<String> seenKeys = new java.util.HashSet<>();
        for (ResidencyChangeContent.ArrivalChange line : change.arrivalSchedule()) {
            String key = line.dayOfWeek() != null ? "W:" + line.dayOfWeek() : "D:" + line.date();
            if (!seenKeys.add(key)) {
                return List.of(new UnmetCondition(
                        ARRIVAL_SCHEDULE_DUPLICATE_DAY, "Mỗi thứ hoặc ngày trong lịch đến chỉ được chọn một dòng."));
            }
        }
        if (change.has(ChangeType.RESIDENCE_TYPE)) {
            return List.of();
        }
        Optional<ContractVersion> base = base(change.contractId());
        if (base.isEmpty() || baseType(base.get()) != ResidenceType.DAY_CARE) {
            return List.of();
        }
        Set<ResidencyChangeContent.ArrivalChange> current = new java.util.HashSet<>();
        for (JsonNode node : base.get().content().path("arrivalSchedule")) {
            Integer day = node.hasNonNull("dayOfWeek") ? node.get("dayOfWeek").asInt() : null;
            LocalDate date =
                    node.hasNonNull("date") ? LocalDate.parse(node.get("date").asString()) : null;
            java.time.LocalTime arrival =
                    java.time.LocalTime.parse(node.path("arrivalTime").asString(""));
            java.time.LocalTime departure =
                    java.time.LocalTime.parse(node.path("departureTime").asString(""));
            current.add(new ResidencyChangeContent.ArrivalChange(day, date, arrival, departure));
        }
        if (!current.isEmpty() && current.equals(new java.util.HashSet<>(change.arrivalSchedule()))) {
            return List.of(new UnmetCondition(
                    ARRIVAL_SCHEDULE_UNCHANGED, "Lịch đến mới trùng với lịch đến hiện hành của hợp đồng."));
        }
        return List.of();
    }

    /**
     * Loại lưu trú mới không được trùng loại lưu trú hiện hành của hợp đồng. Kiểm khi lập, sửa (422 qua {@link
     * #validateContent}), gửi duyệt (409 cùng mã qua {@link #checkOnSubmit}) và duyệt.
     */
    List<UnmetCondition> residenceTypeConditions(ResidencyChangeContent change) {
        if (!change.has(ChangeType.RESIDENCE_TYPE) || change.residenceType() == null) {
            return List.of();
        }
        Optional<ContractVersion> base = base(change.contractId());
        if (base.isEmpty()) {
            return List.of();
        }
        if (baseType(base.get()) == change.residenceType()) {
            return List.of(new UnmetCondition(
                    RESIDENCE_TYPE_UNCHANGED, "Loại lưu trú mới trùng loại lưu trú hiện hành của hợp đồng."));
        }
        return List.of();
    }

    /**
     * Kiểm thử BF-08 2026-12-14: phần bắt buộc kèm đổi loại lưu trú (FR-041: sang bán trú kèm lịch đến, bán trú sang nội trú
     * kèm giường mới, nội trú ngắn ngày kèm ngày kết thúc) kiểm ngay khi gửi duyệt (409), không đợi Quản lý viện duyệt mới
     * thấy. Không kiểm lúc lập, sửa vì người đại diện gửi qua cổng không chọn giường; Hành chính hoàn thiện ở Nháp.
     */
    List<UnmetCondition> residenceTypeCompleteness(ResidencyChangeContent change) {
        if (!change.has(ChangeType.RESIDENCE_TYPE) || change.residenceType() == null) {
            return List.of();
        }
        Optional<ContractVersion> base = base(change.contractId());
        if (base.isEmpty() || baseType(base.get()) == change.residenceType()) {
            return List.of();
        }
        List<UnmetCondition> unmet = new ArrayList<>();
        if (change.residenceType() == ResidenceType.SHORT_TERM_RESIDENTIAL && change.endDate() == null) {
            unmet.add(new UnmetCondition(
                    "END_DATE_REQUIRED", "Hợp đồng nội trú ngắn ngày bắt buộc phải có ngày kết thúc."));
        }
        if (change.residenceType() == ResidenceType.DAY_CARE
                && change.arrivalSchedule().isEmpty()) {
            unmet.add(new UnmetCondition(
                    "ARRIVAL_SCHEDULE_REQUIRED",
                    "Chuyển sang hình thức bán trú bắt buộc phải thiết lập lịch đến trong tuần."));
        }
        if (baseType(base.get()) == ResidenceType.DAY_CARE
                && change.residenceType() != ResidenceType.DAY_CARE
                && change.newBedId() == null) {
            unmet.add(new UnmetCondition(
                    "BED_REQUIRED", "Chuyển từ bán trú sang nội trú bắt buộc phải chọn giường mới."));
        }
        return unmet;
    }

    /**
     * Q-462 (FR-037): đổi loại lưu trú thì kỳ tính phí sau thay đổi (kỳ mới nếu nêu, không thì kỳ hiện hành) phải hợp loại
     * mới. Kiểm khi lập, sửa (422 qua {@link #validateContent}) và gửi duyệt (409 qua {@link #checkOnSubmit}).
     */
    List<UnmetCondition> billingPeriodConditions(ResidencyChangeContent change) {
        if (!change.has(ChangeType.RESIDENCE_TYPE) || change.residenceType() == null) {
            return List.of();
        }
        Optional<ContractVersion> base = base(change.contractId());
        if (base.isEmpty()) {
            return List.of();
        }
        BillingPeriod period = change.residencyFeeBillingPeriod() != null
                ? change.residencyFeeBillingPeriod()
                : BillingPeriod.valueOf(
                        base.get().content().get("residencyFeeBillingPeriod").asString());
        if (ResidencyFeeBillingPeriods.isAllowed(change.residenceType(), period)) {
            return List.of();
        }
        return List.of(new UnmetCondition(
                ResidencyFeeBillingPeriods.NOT_ALLOWED,
                ResidencyFeeBillingPeriods.message(change.residenceType(), period)
                        + "; chọn kỳ tính phí mới (residencyFeeBillingPeriod)."));
    }

    /**
     * FR-043l (Q-445, R22): loại thay đổi "Loại phòng" (mã {@code BED}) chỉ dùng khi giường mới thuộc loại phòng khác loại
     * phòng của hợp đồng hiện hành; cùng loại phòng thì không đổi điều khoản, dùng Chuyển giường trực tiếp (7.4). Không xét
     * khi đổi giường đi kèm bán trú sang nội trú (giường đầu tiên), khi yêu cầu lập sau chuyển giường gấp, hoặc khi hợp đồng
     * chưa ghi loại phòng. Lập, sửa: 422 qua {@link #validateContent}; gửi duyệt, duyệt: 409 cùng các điều kiện khác.
     */
    List<UnmetCondition> roomTypeConditions(ResidencyChangeContent change) {
        if (!change.has(ChangeType.BED) || change.newBedId() == null || change.afterUrgentTransfer()) {
            return List.of();
        }
        // D chốt 2026-12-18, Q-546: đổi mức mà phòng hiện tại không cho phép mức mới thì được chọn giường cùng loại
        // phòng ở
        // tầng có mức mới (mức của phòng lấy theo tầng, Q-480)
        if (currentRoomRejectsNewLevel(change)) {
            return List.of();
        }
        Optional<ContractVersion> base = base(change.contractId());
        if (base.isEmpty() || change.firstBed(baseType(base.get()))) {
            return List.of();
        }
        JsonNode current = base.get().content().get("roomTypeId");
        if (current == null || current.isNull()) {
            return List.of();
        }
        boolean same = structure
                .getObject()
                .roomTypeOfBed(change.newBedId())
                .map(RoomTypeRef::id)
                .filter(id -> id == current.asLong())
                .isPresent();
        return same
                ? List.of(new UnmetCondition(
                        SAME_ROOM_TYPE,
                        "Giường mới cùng loại phòng với hợp đồng hiện hành: dùng Chuyển giường trực tiếp, không cần lập"
                                + " yêu cầu điều chỉnh hợp đồng và không ký phụ lục"))
                : List.of();
    }

    /**
     * FR-043k (Q-426, R21): dòng thêm dịch vụ chỉ thuộc phục hồi chức năng, hoạt động, đưa đi khám, tiêm; bớt chặn dòng
     * dịch vụ chăm sóc và phí lưu trú, loại khác bớt được. Lập, sửa: 422 qua {@link #validateContent}; gửi duyệt, duyệt:
     * 409 cùng các điều kiện khác (yêu cầu lập trước khi có quy tắc).
     */
    List<UnmetCondition> serviceTypeConditions(ResidencyChangeContent change) {
        if (!change.has(ChangeType.SERVICE)) {
            return List.of();
        }
        List<UnmetCondition> unmet = new ArrayList<>();
        for (ServiceChange line : change.services()) {
            if (line.action() != ServiceChange.Action.ADD) {
                // Q-297, Q-492: dịch vụ chăm sóc chỉ đổi qua loại Mức chăm sóc, không bớt trong loại Dịch vụ.
                // Phí lưu trú luôn thu khi còn ở (Q-464 (8), D chốt 2026-12-14): đổi qua Loại phòng, Loại lưu trú
                contracts.serviceKind(line.serviceId()).ifPresent(kind -> {
                    if ("CARE".equals(kind.type())) {
                        unmet.add(new UnmetCondition(
                                "CARE_SERVICE_NOT_ALLOWED",
                                "Dịch vụ chăm sóc chỉ được thay đổi thông qua chức năng đổi mức chăm sóc."));
                    } else if ("RESIDENCY_FEE".equals(kind.type())) {
                        unmet.add(new UnmetCondition(RESIDENCY_FEE_NOT_ALLOWED, RESIDENCY_FEE_NOT_ALLOWED_TEXT));
                    } else if ("DAY_CARE_SESSION".equals(kind.type())) {
                        // Q-566: phí bán trú luôn thu khi còn bán trú, như phí lưu trú
                        unmet.add(new UnmetCondition(DAY_CARE_FEE_NOT_ALLOWED, DAY_CARE_FEE_NOT_ALLOWED_TEXT));
                    }
                });
                continue;
            }
            contracts
                    .serviceKind(line.serviceId())
                    .filter(kind -> !RegistrableServiceTypes.registrable(kind.type()))
                    .ifPresent(kind -> unmet.add(new UnmetCondition(
                            RegistrableServiceTypes.CODE,
                            RegistrableServiceTypes.description(line.serviceId(), kind.type()))));
        }
        return unmet;
    }

    /**
     * FR-043j (R20): mức chăm sóc mới phải bằng mức của lần đánh giá gần nhất đã xác nhận, và mức đó khác mức của hợp đồng
     * hiện hành. Kiểm khi lập, sửa (409 qua {@link #validateContent}), gửi duyệt và duyệt (cùng các điều kiện khác).
     */
    /**
     * D chốt 2026-12-18, Q-546 (thay Q-19 "không chặn, chỉ cảnh báo"): đổi mức chăm sóc mà phòng hiện tại không cho phép mức mới
     * (mức của phòng lấy theo tầng, Q-480) thì yêu cầu phải kèm loại thay đổi Loại phòng có giường mới. Chỉ kiểm lúc gửi
     * duyệt, duyệt (409): Bác sĩ lập nháp đổi mức không chọn được phòng, Hành chính bổ sung trước khi gửi.
     */
    List<UnmetCondition> roomLevelConditions(ResidencyChangeContent change) {
        if (change.has(ChangeType.BED) && change.newBedId() != null) {
            return List.of();
        }
        return currentRoomRejectsNewLevel(change)
                ? List.of(new UnmetCondition(
                        CARE_LEVEL_NEEDS_ROOM_CHANGE,
                        "Phòng hiện tại không cho phép mức chăm sóc mới (" + levelName(change.careLevel())
                                + "): chọn kèm Loại phòng và giường ở tầng có mức này"))
                : List.of();
    }

    /** Yêu cầu đổi mức (không sang bán trú) mà phòng của phân bổ đang hiệu lực không cho phép mức mới. */
    private boolean currentRoomRejectsNewLevel(ResidencyChangeContent change) {
        if (!change.has(ChangeType.CARE_LEVEL) || change.careLevel() == null) {
            return false;
        }
        if (change.has(ChangeType.RESIDENCE_TYPE) && change.residenceType() == ResidenceType.DAY_CARE) {
            return false;
        }
        RoomPolicyApi policy = roomPolicy.getIfAvailable();
        Contract contract = contracts.find(change.contractId()).orElse(null);
        if (policy == null || contract == null) {
            return false;
        }
        return !policy.currentRoomAllows(contract.residentId(), levelCode(change));
    }

    /**
     * Mức chăm sóc mới của yêu cầu theo mã của 003; không đổi mức thì null (giường mới kiểm theo mức hiện tại). D chốt
     * 2026-12-19: đổi mức kèm giường thì giường mới kiểm theo mức mới (Q-546).
     */
    static CareLevelCode levelCode(ResidencyChangeContent change) {
        if (!change.has(ChangeType.CARE_LEVEL) || change.careLevel() == null) return null;
        return switch (change.careLevel()) {
            case BASIC -> CareLevelCode.BASIC;
            case REGULAR -> CareLevelCode.FREQUENT;
            case SPECIAL -> CareLevelCode.SPECIAL;
        };
    }

    /**
     * FR-043j sửa theo Q-564 (D chốt 2026-12-19, thay Q-561): mức mới khác mức của hợp đồng; tăng hay hạ đều chờ Bác sĩ
     * đánh giá lại ({@link #careLevelReview}), không còn mức sàn.
     */
    List<UnmetCondition> careLevelConditions(ResidencyChangeContent change) {
        if (!change.has(ChangeType.CARE_LEVEL) && !change.has(ChangeType.RESIDENCE_TYPE)) {
            return List.of();
        }
        Contract contract = contracts.find(change.contractId()).orElse(null);
        Optional<ContractVersion> base = contract == null ? Optional.empty() : base(contract.id());
        if (contract == null || base.isEmpty()) {
            return List.of();
        }
        // Bán trú chỉ nhận mức Cơ bản (DayCareRule)
        var dayCare = ResidencyChangeRules.dayCareConditions(base.get().content(), change);
        if (!dayCare.isEmpty() || !change.has(ChangeType.CARE_LEVEL) || change.careLevel() == null) {
            return dayCare;
        }
        if (change.careLevel()
                .name()
                .equals(base.get().content().path("careLevel").asString(""))) {
            return List.of(new UnmetCondition(
                    CARE_LEVEL_NOT_FROM_ASSESSMENT,
                    "Mức chăm sóc mới trùng mức của hợp đồng (" + levelName(change.careLevel()) + ")"));
        }
        return List.of();
    }

    /**
     * Vị trí giường mới của yêu cầu đổi giường để người đại diện biết đi thăm ở đâu: chỉ khi yêu cầu đã duyệt hoặc đã áp
     * dụng (D 2026-12-21; người đại diện đã xem được vị trí hiện tại của người cao tuổi ở cổng).
     */
    public Optional<String> newBedLocation(ApprovalRequestView request) {
        if (!ApprovalStatus.APPROVED.equals(request.status()) && !ApprovalStatus.APPLIED.equals(request.status())) {
            return Optional.empty();
        }
        ResidencyChangeContent change = ResidencyChangeContent.parse(request.content());
        if (!change.has(ChangeType.BED) || change.newBedId() == null) {
            return Optional.empty();
        }
        return structure
                .getObject()
                .bed(change.newBedId())
                .map(v -> (v.floorName() == null ? "" : v.floorName() + ", ") + "phòng " + v.roomName() + ", giường "
                        + v.bedCode());
    }

    /** Trạng thái đánh giá lại của yêu cầu đổi mức (Q-564). */
    public enum CareLevelReview {
        /** Chờ Bác sĩ đánh giá lại. */
        AWAITING_ASSESSMENT,
        /** Bác sĩ đánh giá khác mức đề nghị; chờ gia đình tiếp tục hoặc hủy. */
        AWAITING_FAMILY_DECISION,
        /** Bác sĩ đánh giá trùng mức đề nghị. */
        MATCHED,
        /** Bác sĩ đánh giá khác mức đề nghị, gia đình chọn tiếp tục. */
        CONTINUED
    }

    /** Trường nội dung ghi lần đánh giá mà gia đình chọn tiếp tục dù khác mức đề nghị (Q-564). */
    static final String CONTINUED_AFTER_ASSESSMENT = "continuedAfterAssessment";

    static final String CARE_LEVEL_AWAITING_ASSESSMENT = "CARE_LEVEL_AWAITING_ASSESSMENT";
    static final String CARE_LEVEL_AWAITING_FAMILY_DECISION = "CARE_LEVEL_AWAITING_FAMILY_DECISION";

    /**
     * Q-564: yêu cầu có đổi mức thì Bác sĩ đánh giá lại sau khi yêu cầu được lập; trùng mức đề nghị thì đi tiếp, khác thì gia
     * đình quyết định tiếp tục với mức đã đề nghị hoặc hủy. Không có đổi mức thì rỗng.
     */
    public Optional<CareLevelReview> careLevelReview(ApprovalRequestView request) {
        ResidencyChangeContent change = ResidencyChangeContent.parse(request.content());
        if (!change.has(ChangeType.CARE_LEVEL)
                || change.careLevel() == null
                || request.target() == null
                || request.target().residentId() == null) {
            return Optional.empty();
        }
        Optional<AssessmentSummary> assessed = reassessment(request);
        if (assessed.isEmpty()) {
            return Optional.of(CareLevelReview.AWAITING_ASSESSMENT);
        }
        if (assessed.get().careLevel() == change.careLevel()) {
            return Optional.of(CareLevelReview.MATCHED);
        }
        return Optional.of(
                continuedAfter(request.content(), assessed.get().id())
                        ? CareLevelReview.CONTINUED
                        : CareLevelReview.AWAITING_FAMILY_DECISION);
    }

    /** Lần đánh giá Bác sĩ xác nhận sau khi yêu cầu được lập (Q-564); lần đánh giá trước đó không tính. */
    public Optional<AssessmentSummary> reassessment(ApprovalRequestView request) {
        if (request.target() == null || request.target().residentId() == null || request.createdAt() == null) {
            return Optional.empty();
        }
        return assessments
                .getObject()
                .latestConfirmed(request.target().residentId())
                .filter(a -> a.confirmedAt() != null && a.confirmedAt().isAfter(request.createdAt()));
    }

    static boolean continuedAfter(JsonNode content, long assessmentId) {
        JsonNode decided = content == null ? null : content.get(CONTINUED_AFTER_ASSESSMENT);
        return decided != null && decided.path("assessmentId").asLong(-1L) == assessmentId;
    }

    /** Điều kiện gửi duyệt của bước đánh giá lại (Q-564). */
    List<UnmetCondition> careLevelReviewConditions(ApprovalRequestView request) {
        return careLevelReview(request)
                .map(review -> switch (review) {
                    case AWAITING_ASSESSMENT ->
                        List.of(new UnmetCondition(
                                CARE_LEVEL_AWAITING_ASSESSMENT, "Chờ Bác sĩ đánh giá lại mức chăm sóc (Q-564)"));
                    case AWAITING_FAMILY_DECISION ->
                        List.of(new UnmetCondition(
                                CARE_LEVEL_AWAITING_FAMILY_DECISION,
                                "Bác sĩ đánh giá mức "
                                        + reassessment(request)
                                                .map(a -> levelName(a.careLevel()))
                                                .orElse("")
                                        + ", khác mức đề nghị; chờ gia đình chọn tiếp tục hoặc hủy (Q-564)"));
                    case MATCHED, CONTINUED -> List.<UnmetCondition>of();
                })
                .orElse(List.of());
    }

    /** Yêu cầu đổi mức đang chờ Bác sĩ đánh giá lại (Q-564): Bác sĩ xem nháp, có việc "Đánh giá lại mức chăm sóc". */
    public boolean awaitsReassessment(ApprovalRequestView request) {
        return careLevelReview(request)
                .filter(r -> r == CareLevelReview.AWAITING_ASSESSMENT)
                .isPresent();
    }

    /**
     * Q-509: sau thay đổi, hợp đồng còn phụ phí chăm sóc thì mức phải là Chăm sóc đặc biệt: thêm phụ phí khi mức không
     * phải Đặc biệt, hoặc hạ mức khỏi Đặc biệt mà không bớt phụ phí trong cùng yêu cầu thì không đạt. Chỉ xét yêu cầu có loại
     * Dịch vụ hoặc Mức chăm sóc.
     */
    List<UnmetCondition> supplementLevelConditions(ResidencyChangeContent change) {
        if (!change.has(ChangeType.SERVICE) && !change.has(ChangeType.CARE_LEVEL)) {
            return List.of();
        }
        Contract contract = contracts.find(change.contractId()).orElse(null);
        Optional<ContractVersion> base = contract == null ? Optional.empty() : base(contract.id());
        if (base.isEmpty()) {
            return List.of();
        }
        CareLevel level = change.has(ChangeType.CARE_LEVEL) && change.careLevel() != null
                ? change.careLevel()
                : levelOf(base.get().content().path("careLevel").asString(""));
        if (CareSupplementRule.allowed(level)) {
            return List.of();
        }
        Set<Long> after = new HashSet<>();
        for (var line : base.get().content().path("services")) {
            after.add(line.path("serviceId").asLong());
        }
        if (change.has(ChangeType.SERVICE)) {
            for (ServiceChange line : change.services()) {
                if (line.action() == ServiceChange.Action.ADD) after.add(line.serviceId());
                else after.remove(line.serviceId());
            }
        }
        boolean hasSupplement = after.stream()
                .anyMatch(id -> contracts
                        .serviceKind(id)
                        .filter(kind -> CareSupplementRule.TYPE.equals(kind.type()))
                        .isPresent());
        return hasSupplement
                ? List.of(new UnmetCondition(
                        CareSupplementRule.CODE,
                        CareSupplementRule.MESSAGE + "; hạ mức thì bớt các phụ phí này trong cùng yêu cầu"))
                : List.of();
    }

    private static CareLevel levelOf(String code) {
        try {
            return CareLevel.valueOf(code);
        } catch (IllegalArgumentException unknown) {
            return null;
        }
    }

    /** Lần đánh giá gần nhất đã xác nhận, để giao diện điền sẵn mức chăm sóc mới (FR-043j). */
    Optional<AssessmentSummary> assessedLevel(long residentId) {
        return assessments.getObject().latestConfirmed(residentId);
    }

    private static String levelName(CareLevel level) {
        return switch (level) {
            case BASIC -> "Chăm sóc cơ bản";
            case REGULAR -> "Chăm sóc thường xuyên";
            case SPECIAL -> "Chăm sóc đặc biệt";
        };
    }

    /**
     * Sửa, gửi duyệt Nháp (FR-039): người yêu cầu, hoặc Hành chính khi người yêu cầu là người đại diện gửi qua cổng người
     * thân (tài khoản người thân) hoặc là Bác sĩ (Hành chính hoàn thiện rồi gửi duyệt). Hủy vẫn chỉ
     * người yêu cầu (000).
     */
    @Override
    public boolean mayActOnDraft(CurrentUser user, ApprovalRequestView request) {
        if (request.requesterId() == user.accountId()) {
            return true;
        }
        // Q-565: Bác sĩ ghi quyết định của người đại diện vào nháp (continue-after-assessment); chỉ ở bước chờ quyết
        // định, lúc đó gửi duyệt vẫn bị chặn bởi điều kiện CARE_LEVEL_AWAITING_FAMILY_DECISION
        if (mayDecideCareLevel(user, request)) {
            return true;
        }
        // Hành chính hoàn thiện cả nháp của Bác sĩ rồi gửi duyệt (Bác sĩ không tự gửi duyệt)
        return user.roles().contains(Role.OFFICE_STAFF)
                && accounts.getObject()
                        .byId(request.requesterId())
                        .filter(requester -> requester.type() == AccountType.FAMILY_MEMBER
                                || (requester.roles().contains(Role.DOCTOR)
                                        && !requester.roles().contains(Role.OFFICE_STAFF)))
                        .isPresent();
    }

    /**
     * Q-562: yêu cầu do Hành chính (hoặc Quản lý viện) lập khi người nhà đến viện làm trực tiếp; không phải người đại
     * diện gửi qua app, không phải Bác sĩ lập. Ký phụ lục tại viện nên web không hiện hẹn ngày ký.
     */
    public boolean requestedAtFacility(long requesterId) {
        return accounts.getObject()
                .byId(requesterId)
                .filter(requester -> requester.type() != AccountType.FAMILY_MEMBER
                        && !(requester.roles().contains(Role.DOCTOR)
                                && !requester.roles().contains(Role.OFFICE_STAFF)))
                .isPresent();
    }

    /**
     * Chỉ người lập, Hành chính (xem nháp cùng bộ phận, của Bác sĩ và của người đại diện) được xem bản Nháp; Quản lý
     * viện chỉ xem khi yêu cầu đã gửi duyệt hoặc do chính mình lập.
     */
    @Override
    public boolean mayViewDraft(CurrentUser user, ApprovalRequestView request) {
        return mayActOnDraft(user, request)
                || (user.type() != AccountType.FAMILY_MEMBER && user.roles().contains(Role.OFFICE_STAFF))
                // Q-564: Bác sĩ xem nháp đổi mức của gia đình để đánh giá lại
                || (user.type() != AccountType.FAMILY_MEMBER
                        && user.roles().contains(Role.DOCTOR)
                        // Q-571: sau khi bỏ phần đổi mức, Bác sĩ vừa ghi vẫn đọc được kết quả
                        && (careLevelReview(request).isPresent()
                                || request.content().has(CONTINUED_AFTER_ASSESSMENT)));
    }

    /**
     * Q-564 (D chốt 2026-12-19): Bác sĩ trao đổi với gia đình rồi ghi quyết định ngay sau khi đánh giá khác mức đề nghị;
     * yêu cầu đang chờ quyết định đó. Chỉ Bác sĩ ghi (D bỏ phần Hành chính ghi thay 2026-12-20, Q-565).
     */
    public boolean mayDecideCareLevel(CurrentUser user, ApprovalRequestView request) {
        return user.type() != AccountType.FAMILY_MEMBER
                && user.roles().contains(Role.DOCTOR)
                && ApprovalStatus.DRAFT.equals(request.status())
                && careLevelReview(request)
                        .filter(r -> r == CareLevelReview.AWAITING_FAMILY_DECISION)
                        .isPresent();
    }

    /** Hành chính, Bác sĩ, người đại diện lập (Phụ lục 27 dòng "Yêu cầu thay đổi lưu trú", ô T). */
    @Override
    public PermissionKey createPermission() {
        return new PermissionKey(Function.RESIDENCY_CHANGE_REQUEST, Operation.CREATE);
    }

    /** Chỉ Quản lý viện duyệt mọi yêu cầu điều chỉnh hợp đồng (Q-492: bỏ "thay đổi nhỏ" do Hành chính duyệt). */
    @Override
    public PermissionKey approvePermission() {
        return new PermissionKey(Function.RESIDENCY_CHANGE_REQUEST, Operation.APPROVE);
    }

    @Override
    public Target scope(JsonNode content) {
        long contractId = ResidencyChangeContent.parse(content).contractId();
        return contracts
                .find(contractId)
                .map(contract -> ContractService.target(contract.id(), contract.residentId()))
                .orElse(new Target(ContractService.ENTITY_TYPE, String.valueOf(contractId), null, null));
    }

    /** Chỉ Quản lý viện duyệt (Q-492, bỏ "thay đổi nhỏ" do Hành chính duyệt). */
    @Override
    public Optional<Set<Role>> approverRoleRestriction(ApprovalRequestView request) {
        return Optional.of(Set.of(Role.NURSING_HOME_MANAGER));
    }

    /** FR-041, FR-046, FR-022, FR-040 khi duyệt; vi phạm thì 409 liệt kê đủ, yêu cầu giữ Chờ duyệt. */
    @Override
    public List<UnmetCondition> checkOnApprove(ApprovalRequestView request) {
        ResidencyChangeContent change = ResidencyChangeContent.parse(request.content());
        Contract contract = contracts.find(change.contractId()).orElseThrow(NotFoundException::new);
        Optional<ContractVersion> base = base(change.contractId());
        if (base.isEmpty()) {
            return List.of(new UnmetCondition("CONTRACT_NOT_ACTIVE", "Hợp đồng chưa có nội dung đã ký"));
        }
        // D yêu cầu 2026-12-19: gửi duyệt kiểm đủ như duyệt (cả điều kiện giường), duyệt kiểm lại cùng bộ điều kiện
        return checkOnSubmit(request);
    }

    /**
     * Kiểm điều kiện của từng loại thay đổi khi gửi duyệt. Không còn bước xác nhận với người đại diện (Q-557); Bác sĩ
     * không tự gửi duyệt, Hành chính hoàn thiện rồi gửi Quản lý viện duyệt (BF-08 bước 1, D chốt 2026-12-18).
     */
    // [BF-08 B3] Điều kiện riêng BF-08 khi gửi duyệt: Bác sĩ không tự gửi, mức, phòng, giường...
    @Override
    public List<UnmetCondition> checkOnSubmit(ApprovalRequestView request) {
        CurrentUser user = currentUser.getObject();
        if (user.roles().contains(Role.DOCTOR) && !user.roles().contains(Role.OFFICE_STAFF)) {
            throw new PermissionDeniedException(
                    "Bác sĩ không tự gửi duyệt; Hành chính hoàn thiện rồi gửi Quản lý viện duyệt (BF-08 bước 1)");
        }
        ResidencyChangeContent change = ResidencyChangeContent.parse(request.content());
        // D yêu cầu 2026-12-19: điều kiện của hợp đồng và giường (FR-041: mức chăm sóc, giới tính, loại hình của
        // phòng…)
        // kiểm ngay khi Hành chính gửi duyệt, không đợi Quản lý viện duyệt mới chặn
        List<UnmetCondition> content = new ArrayList<>();
        contracts
                .find(change.contractId())
                .ifPresent(contract -> base(contract.id())
                        .ifPresent(base -> content.addAll(
                                rules.check(contract, base.content(), change, effectiveOn(request), request.id()))));
        for (UnmetCondition condition : serviceTypeConditions(change)) {
            if (!content.contains(condition)) content.add(condition);
        }
        addNew(content, careLevelConditions(change));
        addNew(content, careLevelReviewConditions(request));
        addNew(content, roomLevelConditions(change));
        addNew(content, bedChoiceConditions(change));
        addNew(content, supplementLevelConditions(change));
        addNew(content, roomTypeConditions(change));
        addNew(content, residenceTypeConditions(change));
        addNew(content, residenceTypeCompleteness(change));
        addNew(content, billingPeriodConditions(change));
        addNew(content, arrivalScheduleConditions(change));
        // Q-557: không còn bước xác nhận với người đại diện trước khi gửi duyệt; gia đình đồng ý bằng việc ký phụ lục
        return content;
    }

    private static void addNew(List<UnmetCondition> into, List<UnmetCondition> more) {
        more.stream().filter(condition -> !into.contains(condition)).forEach(into::add);
    }

    /** Ý kiến ghi khi phần thực chất của yêu cầu còn khác hiện tại (R18). */
    boolean outdated(ApprovalRequestView request, ResidentOpinion opinion) {
        return !opinion.contentDigest()
                .equals(ResidencyChangeDigest.of(request.content(), request.requestedEffectiveDate()));
    }

    /**
     * DBR-07: tạo phụ lục, khóa thuộc tính (FR-046); đổi giường thì giữ giường theo lịch ở 003 (FR-041). Phụ lục ở Chờ ký
     * tới khi Hành chính ghi nhận bản đã ký (FR-043d, Q-420); không còn đường tắt thay đổi nhỏ (Q-492).
     */
    // [BF-08 B4] Tạo phụ lục Chờ ký, chặn trùng bằng unique_key, giữ giường, báo gia đình
    @Override
    public void onApprove(ApprovalRequestView request, LocalDate actualEffectiveDate) {
        ResidencyChangeContent change = ResidencyChangeContent.parse(request.content());
        Contract found = contracts.find(change.contractId()).orElseThrow(NotFoundException::new);
        residencyLock.lock(found.residentId());
        Contract contract = contracts.lock(change.contractId()).orElseThrow(NotFoundException::new);
        ContractVersion base = base(contract.id()).orElseThrow();
        AddendumContent.Built built =
                AddendumContent.build(base.content(), change, new DiffPricing(actualEffectiveDate));
        long addendumId = addenda.insert(
                contract.id(),
                request.id(),
                change.changeTypes(),
                built.before(),
                built.after(),
                actualEffectiveDate,
                time.now(),
                true,
                Addendum.Status.PENDING_SIGNATURE);
        addenda.addAttributes(
                request.id(), contract.id(), contract.residentId(), change.changeTypes(), request.requesterId());
        try {
            addenda.setPending(request.id(), true);
        } catch (DuplicateKeyException e) {
            throw new ConditionNotMetException(List.of(new UnmetCondition(
                    "DUPLICATE_PENDING_ATTRIBUTE",
                    "Đã có yêu cầu khác được duyệt và đang chờ tới ngày hiệu lực với cùng nội dung thay đổi này.")));
        }
        if (change.afterUrgentTransfer()) {
            beds.getObject().urgentTransferRequestResult(change.urgentTransferAllocationId(), true);
        } else if (change.firstBed(baseType(base))) {
            // 003 mục 1.4a: bán trú sang nội trú, giữ giường bằng phân bổ Tương lai đầu tiên từ ngày hiệu lực
            beds.getObject()
                    .reserveFirstAllocation(
                            request.id(),
                            contract.residentId(),
                            change.newBedId(),
                            actualEffectiveDate,
                            ResidencyChangeRules.firstBedExpectedEnd(change),
                            ResidencyChangeRules.residencyType(change.residenceType()));
        } else if (change.has(ChangeType.BED) && change.newBedId() != null) {
            beds.getObject()
                    .reserveScheduledTransfer(
                            request.id(),
                            contract.residentId(),
                            change.newBedId(),
                            actualEffectiveDate,
                            levelCode(change));
        }
        auditLog.write(AuditLogEntry.builder()
                .action(ADDENDUM_CREATED)
                .entity(ADDENDUM_ENTITY, addendumId)
                .resident(contract.residentId())
                .after(Map.of(
                        "contractId", contract.id(),
                        "changeTypes", names(change.changeTypes()),
                        "effectiveDate", actualEffectiveDate.toString()))
                .basis(new Basis(null, request.id(), contract.id(), null))
                .build());
        // BF-08 bước 3a (Q-420, Q-422): người đại diện biết đã duyệt và còn phải ký phụ lục
        // Q-562: người nhà đến viện làm trực tiếp thì không báo, chỉ báo khi phụ lục có hiệu lực
        if (!requestedAtFacility(request.requesterId())) {
            events.publishEvent(new AddendumPendingSignatureNotice(
                    request.id(),
                    addendumId,
                    contract.residentId(),
                    names(change.changeTypes()),
                    actualEffectiveDate,
                    time.now()));
        }
    }

    /**
     * Ký phụ lục muộn (FR-043d, Q-420): giữ giường đặt lúc duyệt (chuyển theo lịch, hoặc phân bổ đầu tiên của người bán
     * trú sang nội trú) dời sang ngày hiệu lực mới, cùng logic và điều kiện như {@link #onApprove}; không đạt thì 409 liệt
     * kê điều kiện, cả lệnh rollback. Sau chuyển gấp thì không có giữ giường nên bỏ qua.
     */
    void moveReservation(ApprovalRequestView request, LocalDate newDate) {
        ResidencyChangeContent change = ResidencyChangeContent.parse(request.content());
        if (change.afterUrgentTransfer() || change.newBedId() == null) {
            return;
        }
        Contract contract = contracts.find(change.contractId()).orElseThrow(NotFoundException::new);
        boolean first = change.firstBed(baseType(base(contract.id()).orElseThrow()));
        if (!first && !change.has(ChangeType.BED)) {
            return;
        }
        BedAllocationCommandApi api = beds.getObject();
        api.cancelScheduledAllocation(
                request.id(), new com.eldercare.backend.common.Reason("Ký phụ lục muộn, dời ngày hiệu lực"));
        List<UnmetCondition> unmet = first
                ? api.checkFirstAllocationReservation(
                        contract.residentId(),
                        change.newBedId(),
                        newDate,
                        ResidencyChangeRules.firstBedExpectedEnd(change),
                        ResidencyChangeRules.residencyType(change.residenceType()))
                : api.checkScheduledReservation(contract.residentId(), change.newBedId(), newDate, levelCode(change));
        if (!unmet.isEmpty()) {
            throw new ConditionNotMetException(unmet);
        }
        if (first) {
            api.reserveFirstAllocation(
                    request.id(),
                    contract.residentId(),
                    change.newBedId(),
                    newDate,
                    ResidencyChangeRules.firstBedExpectedEnd(change),
                    ResidencyChangeRules.residencyType(change.residenceType()));
        } else {
            api.reserveScheduledTransfer(
                    request.id(), contract.residentId(), change.newBedId(), newDate, levelCode(change));
        }
    }

    /** FR-043e (Q-419): người duyệt trả về Nháp thay vì sửa nội dung. */
    @Override
    public boolean allowReturnToDraft() {
        return true;
    }

    /** FR-043e: người lập, Hành chính được báo khi yêu cầu bị trả về nháp. */
    @Override
    public void onReturnToDraft(ApprovalRequestView request, com.eldercare.backend.common.Reason reason) {
        events.publishEvent(new ResidencyChangeReturnedToDraft(
                request.id(), request.target().residentId(), requesterStaff(request), reason.value(), time.now()));
    }

    /** Hồ sơ nhân viên của người lập; người đại diện tự lập qua cổng thì không có. */
    private Long requesterStaff(ApprovalRequestView request) {
        return accounts.getObject()
                .byId(request.requesterId())
                .filter(a -> a.type() != AccountType.FAMILY_MEMBER)
                .map(a -> a.staffId())
                .orElse(null);
    }

    /**
     * Nháp chỉ người lập hoặc Hành chính hủy; Chờ duyệt do người lập, Hành chính, Quản lý viện; tài khoản người thân chỉ
     * hủy yêu cầu do chính mình lập. Đã duyệt vẫn do người duyệt (000).
     */
    @Override
    public boolean mayCancel(CurrentUser user, ApprovalRequestView request) {
        if (ApprovalStatus.DRAFT.equals(request.status())) {
            // Q-564: Bác sĩ chỉ xem nháp đổi mức để đánh giá lại, nhưng ghi được việc gia đình rút đề nghị (hủy) sau
            // khi
            // đánh giá khác mức đề nghị; gia đình (hoặc Hành chính) hủy như thường
            return mayActOnDraft(user, request)
                    || (user.type() != AccountType.FAMILY_MEMBER && user.roles().contains(Role.OFFICE_STAFF))
                    || mayDecideCareLevel(user, request);
        }
        if (request.requesterId() == user.accountId()) {
            return true;
        }
        return user.type() != AccountType.FAMILY_MEMBER
                && (user.roles().contains(Role.OFFICE_STAFF) || user.roles().contains(Role.NURSING_HOME_MANAGER));
    }

    /** FR-043g (Q-422): gửi duyệt yêu cầu liên quan tới gia đình thì người đại diện khác được báo. */
    @Override
    public void onSubmit(ApprovalRequestView submitted) {
        // Q-562: người nhà đến viện làm trực tiếp thì không báo gửi duyệt, chỉ báo khi phụ lục có hiệu lực
        if (requestedAtFacility(submitted.requesterId())) {
            return;
        }
        ResidencyChangeContent change = ResidencyChangeContent.parse(submitted.content());
        events.publishEvent(new ResidencyChangeSubmittedNotice(
                submitted.id(),
                submitted.target().residentId(),
                names(change.changeTypes()),
                submitted.requestedEffectiveDate(),
                confirmerAccount(submitted),
                time.now()));
    }

    static final Map<ChangeType, String> TYPE_LABELS = Map.of(
            ChangeType.RESIDENCE_TYPE, "Loại lưu trú",
            ChangeType.CARE_LEVEL, "Mức chăm sóc",
            ChangeType.SERVICE, "Dịch vụ",
            ChangeType.DURATION, "Ngày kết thúc",
            ChangeType.BED, "Loại phòng",
            ChangeType.ARRIVAL_SCHEDULE, "Lịch đến");

    /**
     * Thông báo gửi duyệt tới Quản lý viện nêu người cao tuổi, số hợp đồng, loại thay đổi, ngày hiệu lực mong muốn (chủ dự
     * án yêu cầu 2026-11-21: người duyệt biết yêu cầu của cụ nào, hợp đồng nào). Không nêu giá trị mới, giá.
     */
    @Override
    public Optional<String> submittedNoticeSummary(ApprovalRequestView submitted) {
        ResidencyChangeContent change = ResidencyChangeContent.parse(submitted.content());
        String name =
                residents.getObject().identity(submitted.target().residentId()).fullName();
        String number = contracts
                .find(change.contractId())
                .map(Contract::contractNumber)
                .orElse(null);
        String types =
                change.changeTypes().stream().sorted().map(TYPE_LABELS::get).collect(Collectors.joining(", "));
        return Optional.of("Điều chỉnh hợp đồng " + (number == null ? "" : number + " ") + "của " + name + ": "
                + types + "; ngày hiệu lực mong muốn "
                + "%02d/%02d/%d"
                        .formatted(
                                submitted.requestedEffectiveDate().getDayOfMonth(),
                                submitted.requestedEffectiveDate().getMonthValue(),
                                submitted.requestedEffectiveDate().getYear())
                + ".");
    }

    /** Báo người đại diện kết quả (FR-043g); Từ chối, Hủy báo cả người lập, Hành chính (Q-568). */
    void outcome(ApprovalRequestView request, ResidencyChangeOutcomeNotice.Outcome outcome) {
        events.publishEvent(new ResidencyChangeOutcomeNotice(
                request.id(),
                request.target().residentId(),
                outcome,
                names(ResidencyChangeContent.parse(request.content()).changeTypes()),
                requesterStaff(request),
                outcome == ResidencyChangeOutcomeNotice.Outcome.REJECTED ? request.decisionComment() : null,
                time.now()));
    }

    /** Người đại diện tự gửi qua cổng thì không báo lại chính họ khi gửi duyệt (Q-557: không còn bước xác nhận). */
    private Long confirmerAccount(ApprovalRequestView request) {
        return accounts.getObject()
                .byId(request.requesterId())
                .filter(a -> a.type() == AccountType.FAMILY_MEMBER)
                .map(a -> a.accountId())
                .orElse(null);
    }

    /** FR-043d (Q-420): phụ lục còn Chờ ký thì chưa áp dụng; yêu cầu giữ Đã duyệt, không Áp dụng không thành. */
    // [BF-08 B6] Phụ lục còn Chờ ký thì chưa áp dụng
    @Override
    public boolean readyToApply(ApprovalRequestView request) {
        return addenda.findByRequest(request.id())
                .map(addendum -> addendum.status() != Addendum.Status.PENDING_SIGNATURE)
                .orElse(true);
    }

    /**
     * FR-045: hợp đồng gốc còn Hiệu lực, người cao tuổi chưa ở trạng thái cuối, ngày kết thúc mới không chồng hợp đồng khác (Q-569). Không thỏa thì
     * yêu cầu chuyển Áp dụng không thành ngay sau hàm này, cùng transaction, nên đóng phụ lục tại đây (phụ lục Không áp dụng,
     * thuộc tính được nhả); module không nghe {@code RequestApplyFailed} được (M13ArchTest).
     */
    // [BF-08 B6] Điều kiện còn đúng không; hỏng → Áp dụng không thành
    @Override
    public List<UnmetCondition> checkApplyConditions(ApprovalRequestView request) {
        List<UnmetCondition> unmet = applyConditions(request);
        if (!unmet.isEmpty()) {
            long residentId = request.target().residentId();
            residencyLock.lock(residentId);
            closing.close(request.id(), residentId, new Basis(null, request.id(), null, null));
            withdrawn(request);
            outcome(request, ResidencyChangeOutcomeNotice.Outcome.APPLY_FAILED);
        }
        return unmet;
    }

    private List<UnmetCondition> applyConditions(ApprovalRequestView request) {
        ResidencyChangeContent change = ResidencyChangeContent.parse(request.content());
        Contract contract = contracts.find(change.contractId()).orElse(null);
        if (contract == null) {
            return List.of(new UnmetCondition("CONTRACT_NOT_ACTIVE", "Không còn hợp đồng gốc"));
        }
        Optional<Addendum> addendum = addenda.findByRequest(request.id());
        if (addendum.isEmpty() || addendum.get().status() != Addendum.Status.PENDING_EFFECTIVE) {
            return List.of(new UnmetCondition("ADDENDUM_NOT_PENDING", "Phụ lục của yêu cầu không ở Chờ hiệu lực"));
        }
        Optional<ContractVersion> base = base(change.contractId());
        if (base.isEmpty()) {
            return List.of(new UnmetCondition("CONTRACT_NOT_ACTIVE", "Hợp đồng chưa có nội dung đã ký"));
        }
        return rules.checkApply(contract, change);
    }

    // [BF-08 B6] Thêm phiên bản hợp đồng mới, đổi mức, chuyển giường, đổi ngày kết thúc
    @Override
    public ResultRef apply(ApprovalRequestView request, LocalDate effective) {
        ResidencyChangeContent change = ResidencyChangeContent.parse(request.content());
        Contract found = contracts.find(change.contractId()).orElseThrow(NotFoundException::new);
        residencyLock.lock(found.residentId());
        Contract contract = contracts.lock(change.contractId()).orElseThrow(NotFoundException::new);
        Addendum addendum = addenda.lockByRequest(request.id()).orElseThrow();
        ContractVersion base = base(contract.id()).orElseThrow();
        AddendumContent.Built built = AddendumContent.build(base.content(), change, new AppliedPricing(effective));
        recomputeDeposit(built.content(), change, effective);
        long versionId = contracts.appendVersion(
                contract.id(), base.sequenceNo() + 1, effective, built.content(), addendum.id());
        if (change.has(ChangeType.CARE_LEVEL)) {
            careLevels.applyChange(contract.residentId(), change.careLevel(), effective, request.id());
        }
        // Chuyển giường trước rồi mới dời ngày dự kiến kết thúc, để ngày mới nằm ở phân bổ của giường mới (kiểm thử
        // BF-08
        // 2026-12-14: làm ngược lại thì ngày mới ghi vào phân bổ cũ sắp đóng, phân bổ mới giữ ngày cũ)
        if ((change.has(ChangeType.BED) || change.firstBed(baseType(base)))
                && change.newBedId() != null
                && !change.afterUrgentTransfer()) {
            // Mốc dự kiến là 00:00 ngày hiệu lực; 003 ghi thời điểm thực hiện và dấu trễ (003 FR-016a)
            beds.getObject()
                    .applyScheduledTransfer(
                            request.id(),
                            effective.atStartOfDay(BusinessTime.ZONE).toInstant());
        }
        LocalDate newEnd = built.content().hasNonNull("endDate")
                ? LocalDate.parse(built.content().get("endDate").asString())
                : null;
        if (newEnd != null && !newEnd.equals(contract.currentEndDate())) {
            boolean extended = contract.currentEndDate() == null || newEnd.isAfter(contract.currentEndDate());
            contracts.setCurrentEndDate(contract.id(), newEnd, extended ? null : contract.overdueSince());
            beds.getObject()
                    .extendExpectedEnd(
                            contract.residentId(),
                            newEnd.plusDays(1).atStartOfDay(BusinessTime.ZONE).toInstant());
        }
        BigDecimal before = deposit(base.content());
        BigDecimal after = deposit(built.content());
        if (before.compareTo(after) != 0) {
            events.publishEvent(new DepositAmountChanged(contract.id(), after));
        }
        addenda.markApplied(addendum.id(), versionId);
        addenda.setPending(request.id(), false);
        auditLog.write(AuditLogEntry.builder()
                .action(ADDENDUM_APPLIED)
                .entity(ADDENDUM_ENTITY, addendum.id())
                .resident(contract.residentId())
                .before(Map.of("status", Addendum.Status.PENDING_EFFECTIVE.name()))
                .after(Map.of("status", Addendum.Status.APPLIED.name(), "contentVersionId", versionId))
                .basis(new Basis(null, request.id(), contract.id(), null))
                .build());
        events.publishEvent(new AddendumApplied(
                addendum.id(), contract.id(), contract.residentId(), names(change.changeTypes()), effective));
        events.publishEvent(new AddendumAppliedNotice(
                addendum.id(), contract.residentId(), names(change.changeTypes()), effective, time.now()));
        if (names(change.changeTypes()).contains("RESIDENCE_TYPE")) {
            // Q-529: sang bán trú thì kết thúc phân bổ giường (không có phân bổ thì 003 bỏ qua)
            if (change.residenceType() == ResidenceType.DAY_CARE) {
                beds.getObject()
                        .releaseForDayCare(
                                contract.residentId(), time.now(), new Basis(null, request.id(), contract.id(), null));
            }
            beds.getObject().residenceTypeChanged(contract.residentId());
            events.publishEvent(new ResidenceTypeChanged(contract.residentId()));
        }
        return new ResultRef(ADDENDUM_ENTITY, String.valueOf(addendum.id()));
    }

    /** 003 FR-030: Hành chính lập yêu cầu sau chuyển gấp thì 003 gỡ dấu chờ lập yêu cầu, ngừng nhắc (cùng transaction lập). */
    void created(ResidencyChangeContent change, long requestId) {
        if (change.afterUrgentTransfer()) {
            beds.getObject().requestCreatedAfterUrgentTransfer(change.urgentTransferAllocationId(), requestId);
        }
    }

    /**
     * 003 FR-030 (chủ dự án chốt 2026-11-12): yêu cầu sau chuyển gấp bị hủy hoặc Áp dụng không thành, và không còn yêu cầu
     * khác (Nháp, Chờ duyệt, Đã duyệt, Đã áp dụng) tham chiếu cùng lần chuyển: 003 đặt lại dấu chờ lập yêu cầu và mốc nhắc.
     */
    void withdrawn(ApprovalRequestView request) {
        Long allocation = ResidencyChangeContent.parse(request.content()).urgentTransferAllocationId();
        if (allocation == null) {
            return;
        }
        boolean another = addenda.requestsOf(request.target().residentId()).stream()
                .filter(id -> id != request.id())
                .map(id -> approvals.getObject().find(id))
                .flatMap(Optional::stream)
                .filter(other -> TYPE.equals(other.type()) && LIVE.contains(other.status()))
                .anyMatch(other -> allocation.equals(
                        ResidencyChangeContent.parse(other.content()).urgentTransferAllocationId()));
        if (!another) {
            beds.getObject().urgentTransferRequestWithdrawn(allocation);
        }
    }

    private static final Set<String> LIVE = Set.of(
            ApprovalStatus.DRAFT, ApprovalStatus.PENDING_APPROVAL, ApprovalStatus.APPROVED, ApprovalStatus.APPLIED);

    /** 003 FR-030: yêu cầu sau chuyển gấp bị từ chối thì phân bổ mang dấu chờ chuyển về phòng cùng giá. */
    void rejected(ApprovalRequestView request) {
        ResidencyChangeContent change = ResidencyChangeContent.parse(request.content());
        if (change.afterUrgentTransfer()) {
            beds.getObject().urgentTransferRequestResult(change.urgentTransferAllocationId(), false);
        }
    }

    /** DUOC_THAY_THE khi lần đánh giá được xác nhận (FR-036a của 001), chỉ hệ thống chuyển. */
    @Override
    public ExtendedTransitions extendedTransitions() {
        return new ExtendedTransitions(Map.of(
                SUPERSEDE,
                new ExtendedTransitions.Transition(
                        Set.of(ApprovalStatus.DRAFT, ApprovalStatus.PENDING_APPROVAL, ApprovalStatus.APPROVED),
                        SUPERSEDED)));
    }

    // ---- Chi tiết -------------------------------------------------------------------------------------------------

    private static ResidenceType baseType(ContractVersion base) {
        return ResidenceType.valueOf(base.content().get("residenceType").asString());
    }

    Optional<ContractVersion> base(long contractId) {
        return contracts.latestVersion(contractId);
    }

    /**
     * Q-479 (FR-030): phụ lục đổi phí cố định thì khoản cần đặt cọc tính lại trên nội dung mới (CFG-M02-19 tháng × phí cố
     * định một tháng). Giữ nguyên khi phụ lục tự nêu khoản cọc, hợp đồng ghi không yêu cầu cọc trước Q-479, hoặc chưa tính
     * được (thiếu đơn giá).
     */
    private void recomputeDeposit(ObjectNode content, ResidencyChangeContent change, LocalDate effective) {
        if (change.changesDeposit() || content.path("noDepositRequired").asBoolean(false)) {
            return;
        }
        BigDecimal amount = DepositAmount.ofSnapshot(
                content,
                parameters.read(ParameterCode.CFG_M02_19).asInt(),
                serviceId -> contracts.serviceKind(serviceId).orElseThrow(),
                serviceId -> prices.unitPriceAt(serviceId, effective, false).map(UnitPriceView::unitPrice));
        if (amount != null) {
            content.put("depositAmount", amount);
        }
    }

    /** Ngày hiệu lực thực tế nếu duyệt hôm nay: ngày mong muốn, hoặc hôm nay khi ngày mong muốn đã qua (FR-037). */
    LocalDate effectiveOn(ApprovalRequestView request) {
        LocalDate today = time.today();
        return request.requestedEffectiveDate().isAfter(today) ? request.requestedEffectiveDate() : today;
    }

    static BigDecimal deposit(JsonNode content) {
        if (content.path("noDepositRequired").asBoolean(false) || !content.hasNonNull("depositAmount")) {
            return BigDecimal.ZERO;
        }
        return content.get("depositAmount").decimalValue();
    }

    static Set<String> names(Set<ChangeType> types) {
        return types.stream().map(ChangeType::name).collect(Collectors.toCollection(java.util.TreeSet::new));
    }

    static Set<ChangeType> typesOf(Set<String> names) {
        Set<ChangeType> types = EnumSet.noneOf(ChangeType.class);
        names.forEach(name -> types.add(ChangeType.valueOf(name)));
        return types;
    }

    /** Tra cứu chỉ đọc cho bản diff lúc duyệt: không đánh dấu phiên bản đơn giá đã tham chiếu. */
    private class DiffPricing implements AddendumContent.Pricing {

        private final LocalDate date;

        DiffPricing(LocalDate date) {
            this.date = date;
        }

        @Override
        public Optional<Long> careServiceOf(CareLevel level) {
            return prices.careServiceOf(level).map(ServiceView::id);
        }

        @Override
        public Optional<BigDecimal> unitPrice(long serviceId) {
            return prices.unitPriceAt(serviceId, date, false).map(UnitPriceView::unitPrice);
        }

        @Override
        public Optional<Long> roomTypeOfBed(long bedId) {
            return structure.getObject().roomTypeOfBed(bedId).map(RoomTypeRef::id);
        }

        @Override
        public boolean isCareService(long serviceId) {
            return contracts
                    .serviceKind(serviceId)
                    .map(k -> "CARE".equals(k.type()))
                    .orElse(false);
        }

        @Override
        public Optional<String> serviceType(long serviceId) {
            return prices.service(serviceId).map(v -> v.type().name());
        }

        @Override
        public Optional<Long> fixedFeeServiceOf(String residenceType, Long roomTypeId, String billingPeriod) {
            if (billingPeriod == null) {
                return Optional.empty();
            }
            if ("DAY_CARE".equals(residenceType)) {
                return prices.activeServicesOf(ServiceType.DAY_CARE_SESSION).stream()
                        .filter(v -> v.billingPeriod() != null
                                && v.billingPeriod().name().equals(billingPeriod))
                        .map(ServiceView::id)
                        .findFirst();
            }
            return roomTypeId == null
                    ? Optional.empty()
                    : prices.residencyFeeServiceOf(roomTypeId, BillingPeriod.valueOf(billingPeriod))
                            .map(ServiceView::id);
        }
    }

    /** Tra cứu lúc áp dụng: đơn giá ghi vào phiên bản đánh dấu phiên bản giá đã tham chiếu (BR-M11-02, FR-036). */
    private class AppliedPricing extends DiffPricing {

        private final LocalDate date;

        AppliedPricing(LocalDate date) {
            super(date);
            this.date = date;
        }

        @Override
        public Optional<BigDecimal> unitPrice(long serviceId) {
            return prices.unitPriceAt(serviceId, date, true).map(UnitPriceView::unitPrice);
        }
    }
}
