package com.eldercare.backend.admission.internal.application.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.admission.api.dto.ConditionStatus;
import com.eldercare.backend.admission.api.dto.ConditionView;
import com.eldercare.backend.admission.api.dto.ContractStatus;
import com.eldercare.backend.admission.api.dto.ContractView;
import com.eldercare.backend.admission.api.dto.DepositStatus;
import com.eldercare.backend.admission.api.spi.DepositStatusPort;
import com.eldercare.backend.admission.internal.application.domain.AdmissionApplication;
import com.eldercare.backend.admission.internal.application.persistence.AdmissionApplicationStore;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 T117 (FR-075): "Việc của tôi" của luồng BF-01. Mỗi lượt Đang tiếp nhận, Chờ giường được xét theo danh sách điều kiện
 * tiếp nhận (cùng nguồn với lệnh Hoàn tất tiếp nhận); mỗi bước chưa đạt chỉ vào danh sách của người có quyền làm bước đó,
 * cùng khóa quyền với màn Hồ sơ tiếp nhận. Đọc điều kiện bằng {@code admissionConditions} (không gắn quyền) vì Bác sĩ không
 * xem được lượt đăng ký nhưng có bước đánh giá đầu vào; khi đó đối tượng là người cao tuổi. Chỉ đọc.
 */
@Component
class AdmissionWorkItems implements WorkItemSource {

    private static final String RESIDENT_ENTITY = "M01.RESIDENT";
    private static final PermissionKey VIEW_APPLICATION =
            new PermissionKey(Function.ADMISSION_CONTRACT_DEPOSIT, Operation.VIEW);
    private static final PermissionKey WRITE_CONTRACT =
            new PermissionKey(Function.ADMISSION_CONTRACT_DEPOSIT, Operation.CREATE);
    private static final PermissionKey UPDATE_CONTRACT =
            new PermissionKey(Function.ADMISSION_CONTRACT_DEPOSIT, Operation.UPDATE);
    private static final PermissionKey CONTACTS =
            new PermissionKey(Function.FAMILY_MEMBER_PERMISSION, Operation.CREATE);
    private static final PermissionKey ASSESS = new PermissionKey(Function.ASSESSMENT_CARE_LEVEL, Operation.CREATE);
    private static final PermissionKey CONFIRM_ASSESSMENT =
            new PermissionKey(Function.ASSESSMENT_CARE_LEVEL, Operation.APPROVE);
    private static final PermissionKey BED = new PermissionKey(Function.BED_ALLOCATION, Operation.CREATE);
    private static final PermissionKey DEPOSIT = new PermissionKey(Function.BALANCE_LEDGER, Operation.CREATE);
    private static final Set<PermissionKey> RELEVANT =
            Set.of(WRITE_CONTRACT, UPDATE_CONTRACT, CONTACTS, ASSESS, CONFIRM_ASSESSMENT, BED, DEPOSIT);

    private final AdmissionApplicationStore store;
    private final AdmissionConditionService conditions;
    private final AdmissionContractConditions contracts;
    private final ObjectProvider<DepositStatusPort> deposits;
    private final ResidentApi residents;
    private final PermissionApi permissions;
    private final ObjectProvider<CurrentUser> currentUser;

    AdmissionWorkItems(
            AdmissionApplicationStore store,
            AdmissionConditionService conditions,
            AdmissionContractConditions contracts,
            ObjectProvider<DepositStatusPort> deposits,
            ResidentApi residents,
            PermissionApi permissions,
            ObjectProvider<CurrentUser> currentUser) {
        this.store = store;
        this.conditions = conditions;
        this.contracts = contracts;
        this.deposits = deposits;
        this.residents = residents;
        this.permissions = permissions;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        if (user.type() != AccountType.STAFF
                || permissions.permissions(user).stream().noneMatch(RELEVANT::contains)) {
            return List.of();
        }
        var result = new ArrayList<WorkItem>();
        for (AdmissionApplication application : store.listOpen()) {
            itemOf(user, application).ifPresent(result::add);
        }
        return result;
    }

    private Optional<WorkItem> itemOf(CurrentUser user, AdmissionApplication application) {
        long residentId = application.residentId();
        Target onApplication = AdmissionApplicationService.target(application.id(), residentId);
        Target onResident = new Target(RESIDENT_ENTITY, String.valueOf(residentId), residentId, null);
        List<ConditionView> lines = conditions.admissionConditions(residentId).conditions();
        var steps = new ArrayList<WorkStep>();
        if (unmet(lines, "ADM_F_CONTACTS", "M10") && can(user, CONTACTS, onResident)) steps.add(WorkStep.CONTACTS);
        // Luật vai trò như lệnh thật: Hành chính không lập đánh giá (Q-412, SelfReportedHealth.isOfficeOnly); lệnh hợp
        // đồng,
        // Hoàn tất tiếp nhận chỉ Hành chính (ContractService.requireOffice, ResidentStatusService.COMMAND_ROLES)
        boolean office = user.roles().contains(Role.OFFICE_STAFF);
        boolean assessor = user.roles().contains(Role.DOCTOR) || user.roles().contains(Role.NURSING_STAFF);
        if (unmet(lines, "ADM_A_ASSESSMENT", "M01")
                && assessor
                && (can(user, ASSESS, onResident) || can(user, CONFIRM_ASSESSMENT, onResident)))
            steps.add(WorkStep.ASSESSMENT);
        if (unmet(lines, "ADM_D_BED", "M03") && can(user, BED, onResident)) steps.add(WorkStep.BED);
        // Hợp đồng Hiệu lực chưa tới ngày bắt đầu: (b) chưa đạt nhưng không còn gì để lập, sửa (hợp đồng đã ký bị
        // khóa),
        // chỉ chờ tới ngày rồi Hoàn tất tiếp nhận nên không hiện việc hợp đồng (kiểm thử BF-01 2026-12-10)
        boolean contractMissing = unmet(lines, "ADM_B_CONTRACT", null)
                && contracts.activeContract(residentId).isEmpty();
        if ((contractMissing || unmet(lines, "ADM_E_CONTRACT_LEVEL", null))
                && office
                && (can(user, WRITE_CONTRACT, onApplication) || can(user, UPDATE_CONTRACT, onApplication)))
            steps.add(WorkStep.CONTRACT);
        // Sổ cọc mở khi hợp đồng Hiệu lực (Q-482); điều kiện (c) chỉ xét hợp đồng Hiệu lực nên đọc trạng thái đặt cọc
        // của
        // chính hợp đồng đang mở
        if (depositOutstanding(residentId) && can(user, DEPOSIT, onResident)) steps.add(WorkStep.DEPOSIT);
        if (lines.stream().noneMatch(l -> l.status() == ConditionStatus.NOT_MET)
                && office
                && can(user, WRITE_CONTRACT, onResident)) steps.add(WorkStep.COMPLETE_ADMISSION);
        if (steps.isEmpty()) return Optional.empty();
        boolean seesApplication = can(user, VIEW_APPLICATION, onApplication);
        IdentityView identity = residents.identity(residentId);
        return Optional.of(new WorkItem(
                WorkFlow.ADMISSION,
                seesApplication
                        ? new WorkSubject(WorkSubjectType.ADMISSION_APPLICATION, application.id())
                        : new WorkSubject(WorkSubjectType.RESIDENT, residentId),
                residentId,
                identity.fullName() + " · " + identity.profileCode(),
                List.copyOf(steps),
                application.createdAt()));
    }

    /** Dòng chưa đạt của (a), (d), (f) mang mã của module sở hữu, nên tìm theo mã hoặc theo module của dòng. */
    private static boolean unmet(List<ConditionView> lines, String code, String module) {
        return lines.stream()
                .anyMatch(l -> l.status() == ConditionStatus.NOT_MET
                        && (code.equals(l.code()) || (module != null && module.equals(l.module()))));
    }

    private boolean depositOutstanding(long residentId) {
        DepositStatusPort port = deposits.getIfAvailable();
        Optional<ContractView> contract =
                contracts.latestContract(residentId).filter(c -> c.status() == ContractStatus.ACTIVE);
        // Q-484: còn thiếu cọc hoặc tiền ứng trước tháng đầu thì Kế toán còn việc thu tiền ban đầu
        return port != null
                && contract.isPresent()
                && (port.status(contract.get().id()).status() == DepositStatus.NOT_SATISFIED
                        || contracts
                                .advanceShortfall(residentId, contract.get().id())
                                .isPresent());
    }

    private boolean can(CurrentUser user, PermissionKey key, Target target) {
        return permissions.hasPermission(user, key, target).allowed();
    }
}
