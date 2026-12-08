package com.eldercare.backend.medication.internal.reconciliation.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.medication.internal.prescription.service.PrescriptionService;
import com.eldercare.backend.medication.internal.reconciliation.domain.MedicationReconciliation;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationStatus;
import com.eldercare.backend.medication.internal.reconciliation.persistence.MedicationReconciliationRepository;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Q-507 (000 FR-075b, BF-07): phiếu đối chiếu thuốc Chờ xác nhận là việc của Bác sĩ xem được người cao tuổi đó; phiếu bị
 * trả lại về Mở là việc của người đã gửi. Chỉ đọc, không thêm thông báo.
 */
@Component
class ReconciliationWorkItems implements WorkItemSource {

    private static final PermissionKey VIEW = new PermissionKey(Function.MEDICATION_RECONCILIATION, Operation.VIEW);

    private final MedicationReconciliationRepository tickets;
    private final PermissionApi permissions;
    private final ResidentApi residents;
    private final ObjectProvider<CurrentUser> currentUser;

    ReconciliationWorkItems(
            MedicationReconciliationRepository tickets,
            PermissionApi permissions,
            ResidentApi residents,
            ObjectProvider<CurrentUser> currentUser) {
        this.tickets = tickets;
        this.permissions = permissions;
        this.residents = residents;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        boolean doctor = user.roles().contains(Role.DOCTOR);
        var result = new ArrayList<WorkItem>();
        for (MedicationReconciliation t :
                tickets.findByStatusIn(List.of(ReconciliationStatus.PENDING_CONFIRMATION, ReconciliationStatus.OPEN))) {
            WorkStep step = stepOf(t, doctor, user.accountId());
            if (step == null || !visible(user, t.getResidentId())) continue;
            IdentityView identity = residents.identity(t.getResidentId());
            result.add(new WorkItem(
                    WorkFlow.MEDICATION_RECONCILIATION,
                    new WorkSubject(WorkSubjectType.MEDICATION_RECONCILIATION, t.getId()),
                    t.getResidentId(),
                    identity.fullName() + " · " + identity.profileCode(),
                    List.of(step),
                    t.getSubmittedAt()));
        }
        return result;
    }

    private static WorkStep stepOf(MedicationReconciliation t, boolean doctor, long accountId) {
        if (t.getStatus() == ReconciliationStatus.PENDING_CONFIRMATION) {
            return doctor ? WorkStep.CONFIRM_RECONCILIATION : null;
        }
        // Mở sau Trả lại: còn lý do trả lại và người dùng là người đã gửi (submit xóa lý do khi gửi lại)
        boolean returned = t.getReturnReason() != null && t.getSubmittedById() != null;
        return returned && Objects.equals(t.getSubmittedById(), accountId) ? WorkStep.REVISE_RECONCILIATION : null;
    }

    private boolean visible(CurrentUser user, long residentId) {
        return permissions
                .hasPermission(user, VIEW, PrescriptionService.target(residentId))
                .allowed();
    }
}
