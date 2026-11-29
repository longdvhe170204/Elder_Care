package com.eldercare.backend.billing.internal.procurement.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.spi.DutyApi;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.billing.internal.procurement.domain.UrgentItem;
import com.eldercare.backend.billing.internal.procurement.persistence.UrgentItemStore;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.data.BusinessCommand;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.web.VersionEtag;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 019 FR-008e (BR-M11-24, Q-464): bảng Hàng được phép mua gấp của từng bộ phận. Quản lý viện (khóa PURCHASE_REQUEST,
 * APPROVE) thêm, sửa, ngừng hiệu lực, bật lại; Phụ trách bộ phận xem bảng bộ phận mình, Kế toán và Quản lý viện xem tất
 * cả. Hệ thống không tự thêm hay chọn mục (Q-306, Q-307). Mục đã có yêu cầu tham chiếu chỉ ngừng hiệu lực, không xóa
 * (không có lệnh xóa).
 */
@Service
public class UrgentItemService {
    public static final String ENTITY = "M11.PROCUREMENT_URGENT_ITEM";

    /** Nội dung mục khi lập, sửa ({@code type} là chữ để báo 422 khi sai). */
    public record Input(Long departmentId, String name, String type, Long maxAmount, String note) {}

    /** Nội dung đã kiểm. */
    private record Content(long departmentId, String name, UrgentItem.Type type, long maxAmount, String note) {}

    private final UrgentItemStore store;
    private final CurrentUser user;
    private final BusinessTime time;
    private final AuditLogApi audit;
    private final PermissionApi permissions;
    private final ObjectProvider<DutyApi> duties;

    public UrgentItemService(
            UrgentItemStore store,
            CurrentUser user,
            BusinessTime time,
            AuditLogApi audit,
            PermissionApi permissions,
            ObjectProvider<DutyApi> duties) {
        this.store = store;
        this.user = user;
        this.time = time;
        this.audit = audit;
        this.permissions = permissions;
        this.duties = duties;
    }

    public static Target target(Long id) {
        return new Target(ENTITY, id == null ? null : Long.toString(id), null, null);
    }

    // ---- Đọc -----------------------------------------------------------------------------------------------------

    /** Quản lý viện, Kế toán: mọi bộ phận; Phụ trách bộ phận: bộ phận mình; người khác: 403. */
    @Transactional(readOnly = true)
    public List<UrgentItem> list(Long departmentId, UrgentItem.Status status) {
        if (!permissions.permissions(user).contains(new PermissionKey(Function.PURCHASE_REQUEST, Operation.VIEW)))
            throw new PermissionDeniedException("Không có quyền xem bảng Hàng được phép mua gấp");
        if (user.roles().contains(Role.NURSING_HOME_MANAGER) || user.roles().contains(Role.ACCOUNTANT))
            return store.list(null, departmentId, status);
        long staff = staff();
        var api = duties.getObject();
        Set<Long> led = api.departmentOf(staff, time.now())
                .filter(d -> api.departmentLead(d).filter(l -> l == staff).isPresent())
                .map(Set::of)
                .orElse(Set.of());
        if (led.isEmpty())
            throw new PermissionDeniedException("Chỉ Phụ trách bộ phận, Kế toán, Quản lý viện xem bảng này");
        return store.list(led, departmentId, status);
    }

    /** Lệnh người xem làm được (chỉ để hiện nút; lệnh vẫn kiểm lại khi gọi). */
    public List<String> allowedCommands(UrgentItem item) {
        if (!canManage()) return List.of();
        return item.active() ? List.of("update", "deactivate") : List.of("activate");
    }

    /** Dùng khi lập yêu cầu: mục theo mã (kể cả Ngừng hiệu lực). */
    @Transactional(readOnly = true)
    public java.util.Optional<UrgentItem> find(long id) {
        return store.find(id);
    }

    // ---- Lệnh của Quản lý viện -------------------------------------------------------------------------------------

    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.APPROVE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public UrgentItem create(Target target, Input input) {
        var content = validated(input);
        long id;
        try {
            id = store.insert(
                    content.departmentId(),
                    content.name(),
                    content.type(),
                    content.maxAmount(),
                    content.note(),
                    staff(),
                    time.now());
        } catch (DuplicateKeyException e) {
            throw duplicate();
        }
        var created = store.find(id).orElseThrow();
        record("CREATED", created.id(), Map.of(), snapshot(created));
        return created;
    }

    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.APPROVE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public UrgentItem update(Target target, long id, String ifMatch, Input input) {
        var before = locked(id);
        VersionEtag.requireMatch(ifMatch, before.version(), Map.of("id", id, "version", before.version()));
        if (!before.active()) throw conflict("URGENT_ITEM_INACTIVE", "Mục đã ngừng hiệu lực; bật lại rồi mới sửa");
        var content = validated(input);
        if (content.departmentId() != before.departmentId())
            throw new InvalidValueException("Không đổi bộ phận của mục; thêm mục mới cho bộ phận khác");
        try {
            store.update(id, content.name(), content.type(), content.maxAmount(), content.note(), staff(), time.now());
        } catch (DuplicateKeyException e) {
            throw duplicate();
        }
        var after = store.find(id).orElseThrow();
        record("UPDATED", id, snapshot(before), snapshot(after));
        return after;
    }

    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.APPROVE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void deactivate(Target target, long id, String ifMatch) {
        changeStatus(id, ifMatch, UrgentItem.Status.ACTIVE, UrgentItem.Status.INACTIVE, "DEACTIVATED");
    }

    @RequiresPermission(function = Function.PURCHASE_REQUEST, operation = Operation.APPROVE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public void activate(Target target, long id, String ifMatch) {
        changeStatus(id, ifMatch, UrgentItem.Status.INACTIVE, UrgentItem.Status.ACTIVE, "ACTIVATED");
    }

    // ---- Dùng chung ----------------------------------------------------------------------------------------------

    private void changeStatus(long id, String ifMatch, UrgentItem.Status from, UrgentItem.Status to, String action) {
        var before = locked(id);
        VersionEtag.requireMatch(ifMatch, before.version(), Map.of("id", id, "version", before.version()));
        if (before.status() != from) throw conflict("STATE_CHANGED", "Mục đang ở trạng thái " + before.status());
        store.setStatus(id, to, staff(), time.now());
        record(action, id, snapshot(before), Map.<String, Object>of("status", to.name()));
    }

    private Content validated(Input input) {
        if (input == null || input.departmentId() == null || input.departmentId() <= 0)
            throw new InvalidValueException("Cần bộ phận");
        if (input.name() == null || input.name().isBlank())
            throw new InvalidValueException("Cần tên hàng hoặc dịch vụ");
        if (input.name().strip().length() > 200) throw new InvalidValueException("Tên tối đa 200 ký tự");
        if (input.maxAmount() == null || input.maxAmount() <= 0)
            throw new InvalidValueException("Hạn mức mỗi lần phải lớn hơn 0");
        UrgentItem.Type type;
        try {
            type = UrgentItem.Type.valueOf(input.type() == null ? "" : input.type());
        } catch (IllegalArgumentException e) {
            throw new InvalidValueException("Loại phải là INGREDIENT, SERVICE hoặc OTHER (không có tài sản)");
        }
        String note = input.note() == null || input.note().isBlank()
                ? null
                : input.note().strip();
        if (note != null && note.length() > 1000) throw new InvalidValueException("Ghi chú tối đa 1000 ký tự");
        return new Content(input.departmentId(), input.name().strip(), type, input.maxAmount(), note);
    }

    private boolean canManage() {
        return user.roles().contains(Role.NURSING_HOME_MANAGER)
                && permissions
                        .permissions(user)
                        .contains(new PermissionKey(Function.PURCHASE_REQUEST, Operation.APPROVE));
    }

    private UrgentItem locked(long id) {
        return store.lock(id).orElseThrow(NotFoundException::new);
    }

    private long staff() {
        return user.staffId()
                .orElseThrow(() -> new PermissionDeniedException("Chỉ tài khoản nhân viên thực hiện lệnh mua sắm"));
    }

    private static Map<String, Object> snapshot(UrgentItem item) {
        var data = new LinkedHashMap<String, Object>();
        data.put("departmentId", item.departmentId());
        data.put("name", item.name());
        data.put("type", item.type().name());
        data.put("maxAmount", item.maxAmount());
        data.put("note", item.note() == null ? "" : item.note());
        data.put("status", item.status().name());
        return data;
    }

    private void record(String action, long id, Map<String, Object> before, Map<String, Object> after) {
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction("PROCUREMENT_URGENT_ITEM_" + action, false))
                .entity(ENTITY, id)
                .before(before)
                .after(after)
                .build());
    }

    private static BusinessException duplicate() {
        return conflict("URGENT_ITEM_DUPLICATE", "Bộ phận đã có mục trùng tên trong bảng Hàng được phép mua gấp");
    }

    private static BusinessException conflict(String code, String message) {
        return new BusinessException(HttpStatus.CONFLICT, code, message);
    }
}
