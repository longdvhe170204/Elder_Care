package com.eldercare.backend.admission.internal.death.service;

import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.approval.api.ApprovalRequestApi;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.auditlog.api.dto.Basis;
import com.eldercare.backend.admission.api.PostDeathTaskApi;
import com.eldercare.backend.admission.api.dto.PostDeathItemCode;
import com.eldercare.backend.admission.api.dto.PostDeathItemStatus;
import com.eldercare.backend.admission.api.dto.PostDeathItemStatusView;
import com.eldercare.backend.admission.api.dto.PostDeathTaskView;
import com.eldercare.backend.admission.api.spi.PostDeathItemPort;
import com.eldercare.backend.admission.internal.death.domain.DeathRecord;
import com.eldercare.backend.admission.internal.death.domain.PostDeathTask;
import com.eldercare.backend.admission.internal.death.persistence.DeathStore;
import com.eldercare.backend.admission.internal.transition.service.ResidencyLock;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Danh sách việc bắt buộc sau qua đời (004 US8; FR-071, FR-072, FR-071a; research T-13), tên logic {@code
 * DanhSachViecSauQuaDoiApi}. Trạng thái từng mục lấy từ {@link PostDeathItemPort} của module sở hữu và tính lại khi mở danh
 * sách, khi module sở hữu gọi {@link #refresh}, khi job nhắc chạy; kết quả khác bản đã ghi thì ghi lại. Mọi mục Hoàn thành
 * hoặc Không áp dụng thì đặt dấu Đã đóng của hồ sơ lưu trú; dấu không gỡ được và danh sách đóng băng từ đó (FR-072, 013
 * FR-026a). Module chưa cài port cho một mục thì mục đó Chưa hoàn thành: không đóng hồ sơ khi chưa biết.
 */
@Service
public class PostDeathTaskService implements PostDeathTaskApi {

    public static final String ENTITY_TYPE = "M02.DEATH_RECORD";

    static final AuditAction CLOSED = new AuditAction("M02_POST_DEATH_CLOSED", false);
    static final AuditAction ITEM_CHANGED = new AuditAction("M02_POST_DEATH_ITEM_CHANGED", false);

    private static final String NO_PORT = "Module sở hữu mục này chưa công bố trạng thái";

    /** Các mục của danh sách; cảnh báo, sự cố không còn là việc bắt buộc (nhóm chốt 2026-12-19). */
    private static final Set<PostDeathItemCode> ITEMS =
            EnumSet.complementOf(EnumSet.of(PostDeathItemCode.ALERTS_INCIDENTS));

    private final DeathStore store;
    private final ObjectProvider<PostDeathItemPort> ports;
    private final ObjectProvider<ApprovalRequestApi> approvals;
    private final ResidencyLock residencyLock;
    private final AuditLogApi auditLog;
    private final BusinessTime time;

    PostDeathTaskService(
            DeathStore store,
            ObjectProvider<PostDeathItemPort> ports,
            ObjectProvider<ApprovalRequestApi> approvals,
            ResidencyLock residencyLock,
            AuditLogApi auditLog,
            BusinessTime time) {
        this.store = store;
        this.ports = ports;
        this.approvals = approvals;
        this.residencyLock = residencyLock;
        this.auditLog = auditLog;
        this.time = time;
    }

    @Override
    @Transactional
    public void refresh(long residentId) {
        store.ofResident(residentId).ifPresent(record -> recalculate(record));
    }

    @Override
    @Transactional
    public PostDeathTaskView view(long residentId) {
        return recalculate(store.ofResident(residentId).orElseThrow(NotFoundException::new));
    }

    /** Danh sách cho màn web (Phụ lục 27 dòng "Kết thúc lưu trú, qua đời"). */
    @RequiresPermission(function = Function.RESIDENCY_END_DEATH, operation = Operation.VIEW)
    @Transactional
    public PostDeathTaskView list(Target target, long residentId) {
        return view(residentId);
    }

    /**
     * Tính lại và ghi các mục đổi; đặt dấu Đã đóng khi mọi mục xong. Dấu đã có thì chỉ đọc lại bản đã ghi (FR-072). Chạy dưới
     * khóa theo người của người cao tuổi.
     */
    @Transactional
    public PostDeathTaskView recalculate(DeathRecord record) {
        long residentId = record.residentId();
        residencyLock.lock(residentId);
        Map<PostDeathItemCode, PostDeathTask> stored = new EnumMap<>(PostDeathItemCode.class);
        store.tasks(record.id()).stream()
                .filter(task -> ITEMS.contains(task.code()))
                .forEach(task -> stored.put(task.code(), task));
        Instant closedAt = store.closedAt(residentId).orElse(null);
        if (closedAt != null) {
            return viewOf(stored, closedAt);
        }
        // DATETIME(6): cắt về micro giây để giá trị trả ngay bằng giá trị đọc lại từ cơ sở dữ liệu
        Instant now = time.now().truncatedTo(ChronoUnit.MICROS);
        Map<PostDeathItemCode, PostDeathItemStatusView> current = current(residentId);
        for (PostDeathItemCode code : ITEMS) {
            PostDeathItemStatusView fresh = current.get(code);
            PostDeathTask old = stored.get(code);
            if (old != null && old.status() == fresh.status() && java.util.Objects.equals(old.basis(), fresh.basis())) {
                continue;
            }
            store.upsertTask(record.id(), code, fresh.status(), fresh.basis(), now);
            stored.put(code, new PostDeathTask(record.id(), code, fresh.status(), fresh.basis(), now));
            if (old != null) {
                auditLog.write(AuditLogEntry.builder()
                        .action(ITEM_CHANGED)
                        .entity(ENTITY_TYPE, record.id())
                        .resident(residentId)
                        .before(Map.of(
                                "item", code.name(), "status", old.status().name()))
                        .after(Map.of(
                                "item", code.name(), "status", fresh.status().name()))
                        .basis(new Basis("FR-072", null, record.id(), null))
                        .build());
            }
        }
        boolean allDone = stored.values().stream().allMatch(PostDeathTask::done);
        if (allDone && store.close(residentId, now)) {
            closedAt = now;
            auditLog.write(AuditLogEntry.builder()
                    .action(CLOSED)
                    .entity(ENTITY_TYPE, record.id())
                    .resident(residentId)
                    .after(Map.of("closedAt", now.toString()))
                    .basis(new Basis("FR-072", null, record.id(), null))
                    .build());
        }
        return viewOf(stored, closedAt);
    }

    /** Trạng thái hiện tại của từng mục, đọc từ module sở hữu; không ghi dữ liệu nghiệp vụ (dùng cho Việc của tôi, Q-542). */
    Map<PostDeathItemCode, PostDeathItemStatusView> current(long residentId) {
        Map<PostDeathItemCode, PostDeathItemStatusView> byCode = ports.orderedStream()
                .collect(Collectors.toMap(
                        PostDeathItemPort::code, port -> port.status(residentId), (first, second) -> first));
        Map<PostDeathItemCode, PostDeathItemStatusView> all = new EnumMap<>(PostDeathItemCode.class);
        for (PostDeathItemCode code : ITEMS) {
            all.put(
                    code,
                    byCode.getOrDefault(code, new PostDeathItemStatusView(PostDeathItemStatus.NOT_COMPLETED, NO_PORT)));
        }
        return all;
    }

    private static PostDeathTaskView viewOf(Map<PostDeathItemCode, PostDeathTask> tasks, Instant closedAt) {
        List<PostDeathTaskView.Item> items = tasks.values().stream()
                .map(t -> new PostDeathTaskView.Item(t.code(), t.status(), t.basis()))
                .toList();
        return new PostDeathTaskView(items, closedAt);
    }

    private static BusinessException conflict(String code, String message) {
        return new BusinessException(HttpStatus.CONFLICT, code, message);
    }
}
