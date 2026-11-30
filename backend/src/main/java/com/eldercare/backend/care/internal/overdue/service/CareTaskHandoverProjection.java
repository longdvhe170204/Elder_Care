package com.eldercare.backend.care.internal.overdue.service;

import com.eldercare.backend.administration.account.api.spi.BedAllocationApi;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.shared.api.StatusHistoryApi;
import com.eldercare.backend.administration.shared.api.dto.HistoryEntry;
import com.eldercare.backend.administration.shared.api.dto.HistoryKind;
import com.eldercare.backend.care.api.TaskHandoverApi;
import com.eldercare.backend.care.api.dto.TaskHandoverView;
import com.eldercare.backend.care.api.dto.TaskStatus;
import com.eldercare.backend.care.internal.catalog.domain.CareCatalogKinds;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.care.internal.task.domain.CareTask;
import com.eldercare.backend.care.internal.task.domain.CareTaskHandling;
import com.eldercare.backend.care.internal.task.service.CareTaskService;
import com.eldercare.backend.care.internal.task.service.CareTaskValidator;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

/** Chữ ký tương thích008 được giữ nguyên, projection đầy đủ do HandoverTaskApi cung cấp. */
@Service
@org.springframework.context.annotation.Fallback
public class CareTaskHandoverProjection implements TaskHandoverApi {
    private static final Set<TaskStatus> OPEN = Set.of(TaskStatus.NOT_YET_DUE, TaskStatus.DUE, TaskStatus.OVERDUE);
    private final CareHandoverQueries queries;
    private final com.eldercare.backend.care.internal.task.persistence.CareTaskStore tasks;
    private final BedAllocationApi beds;
    private final CareTaskService commands;
    private final CareCatalogStore catalogs;
    private final StatusHistoryApi history;
    private final AuditLogApi audit;
    private final BusinessTime time;

    public CareTaskHandoverProjection(
            CareHandoverQueries queries,
            com.eldercare.backend.care.internal.task.persistence.CareTaskStore tasks,
            BedAllocationApi beds,
            CareTaskService commands,
            CareCatalogStore catalogs,
            StatusHistoryApi history,
            AuditLogApi audit,
            BusinessTime time) {
        this.queries = queries;
        this.tasks = tasks;
        this.beds = beds;
        this.commands = commands;
        this.catalogs = catalogs;
        this.history = history;
        this.audit = audit;
        this.time = time;
    }

    private TaskHandoverView row(long id) {
        var t = tasks.get(id, false);
        Long room = t.residentId() == null
                ? ("ROOM".equals(t.locationType()) ? t.locationId() : null)
                : beds.openAt(t.residentId(), t.plannedAt())
                        .map(b -> b.roomId())
                        .orElse(null);
        return new TaskHandoverView(
                t.id(),
                t.residentId(),
                room,
                t.data().taskTypeName(),
                t.plannedAt(),
                t.status().name(),
                t.importance().name(),
                t.locationType(),
                t.locationId(),
                t.floorAreaId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskHandoverView> unclosed(long floor, long shiftId) {
        return queries.rows(floor, shiftId).stream().map(t -> row(t.id())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, TaskHandoverView> currentStatus(Collection<Long> ids) {
        var result = new LinkedHashMap<Long, TaskHandoverView>();
        for (long id : new TreeSet<>(ids)) result.put(id, row(id));
        return Map.copyOf(result);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordedInHandover(long handoverId, Collection<Long> ids) {
        queries.recordedInHandover(handoverId, ids);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> openOf(long shiftId, long staffId) {
        return tasks.openOfPerformerInShift(shiftId, staffId).stream()
                .map(CareTask::id)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> takeoverProblems(Collection<Long> ids, long toStaffId, Set<Role> toRoles) {
        var problems = new ArrayList<String>();
        for (long id : new TreeSet<>(ids)) {
            var t = tasks.get(id, false);
            if (!OPEN.contains(t.status())) continue;
            String name = t.data().taskTypeName();
            if (toRoles.stream().noneMatch(role -> CareTaskValidator.roleMatches(t.performerRole(), role))) {
                problems.add("Vai trò không phù hợp công việc " + name);
                continue;
            }
            var certificates = catalogs.list(CareCatalogKinds.TASK_TYPES).stream()
                    .filter(c -> c.id() == t.taskTypeId())
                    .findFirst()
                    .map(c -> c.attributes().certificates())
                    .orElse(Set.of());
            if (!commands.staff().qualified(toStaffId, certificates, time.today()))
                problems.add("Chưa đủ chứng chỉ hiện hành cho công việc " + name);
        }
        return List.copyOf(problems);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void transfer(Collection<Long> ids, long fromStaffId, long toStaffId) {
        transfer(ids, fromStaffId, toStaffId, null);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void transfer(Collection<Long> ids, long fromStaffId, long toStaffId, long receivingShiftId) {
        transfer(ids, fromStaffId, toStaffId, Long.valueOf(receivingShiftId));
    }

    private void transfer(Collection<Long> ids, long fromStaffId, long toStaffId, Long receivingShiftId) {
        for (long id : new TreeSet<>(ids)) {
            var before = tasks.get(id, true);
            if (!OPEN.contains(before.status())) continue;
            if (!Objects.equals(before.performerId(), fromStaffId))
                throw new com.eldercare.backend.common.error.ConditionNotMetException(
                        List.of(new com.eldercare.backend.common.error.UnmetCondition(
                                "Q-476", "Công việc đã đổi người phụ trách; lập lại đơn bàn giao")));
            var after = receivingShiftId != null && before.shiftId() != receivingShiftId
                    ? tasks.carry(before, receivingShiftId, toStaffId, "FROM_PREVIOUS_SHIFT")
                    : tasks.claim(before, toStaffId);
            history.add(
                    CareTaskService.HISTORY,
                    id,
                    new HistoryEntry<>(
                            HistoryKind.POINT,
                            before.status().name(),
                            after.status().name(),
                            null,
                            time.now(),
                            "HANDED_OVER",
                            null,
                            false,
                            null,
                            after.basisType().name(),
                            after.basisId(),
                            new CareTaskHandling(after.data().content(), fromStaffId, toStaffId, null),
                            after.floorAreaId(),
                            null));
            audit.write(AuditLogEntry.builder()
                    .action(new AuditAction("CARE_TASK_HANDED_OVER", false))
                    .entity("M04.TASK", id)
                    .before(Map.of("performerId", fromStaffId))
                    .after(Map.of("performerId", toStaffId))
                    .build());
        }
    }
}
