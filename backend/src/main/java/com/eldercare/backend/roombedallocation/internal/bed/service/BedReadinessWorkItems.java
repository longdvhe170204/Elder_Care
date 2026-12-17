package com.eldercare.backend.roombedallocation.internal.bed.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.roombedallocation.internal.bed.domain.BedDetails;
import com.eldercare.backend.roombedallocation.internal.bed.persistence.BedReadinessStore;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * 000 FR-073 (BF-05, BR-M03-09; kiểm thử 2026-12-15): giường Chờ sẵn sàng vào "Việc của tôi" của Trưởng tầng được giao và
 * Người phụ trách ca của tầng, người xác nhận sẵn sàng (003 FR-044). Chỉ đọc.
 */
@Component
class BedReadinessWorkItems implements WorkItemSource {

    private final BedReadinessService readiness;
    private final BedReadinessStore store;
    private final ObjectProvider<CurrentUser> currentUser;

    BedReadinessWorkItems(
            BedReadinessService readiness, BedReadinessStore store, ObjectProvider<CurrentUser> currentUser) {
        this.readiness = readiness;
        this.store = store;
        this.currentUser = currentUser;
    }

    // Không mở giao dịch bao ngoài: awaitingReadyBeds() ném PermissionDeniedException trong giao dịch của nó (như
    // FeedbackWorkItems)
    @Override
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        if (user.type() != AccountType.STAFF
                || !(user.roles().contains(Role.FLOOR_MANAGER) || user.roles().contains(Role.NURSING_STAFF)))
            return List.of();
        List<BedDetails> beds;
        try {
            beds = readiness.awaitingReadyBeds(null);
        } catch (PermissionDeniedException e) {
            return List.of();
        }
        if (beds.isEmpty()) return List.of();
        var since = store.awaitingSince();
        var result = new ArrayList<WorkItem>();
        for (BedDetails bed : beds) {
            // Vừa được xác nhận giữa hai lần đọc
            if (!since.containsKey(bed.id())) continue;
            result.add(new WorkItem(
                    WorkFlow.BED_READINESS,
                    new WorkSubject(WorkSubjectType.BED, bed.id()),
                    null,
                    "Giường " + bed.code() + " · " + bed.location().roomName() + " · "
                            + bed.location().floorName(),
                    List.of(WorkStep.CONFIRM_BED_READY),
                    since.get(bed.id())));
        }
        return result;
    }
}
