package com.eldercare.backend.care.web;

import com.eldercare.backend.administration.account.api.*;
import com.eldercare.backend.administration.account.api.dto.*;
import com.eldercare.backend.care.internal.checklist.domain.CareChecklist;
import com.eldercare.backend.care.internal.checklist.service.CareChecklistService;
import com.eldercare.backend.care.internal.task.service.CareTaskService;
import com.eldercare.backend.care.web.response.*;
import com.eldercare.backend.care.web.response.CareProblemBody;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.json.JsonMapper;

@RestController
@RequestMapping("/api/v1")
public class CareChecklistController {
    private final CareChecklistService checklist;
    private final CareTaskService tasks;
    private final CurrentUser user;
    private final AccountApi accounts;
    private final FieldVisibilityApi visibility;
    private final PermissionApi permissions;
    private final JsonMapper json;
    private final com.eldercare.backend.care.internal.result.service.CareResultService recording;
    private final com.eldercare.backend.care.internal.result.service.CareResultReRecording reRecording;
    private final com.eldercare.backend.care.internal.dailyschedule.service.DailyRoutineTaskSource routines;

    public CareChecklistController(
            CareChecklistService checklist,
            CareTaskService tasks,
            CurrentUser user,
            AccountApi accounts,
            FieldVisibilityApi visibility,
            PermissionApi permissions,
            JsonMapper json,
            com.eldercare.backend.care.internal.result.service.CareResultService recording,
            com.eldercare.backend.care.internal.result.service.CareResultReRecording reRecording,
            com.eldercare.backend.care.internal.dailyschedule.service.DailyRoutineTaskSource routines) {
        this.checklist = checklist;
        this.tasks = tasks;
        this.user = user;
        this.accounts = accounts;
        this.visibility = visibility;
        this.permissions = permissions;
        this.json = json;
        this.recording = recording;
        this.reRecording = reRecording;
        this.routines = routines;
    }

    @GetMapping("/checklist")
    public ResponseEntity<CareChecklistResponse> load(@RequestParam long shiftId) {
        var data = checklist.load(shiftId);
        var response = response(data);
        return ResponseEntity.ok().eTag(etag(response)).body(response);
    }

    @PostMapping("/care-tasks/{id}/claim")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(
            responseCode = "409",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = CareProblemBody.class)))
    public void claim(@PathVariable long id, @RequestHeader("Idempotency-Key") String key) {
        checklist.claim(tasks.target(id), id);
    }

    private CareChecklistResponse response(CareChecklist data) {
        var health = new HashMap<Long, Boolean>();
        for (var task : data.tasks())
            if (task.residentId() != null)
                health.computeIfAbsent(
                        task.residentId(),
                        id -> visibility.canView(user, InfoGroup.HEALTH, CareTaskService.target(task))
                                == Visibility.FULL);
        // Tên người phụ trách theo từng việc: checklist của Điều dưỡng có cả việc của Nhân viên chăm sóc (Q-475)
        var performerAccounts = accounts.byStaff(data.tasks().stream()
                .map(t -> t.performerId())
                .filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet()));
        var performerNames = new HashMap<Long, String>();
        // Tên mốc sinh hoạt làm tên chính của việc (vd. "Luyện tập xoa bóp buổi sáng" thay cho "Xoa bóp, tập nhẹ")
        var titles = routines.titles();
        var taskRows = data.tasks().stream()
                .map(task -> {
                    boolean canSee = task.residentId() == null
                            ? visibility.canView(user, InfoGroup.HEALTH, CareTaskService.target(task))
                                    == Visibility.FULL
                            : health.get(task.residentId());
                    CareTaskResponse.ResidentCard card = null;
                    if (task.residentId() != null) {
                        var identity = data.identities().get(task.residentId());
                        var location = data.locations().get(task.residentId());
                        String room = location == null ? null : location.roomName();
                        String bed = location == null ? null : location.bedCode();
                        String roomBed = room == null ? bed : bed == null ? room : room + " / " + bed;
                        card = new CareTaskResponse.ResidentCard(
                                identity.fullName(),
                                null,
                                roomBed,
                                canSee
                                        ? data.careNotes()
                                                .getOrDefault(task.residentId(), Optional.empty())
                                                .orElse(null)
                                        : null);
                    }
                    var available = new LinkedHashMap<String, PermissionKey>();
                    if (recording.canRecord(task)) {
                        available.put("record", new PermissionKey(Function.TASK_CHECKLIST, Operation.CONFIRM));
                        available.put("notPerform", new PermissionKey(Function.TASK_CHECKLIST, Operation.CONFIRM));
                    }
                    if (checklist.canClaim(task))
                        available.put("claim", new PermissionKey(Function.TASK_CHECKLIST, Operation.CONFIRM));
                    // Q-446: người đã ghi kết quả ghi nhận lại (đính chính) khi ca còn diễn ra.
                    if (reRecording.allowed(task))
                        available.put("reRecord", new PermissionKey(Function.TASK_CHECKLIST, Operation.CONFIRM));
                    // Q-475: Điều dưỡng thấy việc của Nhân viên chăm sóc của người mình phụ trách để làm thay
                    boolean onBehalf = user.roles().contains(com.eldercare.backend.common.Role.NURSING_STAFF)
                            && task.performerRole() == com.eldercare.backend.common.Role.CAREGIVER
                            && !java.util.Objects.equals(
                                    task.performerId(), user.staffId().orElse(null));
                    return CareTaskResponse.of(
                                    task,
                                    card,
                                    task.performerId() == null
                                            ? null
                                            : performerNames.computeIfAbsent(task.performerId(), staffId -> {
                                                var account = performerAccounts.get(staffId);
                                                return account == null
                                                        ? Long.toString(staffId)
                                                        : accounts.fullName(account.accountId())
                                                                .orElse(Long.toString(staffId));
                                            }),
                                    canSee,
                                    permissions.allowedCommands(user, CareTaskService.target(task), available),
                                    0,
                                    onBehalf)
                            .withTitle(
                                    task.residentId() == null
                                            ? null
                                            : titles.apply(task.data().publicTaskTypeId(), task.plannedAt()));
                })
                .toList();
        var grouped = new LinkedHashMap<Long, List<CareRiskAgreementResponse>>();
        for (var agreement : data.agreements())
            if (health.computeIfAbsent(
                    agreement.residentId(),
                    id -> visibility.canView(
                                    user, InfoGroup.HEALTH, new Target("M01.RESIDENT", Long.toString(id), id, null))
                            == Visibility.FULL))
                grouped.computeIfAbsent(agreement.residentId(), id -> new ArrayList<>())
                        .add(CareRiskAgreementResponse.of(
                                agreement.agreement(),
                                id -> id == null ? null : accounts.fullName(id).orElse(Long.toString(id))));
        var risks = grouped.entrySet().stream()
                .map(e -> new CareChecklistResponse.ResidentAgreements(e.getKey(), List.copyOf(e.getValue())))
                .toList();
        Map<String, Object> handover = data.handoverTasks() == null
                ? Map.of()
                : Map.of(
                        "receiveAtStart",
                        data.handoverTasks().receiveAtStart(),
                        "prepareAtEnd",
                        data.handoverTasks().prepareAtEnd());
        return new CareChecklistResponse(
                data.shiftId(),
                data.loadedAt(),
                taskRows,
                risks,
                data.reasons().stream()
                        .map(NonPerformanceReasonTypeResponse::of)
                        .toList(),
                data.medicationDoses(),
                data.openAlerts(),
                handover,
                data.commonSchedule().stream()
                        .map(i -> new CareChecklistResponse.CommonScheduleItem(i.at(), i.kind(), i.name()))
                        .toList());
    }

    private String etag(CareChecklistResponse response) {
        try {
            return '"'
                    + Base64.getUrlEncoder()
                            .withoutPadding()
                            .encodeToString(MessageDigest.getInstance("SHA-256")
                                    .digest(json.writeValueAsString(response).getBytes(StandardCharsets.UTF_8)))
                    + '"';
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
