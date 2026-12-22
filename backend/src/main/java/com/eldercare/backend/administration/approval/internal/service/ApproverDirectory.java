package com.eldercare.backend.administration.approval.internal.service;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.account.api.ApproverApi;
import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.AccountView;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.administration.approval.api.dto.ApprovalStatus;
import com.eldercare.backend.administration.approval.api.spi.RequestTypeHandler;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.InvalidValueException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Ai được quyết định và danh sách người duyệt của một yêu cầu, một hàm dùng chung cho lệnh Duyệt, Từ chối,
 * {@code allowedCommands}, danh sách người nhận khi gửi duyệt, nhắc và BR-M15-09 (contracts mục 1.5, "Danh sách người
 * duyệt"; bổ sung theo plan 004, Q-338). Quyền xét tại lúc gọi, không lưu sẵn (FR-034a).
 */
@Component
class ApproverDirectory {

    private final ObjectProvider<RequestTypeHandler> handlers;
    private final ObjectProvider<PermissionApi> permissions;
    private final ObjectProvider<ApproverApi> approvers;
    private final ObjectProvider<AccountApi> accounts;

    ApproverDirectory(
            ObjectProvider<RequestTypeHandler> handlers,
            ObjectProvider<PermissionApi> permissions,
            ObjectProvider<ApproverApi> approvers,
            ObjectProvider<AccountApi> accounts) {
        this.handlers = handlers;
        this.permissions = permissions;
        this.approvers = approvers;
        this.accounts = accounts;
    }

    RequestTypeHandler handler(String type) {
        return findHandler(type).orElseThrow(() -> new InvalidValueException("Không có loại yêu cầu " + type));
    }

    Optional<RequestTypeHandler> findHandler(String type) {
        Map<String, RequestTypeHandler> byType =
                handlers.orderedStream().collect(Collectors.toMap(RequestTypeHandler::typeCode, h -> h));
        return Optional.ofNullable(byType.get(type));
    }

    /**
     * Có quyền duyệt loại này trên đối tượng, và có vai trò trong giới hạn của loại nếu có (FR-034, Q-338). Phạm vi duyệt
     * nằm trong lớp phạm vi của {@code hasPermission} theo đúng khóa duyệt: quyền toàn viện thì cả viện, theo phân công
     * thì {@code ScopeApi.inScope} (sửa 2026-10-21, 002 Phase 9a: gọi thêm {@code inScope} làm Quản lý viện không duyệt
     * được vì phạm vi theo phân công của người không có phân công là rỗng).
     */
    boolean canDecide(CurrentUser user, ApprovalRequestView request, RequestTypeHandler handler) {
        return permissions
                        .getObject()
                        .hasPermission(user, handler.approvePermission(), request.target())
                        .allowed()
                && withinRestriction(user.accountId(), handler.approverRoleRestriction(request));
    }

    /** Xem được: người yêu cầu, hoặc người có quyền tạo hay duyệt loại này trong phạm vi (Nháp xét thêm {@code mayViewDraft}). */
    // [BF-08 B1] Ai được xem yêu cầu: người lập, hoặc người có quyền duyệt/lập
    boolean canView(CurrentUser user, ApprovalRequestView request, RequestTypeHandler handler) {
        if (request.requesterId() == user.accountId()) {
            return true;
        }
        if (ApprovalStatus.DRAFT.equals(request.status()) && !handler.mayViewDraft(user, request)) {
            return false;
        }
        PermissionApi permission = permissions.getObject();
        boolean typeAccess = permission
                        .hasPermission(user, handler.approvePermission(), request.target())
                        .allowed()
                || permission
                        .hasPermission(user, handler.createPermission(), request.target())
                        .allowed();
        return typeAccess;
    }

    /** Danh sách tài khoản có quyền duyệt, đã lọc giới hạn vai trò (contracts mục 1.5). */
    List<Long> approvers(ApprovalRequestView request, RequestTypeHandler handler) {
        Optional<Set<Role>> restriction = handler.approverRoleRestriction(request);
        return approvers.getObject().approvers(handler.approvePermission(), request.target()).stream()
                .filter(id -> withinRestriction(id, restriction))
                .toList();
    }

    /** Hồ sơ nhân viên của người yêu cầu, để báo khi áp dụng không thành (FR-038); không có thì {@code null}. */
    Long requesterStaffId(ApprovalRequestView request) {
        return accounts.getObject()
                .byId(request.requesterId())
                .map(AccountView::staffId)
                .orElse(null);
    }

    boolean allManagers(List<Long> accountIds) {
        return accountIds.stream().allMatch(id -> accounts.getObject().hasRole(id, Role.NURSING_HOME_MANAGER));
    }

    private boolean withinRestriction(long accountId, Optional<Set<Role>> restriction) {
        return restriction
                .map(roles -> accounts.getObject().hasRole(accountId, roles.toArray(Role[]::new)))
                .orElse(true);
    }
}
