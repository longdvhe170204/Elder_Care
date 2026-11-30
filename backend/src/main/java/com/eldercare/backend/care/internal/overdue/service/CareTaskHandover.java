package com.eldercare.backend.care.internal.overdue.service;

import com.eldercare.backend.care.api.ShiftTaskApi;
import com.eldercare.backend.care.api.dto.*;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.care.internal.status.persistence.CareLockStore;
import com.eldercare.backend.care.internal.task.persistence.CareTaskStore;
import com.eldercare.backend.care.internal.task.service.CareTaskNotices;
import com.eldercare.backend.care.internal.task.service.CareTaskService;
import com.eldercare.backend.care.internal.task.service.SharedCareTasks;
import com.eldercare.backend.common.data.ReminderMarkers;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

/** T045: callback đồng bộ của lệnh008, không tự tạo ca hoặc mục bàn giao. */
@Service
@org.springframework.context.annotation.Fallback
public class CareTaskHandover implements ShiftTaskApi {
    private final CareTaskStore tasks;
    private final CareTaskService commands;
    private final ReminderMarkers markers;
    private final CareTaskNotices notices;
    private final CareLockStore locks;
    private final CareCatalogStore catalogs;
    private final SharedCareTasks shared;

    public CareTaskHandover(
            CareTaskStore tasks,
            CareTaskService commands,
            ReminderMarkers markers,
            CareTaskNotices notices,
            CareLockStore locks,
            CareCatalogStore catalogs,
            SharedCareTasks shared) {
        this.tasks = tasks;
        this.commands = commands;
        this.markers = markers;
        this.notices = notices;
        this.locks = locks;
        this.catalogs = catalogs;
        this.shared = shared;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public HandoverTransferResult onHandoverConfirmed(
            long handoverId, long previousShiftId, Long nextShiftId, Set<Long> taskIds, Instant at) {
        // Q-476: callback cũ không còn chuyển hoặc tự đóng công việc.
        return new HandoverTransferResult(List.of(), List.of());
    }

    // T056: tác động kèm lệnh của 008, 015 (MANDATORY), không tự tạo công việc.
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void onAbsence(long staffId, long shiftId) {
        shared.shareInShifts(staffId, List.of(shiftId), "SHARED_ON_ABSENCE");
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void onApprovedLeave(long staffId, Set<Long> ids) {
        shared.shareInShifts(staffId, ids, "SHARED_ON_LEAVE");
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void onResignation(long staffId, Instant at) {
        shared.shareFrom(staffId, at);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void onAssignmentChanged(long residentId, long shiftId) {
        shared.reassignResident(residentId, shiftId);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void onAssignmentEnded(long assignmentId, long shiftId) {
        shared.reassignShift(shiftId);
    }
}
