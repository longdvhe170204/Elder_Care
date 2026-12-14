package com.eldercare.backend.staffing.internal.staff.service;

import com.eldercare.backend.administration.account.api.*;
import com.eldercare.backend.administration.account.api.dto.*;
import com.eldercare.backend.administration.auditlog.api.*;
import com.eldercare.backend.administration.auditlog.api.dto.*;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.data.BusinessCommand;
import com.eldercare.backend.common.error.*;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.web.VersionEtag;
import com.eldercare.backend.staffing.api.ShiftApi;
import com.eldercare.backend.staffing.internal.staff.domain.*;
import com.eldercare.backend.staffing.internal.staff.persistence.StaffStore;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** T006/T033: hồ sơ và lệnh nhân sự; không tự tạo hoặc mở lại tài khoản. */
@Service
public class StaffService {
    private final StaffStore staff;
    private final BusinessTime time;
    private final ObjectProvider<CurrentUser> users;
    private final ObjectProvider<ShiftApi> shifts;
    private final AuditLogApi audit;
    private final com.eldercare.backend.staffing.internal.duty.service.DepartmentDutyService departments;
    private final com.eldercare.backend.staffing.internal.staff.persistence.StaffEmploymentStore employment;
    private final StaffEmploymentEffects employmentEffects;
    private final AccountApi accounts;
    private final TransactionTemplate tx;
    private final ObjectProvider<com.eldercare.backend.roombedallocation.api.LocationStructureApi> structures;

    public StaffService(
            StaffStore staff,
            BusinessTime time,
            ObjectProvider<CurrentUser> users,
            ObjectProvider<ShiftApi> shifts,
            AuditLogApi audit,
            com.eldercare.backend.staffing.internal.duty.service.DepartmentDutyService departments,
            com.eldercare.backend.staffing.internal.staff.persistence.StaffEmploymentStore employment,
            StaffEmploymentEffects employmentEffects,
            AccountApi accounts,
            PlatformTransactionManager transactions,
            ObjectProvider<com.eldercare.backend.roombedallocation.api.LocationStructureApi> structures) {
        this.staff = staff;
        this.time = time;
        this.users = users;
        this.shifts = shifts;
        this.audit = audit;
        this.departments = departments;
        this.employment = employment;
        this.employmentEffects = employmentEffects;
        this.accounts = accounts;
        this.tx = new TransactionTemplate(transactions);
        this.structures = structures;
    }

    @BusinessCommand
    @RequiresPermission(function = Function.STAFF_PROFILE, operation = Operation.UPDATE)
    @Transactional
    public void terminateEmployment(long id, java.time.Instant effectiveAt, Long replacementStaffId, Reason reason) {
        if (reason == null) throw new ReasonRequiredException();
        if (effectiveAt == null || effectiveAt.isBefore(time.now()))
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_EFFECTIVE_TIME", "Hiệu lực không được sớm hơn hiện tại");
        java.util.stream.Stream.of(id, replacementStaffId)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .forEach(staff::lock);
        var person = staff.find(id).orElseThrow();
        if (!"WORKING".equals(person.status()))
            throw new BusinessException(HttpStatus.CONFLICT, "STATE_CHANGED", "Nhân viên đã nghỉ việc");
        if (departments.isLead(id)) {
            if (replacementStaffId == null)
                throw new BusinessException(
                        HttpStatus.CONFLICT, "REPLACEMENT_LEAD_REQUIRED", "Cần chỉ định người thay Phụ trách bộ phận");
            departments.replaceLead(id, replacementStaffId, reason);
        }
        employment.request(id, effectiveAt, reason.value());
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction("STAFF_TERMINATION_REQUESTED", false))
                .entity("M09.STAFF", id)
                .reason(reason)
                .after(Map.of("effectiveAt", effectiveAt))
                .build());
        if (!effectiveAt.isAfter(time.now())) employmentEffects.apply(id, effectiveAt);
    }

    @BusinessCommand
    @RequiresPermission(function = Function.STAFF_PROFILE, operation = Operation.UPDATE)
    @Transactional
    public void rehire(long id, Reason reason) {
        if (reason == null) throw new ReasonRequiredException();
        var person = staff.lock(id);
        if (!"RESIGNED".equals(person.status()))
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_STATE", "Nhân viên chưa ở trạng thái Nghỉ việc");
        employment.status(id, "WORKING", time.now());
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction("STAFF_REHIRED", false))
                .entity("M09.STAFF", id)
                .before(Map.of("status", "RESIGNED"))
                .after(Map.of("status", "WORKING"))
                .reason(reason)
                .build());
    }

    @BusinessCommand
    @RequiresPermission(function = Function.STAFF_PROFILE, operation = Operation.UPDATE)
    @Transactional
    public void changeDepartment(long id, long departmentId, Long replacementStaffId, Reason reason) {
        if (reason == null) throw new ReasonRequiredException();
        java.util.stream.Stream.of(id, replacementStaffId)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .forEach(staff::lock);
        var before = staff.find(id).orElseThrow();
        validateDepartment(departmentId);
        if (staff.lockDepartmentCount(departmentId) == 0) throw new NotFoundException();
        var account = employmentEffects.account(id);
        if (account.map(a -> a.roles().contains(Role.NURSING_HOME_MANAGER)).orElse(false))
            throw new BusinessException(HttpStatus.CONFLICT, "INVALID_DEPARTMENT", "Quản lý viện không thuộc bộ phận");
        if (Objects.equals(before.departmentId(), departmentId)) return;
        if (departments.isLead(id)) {
            if (replacementStaffId == null)
                throw new BusinessException(
                        HttpStatus.CONFLICT, "REPLACEMENT_LEAD_REQUIRED", "Cần chỉ định người thay Phụ trách bộ phận");
            departments.replaceLead(id, replacementStaffId, reason);
        }
        staff.changeDepartment(id, departmentId, time.now(), users.getObject().accountId(), reason.value());
        var previous = new LinkedHashMap<String, Object>();
        previous.put("departmentId", before.departmentId());
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction("STAFF_DEPARTMENT_CHANGED", false))
                .entity("M09.STAFF", id)
                .before(previous)
                .after(Map.of("departmentId", departmentId))
                .reason(reason)
                .build());
    }

    /**
     * FR-001d, FR-001e: hồ sơ và tài khoản lưu trong một transaction; tin nhắn tài khoản (Q-474) chỉ gửi sau khi đã
     * commit, lệnh lỗi thì không có tin nào đi.
     */
    @RequiresPermission(function = Function.STAFF_PROFILE, operation = Operation.CREATE)
    public StaffCreation create(StaffInput input, boolean createAccount, boolean sendSms) {
        var created = tx.execute(status -> createProfile(input, createAccount));
        var account = created.account();
        // Q-462: gắn vào tài khoản người thân có sẵn thì không có mật khẩu tạm, không có gì để gửi
        if (account == null || account.temporaryPassword() == null || !sendSms) return created;
        return created.withSmsSent(accounts.sendStaffCredentials(account.accountId(), account.temporaryPassword()));
    }

    private StaffCreation createProfile(StaffInput input, boolean withAccount) {
        validateDepartment(input.departmentId());
        validateWorkFloor(input.workFloorId());
        if (withAccount) requireAccountDepartment(input);
        long id = staff.insert(input, users.getObject().accountId(), time.now());
        var result = staff.find(id).orElseThrow();
        audit("STAFF_CREATED", null, result);
        if (!withAccount) return new StaffCreation(result, null);
        // Q-473 (FR-001d): cùng transaction; lỗi của 002 (chức danh, số điện thoại) rollback cả hồ sơ; tên đăng nhập
        // do 002 sinh (Q-493)
        var account = accounts.createStaffAccount(id);
        return new StaffCreation(
                result,
                new StaffCreation.Account(account.accountId(), account.username(), account.temporaryPassword(), false));
    }

    /** Q-299: tài khoản vai trò khác Quản lý viện thuộc đúng một bộ phận; Quản lý viện không thuộc bộ phận nào. */
    private static void requireAccountDepartment(StaffInput input) {
        var role = StaffPositions.role(input.position());
        if (role.isEmpty()) return; // 002 từ chối POSITION_NOT_SYSTEM_USER
        boolean manager = role.get() == Role.NURSING_HOME_MANAGER;
        if (!manager && input.departmentId() == null)
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "DEPARTMENT_REQUIRED", "Tài khoản nhân viên cần bộ phận");
        if (manager && input.departmentId() != null)
            throw new BusinessException(HttpStatus.CONFLICT, "INVALID_DEPARTMENT", "Quản lý viện không thuộc bộ phận");
    }

    @RequiresPermission(function = Function.STAFF_PROFILE, operation = Operation.UPDATE)
    @Transactional
    public StaffProfile update(long id, String ifMatch, StaffInput input) {
        var before = staff.lock(id);
        VersionEtag.requireMatch(ifMatch, before.version(), before);
        if (input.departmentId() != null && !Objects.equals(input.departmentId(), before.departmentId()))
            throw new BusinessException(
                    HttpStatus.CONFLICT, "DEPARTMENT_CHANGE_REQUIRES_COMMAND", "Dùng lệnh Đổi bộ phận để thay bộ phận");
        employmentEffects.requirePhoneAvailable(id, input.phoneNumber());
        if (!Objects.equals(input.workFloorId(), before.workFloorId())) validateWorkFloor(input.workFloorId());
        staff.update(id, input);
        var result = staff.find(id).orElseThrow();
        audit("STAFF_UPDATED", before, result);
        return result;
    }

    @Transactional(readOnly = true)
    public StaffProfile get(long id) {
        var result = staff.find(id).orElseThrow(NotFoundException::new);
        if (!canRead(id)) throw new NotFoundException();
        return withAccount(result);
    }

    @Transactional(readOnly = true)
    public List<StaffProfile> list(String q, String status, Long departmentId) {
        var rows = staff.all().stream()
                .filter(s -> canRead(s.id()))
                .filter(s -> q == null
                        || s.fullName()
                                .toLowerCase(java.util.Locale.ROOT)
                                .contains(q.toLowerCase(java.util.Locale.ROOT)))
                .filter(s -> status == null || s.status().equals(status))
                .filter(s -> departmentId == null || Objects.equals(s.departmentId(), departmentId))
                .toList();
        // Tài khoản của mọi nhân viên đọc một lần (đo 2026-12-02: 2 câu cho mỗi nhân viên)
        var accountsByStaff =
                employmentEffects.accounts(rows.stream().map(StaffProfile::id).toList());
        return rows.stream()
                .map(s -> withAccount(s, Optional.ofNullable(accountsByStaff.get(s.id()))))
                .toList();
    }

    private StaffProfile withAccount(StaffProfile profile) {
        return withAccount(profile, employmentEffects.account(profile.id()));
    }

    private StaffProfile withAccount(StaffProfile profile, Optional<AccountView> account) {
        Long accountId = account.map(AccountView::accountId).orElse(null);
        if (Objects.equals(accountId, profile.accountId())) return profile;
        return new StaffProfile(
                profile.id(),
                profile.fullName(),
                profile.position(),
                profile.specialty(),
                profile.startDate(),
                profile.phoneNumber(),
                profile.email(),
                profile.status(),
                accountId,
                profile.source(),
                profile.importBatchId(),
                profile.departmentId(),
                profile.workFloorId(),
                profile.version());
    }

    public boolean canRead(long id) {
        var user = users.getObject();
        if (user.roles().contains(Role.NURSING_HOME_MANAGER) || user.roles().contains(Role.FLOOR_MANAGER)) return true;
        var api = shifts.getIfAvailable();
        if (api == null || user.staffId().isEmpty()) return false;
        var now = time.now();
        var mine = api.staffShifts(user.staffId().orElseThrow(), now, now.plusNanos(1));
        var theirs = api.staffShifts(id, now, now.plusNanos(1));
        return mine.stream()
                .filter(s -> "IN_PROGRESS".equals(s.status()))
                .anyMatch(a -> theirs.stream().anyMatch(b -> a.id() == b.id()));
    }

    /** Q-528: tầng làm việc phải là tầng đang hoạt động của 003. */
    private void validateWorkFloor(Long floorId) {
        if (floorId == null) return;
        var api = structures == null ? null : structures.getIfAvailable();
        if (api == null
                || api.floor(floorId)
                        .filter(com.eldercare.backend.roombedallocation.api.dto.FloorView::active)
                        .isEmpty())
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_WORK_FLOOR", "Tầng làm việc không có hoặc đã ngừng");
    }

    private void validateDepartment(Long id) {
        if (id != null && staff.activeDepartmentCount(id) == 0)
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_DEPARTMENT", "Bộ phận không còn hiệu lực");
    }

    private Map<String, Object> snapshot(StaffProfile s) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("fullName", s.fullName());
        values.put("position", s.position());
        values.put("specialty", s.specialty());
        values.put("startDate", s.startDate());
        values.put("phoneNumber", s.phoneNumber());
        values.put("email", s.email());
        values.put("workFloorId", s.workFloorId());
        return values;
    }

    private void audit(String action, StaffProfile before, StaffProfile after) {
        audit.write(AuditLogEntry.builder()
                .action(new AuditAction(action, false))
                .entity("M09.STAFF", after.id())
                .before(before == null ? null : snapshot(before))
                .after(snapshot(after))
                .details(Map.of("permissionBasis", "ROLE"))
                .build());
    }
}
