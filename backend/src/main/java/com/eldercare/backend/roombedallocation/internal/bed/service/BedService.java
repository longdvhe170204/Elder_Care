package com.eldercare.backend.roombedallocation.internal.bed.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.auditlog.api.dto.Basis;
import com.eldercare.backend.common.data.BusinessCommand;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.roombedallocation.internal.bed.domain.BedAssetPort;
import com.eldercare.backend.roombedallocation.internal.bed.domain.BedCreation;
import com.eldercare.backend.roombedallocation.internal.bed.domain.BedEvent;
import com.eldercare.backend.roombedallocation.internal.bed.domain.BedTransition;
import com.eldercare.backend.roombedallocation.internal.bed.domain.BedWarning;
import com.eldercare.backend.roombedallocation.internal.bed.persistence.BedStore;
import com.eldercare.backend.roombedallocation.internal.structure.domain.Room;
import com.eldercare.backend.roombedallocation.internal.structure.domain.RoomType;
import com.eldercare.backend.roombedallocation.internal.structure.domain.StructureKind;
import com.eldercare.backend.roombedallocation.internal.structure.persistence.StructureStore;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** T016/Q-238: tạo giường và ghi tăng tài sản trong cùng một transaction do Quản lý viện ra lệnh. */
@Service
public class BedService {
    private final BedStore beds;
    private final StructureStore structures;
    private final BedStateService state;
    private final ObjectProvider<BedAssetPort> assets;
    private final CurrentUser user;
    private final AuditLogApi audit;

    public BedService(
            BedStore beds,
            StructureStore structures,
            BedStateService state,
            ObjectProvider<BedAssetPort> assets,
            CurrentUser user,
            AuditLogApi audit) {
        this.beds = beds;
        this.structures = structures;
        this.state = state;
        this.assets = assets;
        this.user = user;
        this.audit = audit;
    }

    @RequiresPermission(function = Function.ROOM_BED_CONFIGURATION, operation = Operation.CREATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public BedCreation create(long roomId, String code) {
        if (code == null || code.isBlank() || code.length() > 20)
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT, "INVALID_STRUCTURE", "Mã giường không hợp lệ");
        var room = (Room) structures.find(StructureKind.ROOM, roomId, true);
        if (!room.isActive())
            throw new ConditionNotMetException(List.of(new UnmetCondition("FR-004", "Phòng đã ngừng hiệu lực")));
        requireCapacity(room);
        var asset = assets.getIfAvailable();
        if (asset == null)
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE, "SOURCE_UNAVAILABLE", "Chưa thể ghi tăng tài sản cho giường");
        com.eldercare.backend.roombedallocation.internal.bed.domain.Bed bed;
        try {
            bed = beds.create(roomId, code);
        } catch (DataIntegrityViolationException error) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_CODE", "Mã giường đã tồn tại trong phòng");
        }
        state.transition(
                bed.id(),
                new BedTransition(
                        BedEvent.CREATE_BED,
                        null,
                        new Basis("Q-238", null, null, null),
                        "BED",
                        bed.id(),
                        null,
                        user.accountId(),
                        null,
                        null,
                        null,
                        null,
                        null,
                        false,
                        false));
        asset.recordIncreaseForBed(bed.id());
        beds.refresh(bed);
        // Q-481 thay cảnh báo BR-M03-22 bằng chặn ở requireCapacity, nên lệnh tạo không còn cảnh báo
        var warnings = List.<BedWarning>of();
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction("M03_STRUCTURE_CREATED", false))
                .entity("M03.BED", bed.id())
                .before(Map.of())
                .after(Map.of("roomId", roomId, "code", code))
                .details(Map.of("warnings", warnings))
                .build());
        return new BedCreation(bed, warnings);
    }

    /**
     * Q-481 (chủ dự án 2026-11-30, thay BR-M03-22): phòng có tối đa số giường tiêu chuẩn của loại phòng; giường Không sử
     * dụng (đã thanh lý) không tính. Gọi khi đã khóa phòng để hai lệnh thêm giường cùng lúc không vượt.
     */
    private void requireCapacity(Room room) {
        var type = (RoomType) structures.find(StructureKind.ROOM_TYPE, room.roomTypeId(), false);
        long used = beds.usableBeds(room.getId());
        if (used >= type.standardBeds())
            throw new ConditionNotMetException(List.of(new UnmetCondition(
                    "Q-481",
                    room.getName() + " (" + type.getName() + ") tối đa " + type.standardBeds() + " giường, đã có "
                            + used + " giường")));
    }

    @RequiresPermission(function = Function.ROOM_BED_CONFIGURATION, operation = Operation.UPDATE)
    @BusinessCommand
    @Transactional
    public void suspend(long id, com.eldercare.backend.common.Reason reason) {
        if (reason == null) throw new com.eldercare.backend.common.error.ReasonRequiredException();
        beds.lock(id);
        var source = assets.getIfAvailable();
        if (source == null)
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE, "SOURCE_UNAVAILABLE", "Chưa thể kiểm dấu tài sản giường");
        var failures = new java.util.ArrayList<UnmetCondition>();
        if (beds.hasFutureAllocation(id)) failures.add(new UnmetCondition("FR-011", "Giường có phân bổ tương lai"));
        if (source.awaitingResidentTransfer(id))
            failures.add(new UnmetCondition("BR-M03-15", "Giường đang chờ chuyển người"));
        if (!failures.isEmpty()) throw new ConditionNotMetException(failures);
        changeAvailability(id, BedEvent.SUSPEND, reason);
    }

    @RequiresPermission(function = Function.ROOM_BED_CONFIGURATION, operation = Operation.UPDATE)
    @BusinessCommand
    @Transactional
    public void reuse(long id, com.eldercare.backend.common.Reason reason) {
        if (reason == null) throw new com.eldercare.backend.common.error.ReasonRequiredException();
        beds.lock(id);
        changeAvailability(id, BedEvent.REUSE, reason);
    }

    private void changeAvailability(long id, BedEvent event, com.eldercare.backend.common.Reason reason) {
        state.transition(
                id,
                new BedTransition(
                        event,
                        reason,
                        null,
                        "BED",
                        id,
                        null,
                        user.accountId(),
                        null,
                        null,
                        null,
                        null,
                        null,
                        false,
                        false));
    }

    @RequiresPermission(function = Function.ROOM_BED_CONFIGURATION, operation = Operation.UPDATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public com.eldercare.backend.roombedallocation.internal.bed.domain.Bed update(
            long id, String ifMatch, long roomId, String code) {
        var bed = beds.lock(id);
        com.eldercare.backend.common.web.VersionEtag.requireMatch(
                ifMatch,
                bed.version(),
                Map.of("id", id, "roomId", bed.roomId(), "code", bed.code(), "version", bed.version()));
        long fromRoom = bed.roomId();
        boolean moved = roomId != fromRoom;
        if (moved) {
            if (structures.bedEverAllocated(id))
                throw new ConditionNotMetException(
                        List.of(new UnmetCondition("FR-007", "Không đổi phòng của giường đã có lịch sử phân bổ")));
            var target = (Room) structures.find(StructureKind.ROOM, roomId, true);
            if (!target.isActive())
                throw new ConditionNotMetException(List.of(new UnmetCondition("FR-004", "Phòng đã ngừng hiệu lực")));
            requireCapacity(target);
        }
        if (code == null || code.isBlank() || code.length() > 20)
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT, "INVALID_STRUCTURE", "Mã giường không hợp lệ");
        String before = bed.code();
        bed.revise(roomId, code);
        try {
            beds.flush();
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_CODE", "Mã giường đã tồn tại trong phòng");
        }
        // T017 (Q-243, 019 FR-012): tài sản giường đổi vị trí cùng transaction; lỗi thì rollback cả lệnh.
        if (moved) {
            var asset = assets.getIfAvailable();
            if (asset == null)
                throw new BusinessException(
                        HttpStatus.SERVICE_UNAVAILABLE, "SOURCE_UNAVAILABLE", "Chưa thể đồng bộ vị trí tài sản giường");
            asset.relocateBedAsset(id, roomId);
        }
        var changedBefore = new java.util.LinkedHashMap<String, Object>();
        var changedAfter = new java.util.LinkedHashMap<String, Object>();
        if (!before.equals(code)) {
            changedBefore.put("code", before);
            changedAfter.put("code", code);
        }
        if (moved) {
            changedBefore.put("roomId", fromRoom);
            changedAfter.put("roomId", roomId);
        }
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction("M03_STRUCTURE_UPDATED", false))
                .entity("M03.BED", id)
                .before(changedBefore)
                .after(changedAfter)
                .build());
        return bed;
    }
}
