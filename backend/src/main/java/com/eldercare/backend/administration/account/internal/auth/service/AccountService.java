package com.eldercare.backend.administration.account.internal.auth.service;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.dto.AccountStatus;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.AccountView;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.StaffAccountCredentials;
import com.eldercare.backend.administration.account.api.spi.AssignmentApi;
import com.eldercare.backend.administration.account.api.spi.AssignmentKind;
import com.eldercare.backend.administration.account.api.spi.AssignmentView;
import com.eldercare.backend.administration.account.api.spi.DutyApi;
import com.eldercare.backend.administration.account.api.spi.FamilyRelationshipApi;
import com.eldercare.backend.administration.account.api.spi.PasswordResetSmsPort;
import com.eldercare.backend.administration.account.api.spi.PhoneNumbers;
import com.eldercare.backend.administration.account.api.spi.ResidencyEndApi;
import com.eldercare.backend.administration.account.api.spi.ResidentProfileApi;
import com.eldercare.backend.administration.account.api.spi.ResidentProfileView;
import com.eldercare.backend.administration.account.api.spi.StaffProfileApi;
import com.eldercare.backend.administration.account.api.spi.StaffStatus;
import com.eldercare.backend.administration.account.internal.auth.domain.AccountAuditActions;
import com.eldercare.backend.administration.account.internal.auth.domain.LoginRules;
import com.eldercare.backend.administration.account.internal.domain.Account;
import com.eldercare.backend.administration.account.internal.domain.DeviceBinding;
import com.eldercare.backend.administration.account.internal.persistence.AccountStore;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.administration.auditlog.api.dto.Basis;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.data.BusinessCommand;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.web.VersionEtag;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Fallback;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tài khoản nhân viên (002 T031, T032; data-model mục 2 bảng chuyển trạng thái; FR-001 → FR-013): tạo, khóa, mở khóa,
 * cấp lại mật khẩu, khóa kèm Nghỉ việc; mỗi chuyển thêm một dòng lịch sử, rời Hoạt động thì kết thúc mọi phiên trong
 * cùng transaction, ghi nhật ký; mật khẩu không vào nhật ký. Lệnh trên tài khoản nhân viên chỉ Quản lý viện (Hành chính
 * có quyền dòng "Tài khoản, phân quyền, tham số" chỉ với tài khoản người thân, chú thích ¹²; tài khoản người thân ở US6).
 * {@code @Fallback}: bản giả {@code AccountApi} của test 000 vẫn thắng.
 */
@Service
@Fallback
public class AccountService implements AccountApi {

    static final Set<Role> STAFF_ROLES = EnumSet.of(
            Role.NURSING_HOME_MANAGER,
            Role.FLOOR_MANAGER,
            Role.DOCTOR,
            Role.NURSING_STAFF,
            Role.CAREGIVER,
            Role.KITCHEN_STAFF,
            Role.OFFICE_STAFF,
            Role.ACCOUNTANT);
    private static final int PAGE_SIZE = 50;
    static final Set<String> RESIDENT_CONSENT_METHODS = Set.of("REQUESTED", "AGREED");
    static final String RESIDENCY_ENDED = "RESIDENT_RESIDENCY_ENDED";

    private final AccountStore store;
    private final BusinessTime time;
    private final ObjectProvider<CurrentUser> currentUser;
    private final PasswordEncoder passwords;
    private final AuditLogApi auditLog;
    // ObjectProvider: 008 cài; trước đó chỉ test khai bản giả
    private final ObjectProvider<StaffProfileApi> staffProfiles;
    private final ObjectProvider<PasswordResetSmsPort> sms;
    private final ObjectProvider<DutyApi> duties;
    private final ObjectProvider<FamilyRelationshipApi> familyRelationships;
    private final ObjectProvider<AssignmentApi> assignments;
    private final ObjectProvider<ResidencyEndApi> residencyEnds;
    private final ObjectProvider<ResidentProfileApi> residentProfiles;
    private final ParameterApi parameters;
    private final ResidentDevices devices;

    AccountService(
            AccountStore store,
            BusinessTime time,
            ObjectProvider<CurrentUser> currentUser,
            PasswordEncoder passwords,
            AuditLogApi auditLog,
            ObjectProvider<StaffProfileApi> staffProfiles,
            ObjectProvider<DutyApi> duties,
            ObjectProvider<FamilyRelationshipApi> familyRelationships,
            ObjectProvider<AssignmentApi> assignments,
            ObjectProvider<ResidencyEndApi> residencyEnds,
            ObjectProvider<ResidentProfileApi> residentProfiles,
            ParameterApi parameters,
            ResidentDevices devices,
            ObjectProvider<PasswordResetSmsPort> sms) {
        this.sms = sms;
        this.store = store;
        this.time = time;
        this.currentUser = currentUser;
        this.passwords = passwords;
        this.auditLog = auditLog;
        this.staffProfiles = staffProfiles;
        this.duties = duties;
        this.familyRelationships = familyRelationships;
        this.assignments = assignments;
        this.residencyEnds = residencyEnds;
        this.residentProfiles = residentProfiles;
        this.parameters = parameters;
        this.devices = devices;
    }

    /** Tài khoản kèm vai trò đang gán và lệnh người xem được phép (FR-042). */
    public record AccountDetails(
            Account account, Set<Role> roles, List<String> allowedCommands, DeviceBinding boundDevice) {}

    /**
     * Tài khoản vừa tạo và mật khẩu tạm (chỉ trả một lần). {@code linkedToExistingAccount}: hồ sơ được gắn vào tài khoản
     * có sẵn của cùng người (cùng số điện thoại, Q-462), không có mật khẩu tạm, người dùng đăng nhập bằng mật khẩu cũ.
     */
    public record Created(AccountDetails details, String temporaryPassword, boolean linkedToExistingAccount) {

        public Created(AccountDetails details, String temporaryPassword) {
            this(details, temporaryPassword, false);
        }
    }

    public record Page(List<AccountDetails> items, String nextCursor) {}

    /** Lệnh trên tài khoản nhân viên chỉ Quản lý viện (FR-004, FR-011, BR-M15-04). */
    public static void requireManager(CurrentUser user) {
        if (!user.roles().contains(Role.NURSING_HOME_MANAGER)) {
            throw new PermissionDeniedException(
                    "PERMISSION_DENIED", "Chỉ Quản lý viện thực hiện lệnh này", Map.of("failedLayer", "ROLE"));
        }
    }

    // --- Lệnh -------------------------------------------------------------------------------------------------

    @BusinessCommand(requiresReason = false)
    @RequiresPermission(function = Function.ACCOUNT_PERMISSION_PARAMETER, operation = Operation.CREATE)
    @Transactional
    public Created createStaff(long staffId, List<Role> roles) {
        CurrentUser user = currentUser.getObject();
        requireManager(user);
        if (roles.isEmpty() || !STAFF_ROLES.containsAll(roles)) {
            throw new ConditionNotMetException(
                    List.of(new UnmetCondition("FR-003", "Tài khoản nhân viên cần ít nhất một vai trò nhân viên")));
        }
        StaffProfileApi profiles = staffProfiles.getObject();
        if (store.byStaff(staffId).isPresent()) {
            throw conflict("PROFILE_ALREADY_HAS_ACCOUNT", "Hồ sơ nhân viên đã có tài khoản (FR-002)");
        }
        if (profiles.status(staffId, time.today()) == StaffStatus.RESIGNED) {
            throw conflict("STAFF_RESIGNED", "Nhân viên đã nghỉ việc (FR-004)");
        }
        if (profiles.positionRole(staffId).isEmpty()) {
            throw conflict("POSITION_NOT_SYSTEM_USER", "Chức danh không dùng hệ thống (FR-004a)");
        }
        // Q-462: số trùng tài khoản người thân của cùng người thì gắn vào tài khoản đó; trùng tài khoản khác thì từ
        // chối
        List<Account> sharing =
                profiles.phoneNumber(staffId).map(this::accountsWithPhone).orElse(List.of());
        if (!sharing.isEmpty()) {
            Account target = sharing.getFirst();
            if (sharing.size() > 1 || target.staffId() != null || target.type() != AccountType.FAMILY_MEMBER) {
                throw phoneInUse();
            }
            return linkStaff(target, staffId, roles, user);
        }
        // Q-493 (FR-001a): tên đăng nhập do hệ thống sinh (màn Tài khoản, tạo kèm hồ sơ, import của 008)
        String username = generatedUsername(profiles.phoneNumber(staffId), "nv-" + staffId);
        String temporaryPassword = TemporaryPasswords.generate();
        long accountId;
        try {
            accountId = store.insertStaff(staffId, username, passwords.encode(temporaryPassword), user.accountId());
        } catch (DuplicateKeyException e) {
            throw new ConditionNotMetException(List.of(new UnmetCondition("FR-001", "Tên đăng nhập đã được dùng")));
        }
        store.history(accountId, AccountStatus.ACTIVE, null, user.accountId());
        for (Role role : roles) {
            store.addRole(accountId, role, user.accountId(), "Tạo tài khoản");
        }
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("username", username);
        after.put("type", AccountType.STAFF.name());
        after.put("staffId", staffId);
        after.put("status", AccountStatus.ACTIVE.name());
        after.put("roles", roles.stream().map(Role::code).sorted().toList());
        auditLog.write(AuditLogEntry.builder()
                .action(AccountAuditActions.ACCOUNT_CREATED)
                .entity(AccountAuditActions.ENTITY, accountId)
                .after(after)
                .build());
        return new Created(details(store.find(accountId).orElseThrow(), user), temporaryPassword);
    }

    /**
     * Tạo tài khoản người thân (002 T069; FR-050 → FR-052; US6 #8): Hành chính hoặc Quản lý viện; xác minh danh tính
     * không bắt buộc khi tạo (chủ dự án 2026-12-01), có gửi thì vẫn kiểm và nhật ký ghi cách xác minh, không ghi số; hồ
     * sơ có ít nhất một quan hệ Hiệu lực với người cao tuổi chưa ở trạng thái cuối; vai trò duy nhất Người thân; buộc đổi
     * mật khẩu.
     */
    @BusinessCommand(requiresReason = false)
    @RequiresPermission(function = Function.ACCOUNT_PERMISSION_PARAMETER, operation = Operation.CREATE)
    @Transactional
    public Created createFamily(
            long familyMemberId, String verificationMethod, String idDocumentNumber, String calledPhoneNumber) {
        CurrentUser user = currentUser.getObject();
        requireFamilyAccountOperator(user);
        if (verificationMethod != null) {
            requireVerification(familyMemberId, verificationMethod, idDocumentNumber, calledPhoneNumber);
        }
        Optional<Account> existing = store.byFamilyMember(familyMemberId);
        if (existing.isPresent()
                && !(existing.get().staffId() != null
                        && existing.get().status() != AccountStatus.LOCKED
                        && !store.roles(existing.get().id()).contains(Role.FAMILY_MEMBER))) {
            throw conflict("PROFILE_ALREADY_HAS_ACCOUNT", "Hồ sơ người thân đã có tài khoản");
        }
        ResidencyEndApi ends = residencyEnds.getIfAvailable();
        boolean related = familyRelationships.getObject().active(familyMemberId).stream()
                .anyMatch(
                        r -> ends == null || ends.finalStatusAt(r.residentId()).isEmpty());
        if (!related) {
            throw conflict(
                    "RELATIONSHIP_ENDED",
                    "Người thân không có quan hệ với người cao tuổi chưa ở trạng thái cuối (FR-050)");
        }
        // Q-462: tài khoản gộp đã mất phần người thân (hết quan hệ) có quan hệ mới thì lấy lại vai trò Người thân
        if (existing.isPresent()) {
            return linkFamily(existing.get(), familyMemberId, user, verificationMethod);
        }
        // Q-462: số trùng tài khoản nhân viên của cùng người thì gắn vào tài khoản đó; trùng tài khoản khác thì từ chối
        List<Account> sharing = familyRelationships
                .getObject()
                .registeredPhoneNumber(familyMemberId)
                .map(this::accountsWithPhone)
                .orElse(List.of());
        if (!sharing.isEmpty()) {
            Account target = sharing.getFirst();
            if (sharing.size() > 1 || target.type() != AccountType.STAFF || target.familyMemberId() != null) {
                throw phoneInUse();
            }
            return linkFamily(target, familyMemberId, user, verificationMethod);
        }
        String username = generatedUsername(
                familyRelationships.getObject().registeredPhoneNumber(familyMemberId), "nt-" + familyMemberId);
        String temporaryPassword = TemporaryPasswords.generate();
        long accountId;
        try {
            accountId =
                    store.insertFamily(familyMemberId, username, passwords.encode(temporaryPassword), user.accountId());
        } catch (DuplicateKeyException e) {
            throw new ConditionNotMetException(List.of(new UnmetCondition("FR-001", "Tên đăng nhập đã được dùng")));
        }
        store.history(accountId, AccountStatus.ACTIVE, null, user.accountId());
        store.addRole(accountId, Role.FAMILY_MEMBER, user.accountId(), "Tạo tài khoản");
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("username", username);
        after.put("type", AccountType.FAMILY_MEMBER.name());
        after.put("familyMemberId", familyMemberId);
        after.put("status", AccountStatus.ACTIVE.name());
        after.put("roles", List.of(Role.FAMILY_MEMBER.code()));
        auditLog.write(AuditLogEntry.builder()
                .action(AccountAuditActions.ACCOUNT_CREATED)
                .entity(AccountAuditActions.ENTITY, accountId)
                .after(after)
                .details(verificationDetails(verificationMethod))
                .build());
        return new Created(details(store.find(accountId).orElseThrow(), user), temporaryPassword);
    }

    /**
     * Tạo tài khoản người cao tuổi (002 T091; FR-067, FR-068; US8 #1): Hành chính hoặc Quản lý viện; người cao tuổi Đang
     * lưu trú, chưa có tài khoản; xác nhận của chính người cao tuổi không bắt buộc (chủ dự án 2026-12-01), có gửi thì
     * nhật ký ghi cách xác nhận và nhân viên đã nghe; vai trò duy nhất AC-16 (phạm vi chính mình).
     */
    @BusinessCommand(requiresReason = false)
    @RequiresPermission(function = Function.RESIDENT_ACCOUNT, operation = Operation.CREATE)
    @Transactional
    public Created createResident(long residentId, String consentMethod, Long consentWithStaffId) {
        CurrentUser user = currentUser.getObject();
        if (!user.roles().contains(Role.NURSING_HOME_MANAGER) && !user.roles().contains(Role.OFFICE_STAFF)) {
            throw new PermissionDeniedException(
                    "PERMISSION_DENIED",
                    "Chỉ Hành chính, Quản lý viện tạo tài khoản người cao tuổi",
                    Map.of("failedLayer", "ROLE"));
        }
        // Chủ dự án 2026-12-01: xác nhận không còn bắt buộc khi tạo (FR-067); có gửi thì cách phải hợp lệ và ghi nhật
        // ký
        if (consentMethod != null && !RESIDENT_CONSENT_METHODS.contains(consentMethod)) {
            throw new InvalidValueException("Cách xác nhận của người cao tuổi không hợp lệ (FR-067)");
        }
        ResidentProfileView profile =
                residentProfiles.getObject().profile(residentId).orElseThrow(NotFoundException::new);
        if (store.byResident(residentId).isPresent()) {
            throw conflict("ALREADY_HAS_ACCOUNT", "Người cao tuổi đã có tài khoản (FR-067)");
        }
        if (!profile.inResidence()) {
            throw conflict("NOT_IN_RESIDENCE", "Người cao tuổi không ở trạng thái Đang lưu trú (FR-067)");
        }
        // Q-493 (FR-001a, FR-067): tên là mã hồ sơ viết thường; mật khẩu tạm hiện một lần, buộc đổi khi đăng nhập bằng
        // mật khẩu, hết hiệu lực khi đăng nhập bằng mã QR (FR-006)
        String username =
                generatedUsername(Optional.empty(), profile.profileCode().toLowerCase(Locale.ROOT));
        String temporaryPassword = TemporaryPasswords.generate();
        long accountId;
        try {
            accountId =
                    store.insertResident(residentId, username, passwords.encode(temporaryPassword), user.accountId());
        } catch (DuplicateKeyException e) {
            throw new ConditionNotMetException(List.of(new UnmetCondition("FR-001", "Tên đăng nhập đã được dùng")));
        }
        store.history(accountId, AccountStatus.ACTIVE, null, user.accountId());
        store.addRole(accountId, Role.RESIDENT, user.accountId(), "Tạo tài khoản");
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("username", username);
        after.put("type", AccountType.RESIDENT.name());
        after.put("residentId", residentId);
        after.put("status", AccountStatus.ACTIVE.name());
        after.put("roles", List.of(Role.RESIDENT.code()));
        Map<String, Object> consentDetails = new LinkedHashMap<>();
        if (consentMethod != null) consentDetails.put("consentMethod", consentMethod);
        if (consentWithStaffId != null) consentDetails.put("consentWithStaffId", consentWithStaffId);
        auditLog.write(AuditLogEntry.builder()
                .action(AccountAuditActions.ACCOUNT_CREATED)
                .entity(AccountAuditActions.ENTITY, accountId)
                .after(after)
                .details(consentDetails)
                .build());
        return new Created(details(store.find(accountId).orElseThrow(), user), temporaryPassword);
    }

    /**
     * Tên đăng nhập tự sinh (Q-493, FR-001a): khóa so số của {@code phoneNumber} (BR-M15-26), không có số hợp lệ thì
     * {@code fallback}; tên đã có thì thêm hậu tố {@code -2}, {@code -3}…
     */
    private String generatedUsername(Optional<String> phoneNumber, String fallback) {
        String base = phoneNumber.flatMap(PhoneNumbers::key).orElse(fallback);
        List<String> candidates = new ArrayList<>();
        candidates.add(base);
        for (int n = 2; n <= 50; n++) {
            candidates.add(base + "-" + n);
        }
        Set<String> taken = store.existingUsernames(candidates);
        return candidates.stream()
                .filter(c -> !taken.contains(c))
                .findFirst()
                .orElseThrow(() -> new ConditionNotMetException(
                        List.of(new UnmetCondition("FR-001a", "Không sinh được tên đăng nhập chưa dùng"))));
    }

    @BusinessCommand
    @RequiresPermission(function = Function.ACCOUNT_PERMISSION_PARAMETER, operation = Operation.UPDATE)
    @Transactional
    public AccountDetails lock(long accountId, String ifMatch, Reason reason, Long replacementDepartmentLead) {
        CurrentUser user = currentUser.getObject();
        requireManager(user);
        Account account = store.lock(accountId).orElseThrow(NotFoundException::new);
        requireNotResident(account);
        VersionEtag.requireMatch(ifMatch, account.version(), details(account, user));
        if (account.status() == AccountStatus.LOCKED) {
            throw conflict("INVALID_STATE", "Tài khoản đã khóa");
        }
        if (account.status() == AccountStatus.ACTIVE
                && store.roles(accountId).contains(Role.NURSING_HOME_MANAGER)
                && store.otherActiveManagers(accountId) == 0) {
            throw conflict("NO_MANAGER_LEFT", "Viện phải còn ít nhất một Quản lý viện Hoạt động (FR-012)");
        }
        if (account.staffId() != null && duties.getObject().isDepartmentLead(account.staffId())) {
            if (replacementDepartmentLead == null) {
                throw conflict(
                        "REPLACEMENT_LEAD_REQUIRED", "Người này đang là Phụ trách bộ phận, cần người thay (Q-292)");
            }
            duties.getObject().replaceDepartmentLead(account.staffId(), replacementDepartmentLead, reason);
        }
        store.changeStatus(accountId, AccountStatus.LOCKED, "MANUAL", user.accountId());
        store.endSessions(accountId, "ACCOUNT_LEFT_ACTIVE");
        auditLog.write(AuditLogEntry.builder()
                .action(AccountAuditActions.ACCOUNT_LOCKED)
                .entity(AccountAuditActions.ENTITY, accountId)
                .before(Map.of("status", account.status().name()))
                .after(Map.of("status", AccountStatus.LOCKED.name(), "lockCause", "MANUAL"))
                .reason(reason)
                .build());
        return details(store.find(accountId).orElseThrow(), user);
    }

    /**
     * Mở khóa tài khoản Đã khóa; từ chối khi nguyên nhân khóa tự động còn (FR-011): Nghỉ việc mà hồ sơ vẫn Nghỉ việc;
     * hết hạn sau kết thúc lưu trú, hết quan hệ mà người thân vẫn không còn người cao tuổi nào trong phạm vi (CHK025).
     */
    @BusinessCommand
    @RequiresPermission(function = Function.ACCOUNT_PERMISSION_PARAMETER, operation = Operation.UPDATE)
    @Transactional
    public AccountDetails unlock(long accountId, String ifMatch, Reason reason) {
        CurrentUser user = currentUser.getObject();
        requireManager(user);
        Account account = store.lock(accountId).orElseThrow(NotFoundException::new);
        requireNotResident(account);
        VersionEtag.requireMatch(ifMatch, account.version(), details(account, user));
        if (account.status() != AccountStatus.LOCKED) {
            throw conflict("INVALID_STATE", "Chỉ mở khóa tài khoản Đã khóa");
        }
        boolean causeRemains = switch (account.lockCause()) {
            case "MANUAL" -> false;
            case "RESIGNATION" ->
                staffProfiles.getObject().status(account.staffId(), time.today()) == StaffStatus.RESIGNED;
            case "EXPIRED_AFTER_RESIDENCY_END", "RELATIONSHIP_ENDED" -> !stillRelated(account.familyMemberId());
            default -> true;
        };
        if (causeRemains) {
            throw conflict("LOCK_CAUSE_STILL_EXISTS", "Nguyên nhân khóa tự động vẫn còn (FR-011)");
        }
        store.changeStatus(accountId, AccountStatus.ACTIVE, null, user.accountId());
        auditLog.write(AuditLogEntry.builder()
                .action(AccountAuditActions.ACCOUNT_UNLOCKED)
                .entity(AccountAuditActions.ENTITY, accountId)
                .before(Map.of("status", AccountStatus.LOCKED.name(), "lockCause", account.lockCause()))
                .after(Map.of("status", AccountStatus.ACTIVE.name()))
                .reason(reason)
                .build());
        return details(store.find(accountId).orElseThrow(), user);
    }

    /**
     * Cấp lại mật khẩu (FR-006): tài khoản nhân viên chỉ Quản lý viện; tài khoản người thân Hành chính hoặc Quản lý
     * viện, kèm xác minh danh tính, nhật ký ghi cách xác minh (FR-051, FR-052). Hành chính với tài khoản khác: 404 chung.
     * Tài khoản người cao tuổi: Hành chính, Quản lý viện, bắt buộc xác nhận của chính người đó (FR-051a).
     */
    @BusinessCommand
    @RequiresPermission(function = Function.ACCOUNT_PERMISSION_PARAMETER, operation = Operation.UPDATE)
    @Transactional
    public String resetPassword(
            long accountId,
            Reason reason,
            String verificationMethod,
            String idDocumentNumber,
            String calledPhoneNumber,
            String consentMethod,
            Long consentWithStaffId) {
        CurrentUser user = currentUser.getObject();
        requireFamilyAccountOperator(user);
        Account account = store.lock(accountId).orElseThrow(NotFoundException::new);
        boolean family = account.type() == AccountType.FAMILY_MEMBER;
        boolean resident = account.type() == AccountType.RESIDENT;
        if (!family && !resident && !user.roles().contains(Role.NURSING_HOME_MANAGER)) {
            throw new NotFoundException();
        }
        if (resident && (consentMethod == null || consentWithStaffId == null)) {
            throw new InvalidValueException(
                    "Cần xác nhận của chính người cao tuổi: cách và nhân viên đã nghe (FR-051a)");
        }
        if (family) {
            requireVerification(account.familyMemberId(), verificationMethod, idDocumentNumber, calledPhoneNumber);
        }
        String temporaryPassword = TemporaryPasswords.generate();
        store.resetPassword(accountId, passwords.encode(temporaryPassword));
        AuditLogEntry.Builder entry = AuditLogEntry.builder()
                .action(AccountAuditActions.PASSWORD_RESET)
                .entity(AccountAuditActions.ENTITY, accountId)
                .after(Map.of("mustChangePassword", true))
                .reason(reason);
        if (family) {
            entry.details(Map.of("verificationMethod", verificationMethod));
        }
        if (resident) {
            entry.details(Map.of("consentMethod", consentMethod, "consentWithStaffId", consentWithStaffId));
        }
        auditLog.write(entry.build());
        return temporaryPassword;
    }

    /**
     * Mở khóa sớm tài khoản Khóa tạm (FR-019c; bảng trạng thái FR-007): Quản lý viện; Trưởng tầng được giao tầng, hoặc
     * Người phụ trách ca của tầng trong ca, với nhân viên có phân công cùng tầng trong ca đang diễn ra. Lý do và xác
     * minh trực tiếp bắt buộc; bộ đếm sai về 0; nhật ký ghi căn cứ. Quyền tự kiểm vì phụ thuộc phân công lúc chạy
     * ({@code RequiresPermissionArchTest.SELF_CHECKED}).
     */
    @BusinessCommand
    @Transactional
    public AccountDetails earlyUnlock(long accountId, String ifMatch, Reason reason, Boolean verifiedInPerson) {
        CurrentUser user = currentUser.getObject();
        if (!Boolean.TRUE.equals(verifiedInPerson)) {
            throw new InvalidValueException("Cần xác minh trực tiếp người dùng trước khi mở khóa sớm (FR-019c)");
        }
        Account account = store.lock(accountId).orElseThrow(NotFoundException::new);
        String authority = earlyUnlockAuthority(user, account);
        VersionEtag.requireMatch(ifMatch, account.version(), details(account, user));
        if (LoginRules.effective(account.status(), account.lockedUntil(), time.now())
                != AccountStatus.TEMPORARILY_LOCKED) {
            throw conflict("INVALID_STATE", "Chỉ mở khóa sớm tài khoản đang Khóa tạm");
        }
        store.changeStatus(accountId, AccountStatus.ACTIVE, null, user.accountId());
        store.resetFailedLogins(accountId);
        auditLog.write(AuditLogEntry.builder()
                .action(AccountAuditActions.ACCOUNT_EARLY_UNLOCKED)
                .entity(AccountAuditActions.ENTITY, accountId)
                .before(Map.of("status", AccountStatus.TEMPORARILY_LOCKED.name()))
                .after(Map.of("status", AccountStatus.ACTIVE.name()))
                .reason(reason)
                .details(Map.of("authority", authority, "verifiedInPerson", true))
                .build());
        return details(store.find(accountId).orElseThrow(), user);
    }

    /**
     * Kích hoạt lại tài khoản người thân Không hoạt động (FR-011, FR-051, FR-052; bảng trạng thái FR-007): Hành chính
     * hoặc Quản lý viện; cách xác minh bắt buộc, gọi lại phải đúng số đã đăng ký; người thân còn quan hệ Hiệu lực với
     * người cao tuổi chưa ở trạng thái cuối hoặc chưa quá CFG-M01-04; buộc đổi mật khẩu.
     */
    @BusinessCommand
    @RequiresPermission(function = Function.ACCOUNT_PERMISSION_PARAMETER, operation = Operation.UPDATE)
    @Transactional
    public AccountDetails reactivate(
            long accountId,
            String ifMatch,
            Reason reason,
            String verificationMethod,
            String idDocumentNumber,
            String calledPhoneNumber) {
        CurrentUser user = currentUser.getObject();
        requireFamilyAccountOperator(user);
        if (verificationMethod == null) {
            throw new InvalidValueException("Cần ghi cách xác minh (FR-052)");
        }
        Account account = store.lock(accountId).orElseThrow(NotFoundException::new);
        if (!user.roles().contains(Role.NURSING_HOME_MANAGER) && account.type() != AccountType.FAMILY_MEMBER) {
            throw new NotFoundException();
        }
        VersionEtag.requireMatch(ifMatch, account.version(), details(account, user));
        if (account.type() != AccountType.FAMILY_MEMBER || account.status() != AccountStatus.INACTIVE) {
            throw conflict("INVALID_STATE", "Chỉ kích hoạt lại tài khoản người thân Không hoạt động");
        }
        requireVerification(account.familyMemberId(), verificationMethod, idDocumentNumber, calledPhoneNumber);
        if (!stillRelated(account.familyMemberId())) {
            throw conflict("RELATIONSHIP_ENDED", "Người thân không còn quan hệ Hiệu lực với người cao tuổi (FR-011)");
        }
        store.changeStatus(accountId, AccountStatus.ACTIVE, null, user.accountId());
        store.requirePasswordChange(accountId);
        auditLog.write(AuditLogEntry.builder()
                .action(AccountAuditActions.ACCOUNT_REACTIVATED)
                .entity(AccountAuditActions.ENTITY, accountId)
                .before(Map.of("status", AccountStatus.INACTIVE.name()))
                .after(Map.of("status", AccountStatus.ACTIVE.name(), "mustChangePassword", true))
                .reason(reason)
                .details(Map.of("verificationMethod", verificationMethod))
                .build());
        return details(store.find(accountId).orElseThrow(), user);
    }

    /** Căn cứ mở khóa sớm của người dùng với tài khoản (FR-019c); không đủ thì từ chối. */
    /** Ứng viên mở khóa sớm của màn app nhân viên (FR-019c): id, họ tên, khóa tới, phiên bản cho {@code If-Match}. */
    public record EarlyUnlockCandidate(long accountId, String fullName, Instant lockedUntil, long version) {}

    /**
     * Tài khoản nhân viên đang Khóa tạm mà người dùng được mở khóa sớm theo cùng luật của lệnh (FR-019c): Quản lý viện
     * thấy mọi tài khoản; Trưởng tầng, Người phụ trách ca thấy người cùng tầng và ca; người khác nhận danh sách trống.
     */
    @Transactional(readOnly = true)
    public List<EarlyUnlockCandidate> earlyUnlockCandidates() {
        CurrentUser user = currentUser.getObject();
        return store.temporarilyLockedStaff(time.now()).stream()
                .filter(a -> authority(user, a).isPresent())
                .map(a -> new EarlyUnlockCandidate(a.id(), fullName(a.id()).orElse(null), a.lockedUntil(), a.version()))
                .toList();
    }

    private String earlyUnlockAuthority(CurrentUser user, Account account) {
        return authority(user, account)
                .orElseThrow(() -> new PermissionDeniedException(
                        "PERMISSION_DENIED",
                        "Chỉ Quản lý viện, Trưởng tầng hoặc Người phụ trách ca cùng tầng và ca mở khóa sớm (FR-019c)",
                        Map.of("failedLayer", "SCOPE")));
    }

    private Optional<String> authority(CurrentUser user, Account account) {
        if (user.roles().contains(Role.NURSING_HOME_MANAGER)) {
            return Optional.of(Role.NURSING_HOME_MANAGER.name());
        }
        AssignmentApi api = assignments.getIfAvailable();
        if (account.type() == AccountType.STAFF && user.staffId().isPresent() && api != null) {
            Instant now = time.now();
            List<AssignmentView> targetShifts = api.activeAt(account.staffId(), now).stream()
                    .filter(a -> a.floorAreaId() != null && a.shiftId() != null)
                    .toList();
            for (AssignmentView mine : api.activeAt(user.staffId().get(), now)) {
                for (AssignmentView theirs : targetShifts) {
                    if (!theirs.floorAreaId().equals(mine.floorAreaId())) {
                        continue;
                    }
                    if (mine.kind() == AssignmentKind.SHIFT_LEAD
                            && theirs.shiftId().equals(mine.shiftId())) {
                        return Optional.of(AssignmentKind.SHIFT_LEAD.name());
                    }
                    if (mine.kind() == AssignmentKind.FLOOR_MANAGER
                            && user.roles().contains(Role.FLOOR_MANAGER)) {
                        return Optional.of(AssignmentKind.FLOOR_MANAGER.name());
                    }
                }
            }
        }
        return Optional.empty();
    }

    /** Lệnh trên tài khoản người thân: Hành chính hoặc Quản lý viện (FR-051, chú thích ¹²). */
    private static void requireFamilyAccountOperator(CurrentUser user) {
        if (!user.roles().contains(Role.NURSING_HOME_MANAGER) && !user.roles().contains(Role.OFFICE_STAFF)) {
            throw new PermissionDeniedException(
                    "PERMISSION_DENIED",
                    "Chỉ Hành chính, Quản lý viện thao tác tài khoản người thân",
                    Map.of("failedLayer", "ROLE"));
        }
    }

    /**
     * Xác minh danh tính trước khi tạo, cấp lại mật khẩu, kích hoạt lại tài khoản người thân (FR-052): thiếu thì 422;
     * gọi lại phải đúng số đã đăng ký trong hồ sơ người thân, có mặt phải ghi số giấy tờ, không thì 409.
     */
    private void requireVerification(
            long familyMemberId, String method, String idDocumentNumber, String calledPhoneNumber) {
        if (method == null) {
            throw new InvalidValueException("Cần ghi cách xác minh (FR-052)");
        }
        boolean verified = switch (method) {
            case "CALLBACK_REGISTERED_NUMBER" ->
                calledPhoneNumber != null
                        && familyRelationships
                                .getObject()
                                .registeredPhoneNumber(familyMemberId)
                                .map(n -> digits(n).equals(digits(calledPhoneNumber)))
                                .orElse(false);
            case "IN_PERSON_ID_DOCUMENT" -> idDocumentNumber != null && !idDocumentNumber.isBlank();
            default -> false;
        };
        if (!verified) {
            throw conflict("INVALID_VERIFICATION", "Xác minh không hợp lệ: phải gọi lại đúng số đã đăng ký (FR-052)");
        }
    }

    /** Gắn hồ sơ nhân viên vào tài khoản người thân của cùng người, thêm các vai trò nhân viên (Q-462). */
    private Created linkStaff(Account found, long staffId, List<Role> roles, CurrentUser user) {
        Account account = store.lock(found.id()).orElseThrow();
        reopenForNewPart(account, user.accountId());
        store.linkStaff(account.id(), staffId);
        for (Role role : roles) {
            store.addRole(account.id(), role, user.accountId(), "Gắn hồ sơ nhân viên (Q-462)");
        }
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("type", AccountType.STAFF.name());
        after.put("staffId", staffId);
        after.put(
                "roles",
                store.roles(account.id()).stream().map(Role::code).sorted().toList());
        auditLog.write(AuditLogEntry.builder()
                .action(AccountAuditActions.ACCOUNT_PROFILE_LINKED)
                .entity(AccountAuditActions.ENTITY, account.id())
                .before(Map.of("type", account.type().name()))
                .after(after)
                .build());
        return new Created(details(store.find(account.id()).orElseThrow(), user), null, true);
    }

    /**
     * Gắn hồ sơ người thân vào tài khoản nhân viên của cùng người (hoặc trả lại vai trò Người thân cho tài khoản đã có
     * hồ sơ đó), thêm vai trò Người thân (Q-462); nhật ký ghi cách xác minh như khi tạo (FR-052).
     */
    private Created linkFamily(Account found, long familyMemberId, CurrentUser user, String verificationMethod) {
        Account account = store.lock(found.id()).orElseThrow();
        reopenForNewPart(account, user.accountId());
        if (account.familyMemberId() == null) {
            store.linkFamilyMember(account.id(), familyMemberId);
        } else {
            store.bumpPermissionVersion(account.id());
        }
        store.addRole(account.id(), Role.FAMILY_MEMBER, user.accountId(), "Gắn hồ sơ người thân (Q-462)");
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("familyMemberId", familyMemberId);
        after.put(
                "roles",
                store.roles(account.id()).stream().map(Role::code).sorted().toList());
        auditLog.write(AuditLogEntry.builder()
                .action(AccountAuditActions.ACCOUNT_PROFILE_LINKED)
                .entity(AccountAuditActions.ENTITY, account.id())
                .after(after)
                .details(verificationDetails(verificationMethod))
                .build());
        return new Created(details(store.find(account.id()).orElseThrow(), user), null, true);
    }

    /** Chi tiết nhật ký khi tạo, gắn tài khoản người thân: có cách xác minh thì ghi, không có thì để trống. */
    private static Map<String, Object> verificationDetails(String verificationMethod) {
        return verificationMethod == null ? Map.of() : Map.of("verificationMethod", verificationMethod);
    }

    /**
     * Tài khoản Đã khóa vì mất phần cũ (nghỉ việc, hết quan hệ) nhận phần mới thì Hoạt động lại và bỏ vai trò của phần
     * cũ; khóa vì lý do khác thì 409 {@code ACCOUNT_LOCKED}, mở khóa trước (Q-462).
     */
    private void reopenForNewPart(Account account, long actorId) {
        if (account.status() != AccountStatus.LOCKED) {
            return;
        }
        switch (String.valueOf(account.lockCause())) {
            case "RESIGNATION" -> {
                for (Role role : store.roles(account.id())) {
                    if (role != Role.FAMILY_MEMBER) {
                        store.closeRole(account.id(), role);
                    }
                }
            }
            case "RELATIONSHIP_ENDED", "EXPIRED_AFTER_RESIDENCY_END" ->
                store.closeRole(account.id(), Role.FAMILY_MEMBER);
            default ->
                throw conflict(
                        "ACCOUNT_LOCKED", "Tài khoản cùng số điện thoại đang bị khóa; cần mở khóa trước (Q-462)");
        }
        store.changeStatus(account.id(), AccountStatus.ACTIVE, null, actorId);
    }

    /**
     * Tài khoản (nhân viên, người thân) có hồ sơ mang số cùng khóa so số với {@code phoneNumber} ({@link PhoneNumbers};
     * Q-462); số không hợp lệ thì rỗng. Tài khoản đã gộp không còn liên kết hồ sơ nên không có ở đây.
     */
    private List<Account> accountsWithPhone(String phoneNumber) {
        Optional<String> key = PhoneNumbers.key(phoneNumber);
        if (key.isEmpty()) {
            return List.of();
        }
        Map<Long, Account> found = new LinkedHashMap<>();
        StaffProfileApi staff = staffProfiles.getIfAvailable();
        if (staff != null) {
            for (long staffId : staff.staffIdsWithPhone(key.get())) {
                store.byStaff(staffId).ifPresent(a -> found.put(a.id(), a));
            }
        }
        FamilyRelationshipApi family = familyRelationships.getIfAvailable();
        if (family != null) {
            for (long familyMemberId : family.familyMembersWithPhone(key.get())) {
                store.byFamilyMember(familyMemberId).ifPresent(a -> found.put(a.id(), a));
            }
        }
        return List.copyOf(found.values());
    }

    private void requirePhoneFree(String phoneNumber, long ownerAccountId) {
        if (accountsWithPhone(phoneNumber).stream().anyMatch(a -> a.id() != ownerAccountId)) {
            throw phoneInUse();
        }
    }

    private static BusinessException phoneInUse() {
        return conflict(
                "PHONE_IN_USE", "Số điện thoại đã thuộc tài khoản của người khác; một số chỉ đăng ký một tài khoản");
    }

    @Override
    public void requireStaffPhoneAvailable(long staffId, String phoneNumber) {
        store.byStaff(staffId).ifPresent(owner -> requirePhoneFree(phoneNumber, owner.id()));
    }

    @Override
    public void requireFamilyPhoneAvailable(long familyMemberId, String phoneNumber) {
        store.byFamilyMember(familyMemberId).ifPresent(owner -> requirePhoneFree(phoneNumber, owner.id()));
    }

    /** Điều kiện người thân của FR-011 (CHK025), dùng chung cho kích hoạt lại, mở khóa và khóa tự động (US6). */
    private boolean stillRelated(long familyMemberId) {
        ResidencyEndApi ends = residencyEnds.getIfAvailable();
        Instant now = time.now();
        Duration grace = parameters.read(ParameterCode.CFG_M01_04).asDuration();
        return familyRelationships.getObject().active(familyMemberId).stream()
                .anyMatch(r -> ends == null
                        || ends.finalStatusAt(r.residentId())
                                .map(at -> !at.plus(grace).isBefore(now))
                                .orElse(true));
    }

    private static String digits(String phone) {
        return phone.replaceAll("\\D", "");
    }

    // --- Đọc --------------------------------------------------------------------------------------------------

    /**
     * Chi tiết; người không phải Quản lý viện chỉ xem tài khoản người thân (FR-051) và người cao tuổi (A-15, A-16),
     * ngoài ra 404 chung.
     */
    @RequiresPermission(function = Function.ACCOUNT_PERMISSION_PARAMETER, operation = Operation.VIEW)
    public AccountDetails detail(long accountId) {
        CurrentUser user = currentUser.getObject();
        Account account = store.find(accountId).orElseThrow(NotFoundException::new);
        if (!user.roles().contains(Role.NURSING_HOME_MANAGER) && account.type() == AccountType.STAFF) {
            throw new NotFoundException();
        }
        return details(account, user);
    }

    @RequiresPermission(function = Function.ACCOUNT_PERMISSION_PARAMETER, operation = Operation.VIEW)
    public Page page(AccountType type, AccountStatus status, String q, String cursor) {
        CurrentUser user = currentUser.getObject();
        AccountType visibleType = user.roles().contains(Role.NURSING_HOME_MANAGER) ? type : AccountType.FAMILY_MEMBER;
        if (type != null && type != visibleType) {
            return new Page(List.of(), null);
        }
        Long after;
        try {
            after = cursor == null || cursor.isBlank() ? null : Long.valueOf(cursor);
        } catch (NumberFormatException e) {
            throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_VALUE", "Con trỏ trang không hợp lệ");
        }
        List<Account> rows = store.page(visibleType, status, q, after, PAGE_SIZE + 1);
        boolean more = rows.size() > PAGE_SIZE;
        List<Account> items = more ? rows.subList(0, PAGE_SIZE) : rows;
        return new Page(
                details(items, user), more ? String.valueOf(items.getLast().id()) : null);
    }

    private AccountDetails details(Account stored, CurrentUser user) {
        return details(
                stored,
                user,
                store.roles(stored.id()),
                store.hasCarePlanApprovalGrant(stored.id()),
                stored.type() == AccountType.RESIDENT
                        ? devices.active(stored.id())
                                .map(b -> new DeviceBinding(b.boundAt(), b.deviceId()))
                                .orElse(null)
                        : null);
    }

    /** Vai trò, quyền gán thêm, thiết bị gắn đọc một lần cho cả trang (NFR-03). */
    private List<AccountDetails> details(List<Account> accounts, CurrentUser user) {
        List<Long> ids = accounts.stream().map(Account::id).toList();
        Map<Long, Set<Role>> roles = store.roles(ids);
        Set<Long> granted = store.withCarePlanApprovalGrant(ids);
        var bindings = devices.active(accounts.stream()
                .filter(a -> a.type() == AccountType.RESIDENT)
                .map(Account::id)
                .toList());
        return accounts.stream()
                .map(a -> details(
                        a,
                        user,
                        roles.getOrDefault(a.id(), Set.of()),
                        granted.contains(a.id()),
                        Optional.ofNullable(bindings.get(a.id()))
                                .map(b -> new DeviceBinding(b.boundAt(), b.deviceId()))
                                .orElse(null)))
                .toList();
    }

    private AccountDetails details(
            Account stored, CurrentUser user, Set<Role> roles, boolean carePlanGrant, DeviceBinding binding) {
        Account account = displayed(stored);
        boolean manager = user.roles().contains(Role.NURSING_HOME_MANAGER);
        List<String> commands = new ArrayList<>();
        if (manager && account.type() == AccountType.STAFF) {
            commands.addAll(
                    account.status() == AccountStatus.LOCKED
                            ? List.of("unlock", "reset-password", "assign-role", "remove-role")
                            : List.of("lock", "reset-password", "assign-role", "remove-role"));
            if (account.status() == AccountStatus.TEMPORARILY_LOCKED) {
                commands.add("early-unlock");
            }
            // Điều chỉnh quyền (US7, FR-024, FR-025): gán thêm chỉ cho tài khoản đang có vai trò Điều dưỡng
            commands.addAll(List.of("restrict", "restore-permission"));
            if (carePlanGrant) {
                commands.add("revoke-care-plan-approval");
            } else if (roles.contains(Role.NURSING_STAFF)) {
                commands.add("grant-care-plan-approval");
            }
        }
        if (account.type() == AccountType.FAMILY_MEMBER) {
            if (manager) {
                commands.add(account.status() == AccountStatus.LOCKED ? "unlock" : "lock");
            }
            if (manager || user.roles().contains(Role.OFFICE_STAFF)) {
                commands.add("reset-password");
                if (account.status() == AccountStatus.INACTIVE) {
                    commands.add("reactivate");
                }
            }
        }
        DeviceBinding bound = null;
        if (account.type() == AccountType.RESIDENT) {
            bound = binding;
            if (manager || user.roles().contains(Role.OFFICE_STAFF)) {
                // Tài khoản đã khóa không tạo mã, không cấp lại mật khẩu (409 ACCOUNT_LOCKED); chỉ còn mở khóa
                boolean usable = account.status() != AccountStatus.LOCKED;
                if (usable) {
                    commands.add("login-qr-code");
                }
                if (bound != null) {
                    commands.add("unbind-device");
                }
                if (usable) {
                    commands.add("reset-password");
                }
                commands.add(account.status() == AccountStatus.LOCKED ? "unlock-resident" : "lock-resident");
            }
        }
        return new AccountDetails(account, roles, List.copyOf(commands), bound);
    }

    /** Khóa tạm đã quá thời điểm mở hiển thị là Hoạt động (research A-03: chuyển khi có lần đăng nhập kế tiếp). */
    private Account displayed(Account a) {
        if (LoginRules.effective(a.status(), a.lockedUntil(), time.now()) == a.status()) {
            return a;
        }
        return new Account(
                a.id(),
                a.username(),
                a.type(),
                a.staffId(),
                a.familyMemberId(),
                a.residentId(),
                AccountStatus.ACTIVE,
                null,
                null,
                a.lastLoginAt(),
                a.version(),
                a.permissionVersion());
    }

    /** Tài khoản người cao tuổi khóa, mở khóa bằng lệnh riêng: gỡ thiết bị, cần xác nhận của chính người đó (FR-072, FR-073). */
    private static void requireNotResident(Account account) {
        if (account.type() == AccountType.RESIDENT) {
            throw conflict(
                    "USE_RESIDENT_ACCOUNT_COMMAND",
                    "Tài khoản người cao tuổi dùng lệnh khóa, mở khóa riêng (FR-072, FR-073)");
        }
    }

    private static BusinessException conflict(String errorCode, String message) {
        return new BusinessException(HttpStatus.CONFLICT, errorCode, message);
    }

    // --- AccountApi -------------------------------------------------------------------------------------------

    /**
     * Khóa kèm Nghỉ việc trong transaction lệnh của 008 (FR-009, BR-M09-04): Đã khóa nguyên nhân Nghỉ việc, kết thúc
     * phiên; nhật ký ghi người thực hiện Bộ lập lịch kèm căn cứ. Khóa tự động không bị chặn bởi FR-012 (research A-05).
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockOnResignation(long staffId, Basis basis) {
        Optional<Account> found = store.byStaff(staffId);
        if (found.isEmpty()) {
            return;
        }
        Account account = store.lock(found.get().id()).orElseThrow();
        if (account.status() == AccountStatus.LOCKED && "RESIGNATION".equals(account.lockCause())) {
            return;
        }
        // Q-462: tài khoản gộp còn phần người thân thì chỉ mất phần nhân viên
        if (account.status() != AccountStatus.LOCKED
                && account.familyMemberId() != null
                && store.roles(account.id()).contains(Role.FAMILY_MEMBER)) {
            removePart(account, AccountType.STAFF, "RESIGNATION", basis);
            return;
        }
        store.changeStatus(account.id(), AccountStatus.LOCKED, "RESIGNATION", null);
        store.endSessions(account.id(), "ACCOUNT_LEFT_ACTIVE");
        SchedulerUserAspect.runAsScheduler(() -> auditLog.write(AuditLogEntry.builder()
                .action(AccountAuditActions.ACCOUNT_LOCKED)
                .entity(AccountAuditActions.ENTITY, account.id())
                .before(Map.of("status", account.status().name()))
                .after(Map.of("status", AccountStatus.LOCKED.name(), "lockCause", "RESIGNATION"))
                .basis(basis)
                .build()));
    }

    /**
     * Xét lại tài khoản người thân trong transaction lệnh chấm dứt quan hệ của 012 (002 T070; FR-049, BR-M15-14): không
     * còn quan hệ Hiệu lực thì Đã khóa nguyên nhân hết quan hệ; còn quan hệ mà mọi người cao tuổi đã quá CFG-M01-04 sau
     * trạng thái cuối thì nguyên nhân hết hạn. Nhật ký người thực hiện Bộ lập lịch kèm căn cứ của 012.
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void recheckFamilyMember(long familyMemberId, Basis basis) {
        Optional<Account> found = store.byFamilyMember(familyMemberId);
        if (found.isEmpty() || stillRelated(familyMemberId)) {
            return;
        }
        String cause = familyRelationships.getObject().active(familyMemberId).isEmpty()
                ? "RELATIONSHIP_ENDED"
                : "EXPIRED_AFTER_RESIDENCY_END";
        lockFamily(found.get().id(), cause, basis);
    }

    /**
     * Job khóa sau kết thúc lưu trú (T070; FR-049, US6 #5): người thân còn quan hệ Hiệu lực mà mọi người cao tuổi đã
     * quá CFG-M01-04 sau trạng thái cuối thì Đã khóa nguyên nhân hết hạn. Không còn quan hệ nào thì để lệnh của 012
     * ({@link #recheckFamilyMember}) khóa với căn cứ lần chấm dứt. Trả {@code true} khi đã khóa.
     */
    @Transactional
    public boolean lockIfResidenciesExpired(long accountId, Basis basis) {
        Account account = store.find(accountId).orElseThrow();
        if (account.familyMemberId() == null
                || familyRelationships
                        .getObject()
                        .active(account.familyMemberId())
                        .isEmpty()
                || stillRelated(account.familyMemberId())) {
            return false;
        }
        return lockFamily(accountId, "EXPIRED_AFTER_RESIDENCY_END", basis);
    }

    /** Khóa tự động tài khoản người thân dưới khóa dòng; đã Đã khóa thì giữ nguyên nguyên nhân cũ. */
    private boolean lockFamily(long accountId, String cause, Basis basis) {
        Account account = store.lock(accountId).orElseThrow();
        if (account.status() == AccountStatus.LOCKED) {
            return false;
        }
        // Q-462: tài khoản gộp còn phần nhân viên thì chỉ mất phần người thân
        if (account.staffId() != null && store.roles(account.id()).stream().anyMatch(r -> r != Role.FAMILY_MEMBER)) {
            if (store.roles(account.id()).contains(Role.FAMILY_MEMBER)) {
                removePart(account, AccountType.FAMILY_MEMBER, cause, basis);
            }
            return false;
        }
        store.changeStatus(accountId, AccountStatus.LOCKED, cause, null);
        store.endSessions(accountId, "ACCOUNT_LEFT_ACTIVE");
        SchedulerUserAspect.runAsScheduler(() -> auditLog.write(AuditLogEntry.builder()
                .action(AccountAuditActions.ACCOUNT_LOCKED)
                .entity(AccountAuditActions.ENTITY, accountId)
                .before(Map.of("status", account.status().name()))
                .after(Map.of("status", AccountStatus.LOCKED.name(), "lockCause", cause))
                .basis(basis)
                .build()));
        return true;
    }

    /**
     * Tài khoản gộp mất một phần (Q-462): đóng vai trò của phần đó, kết thúc phiên ở cổng đó và phiên chưa chọn cổng;
     * tài khoản vẫn Hoạt động với phần còn lại. Nhật ký người thực hiện Bộ lập lịch kèm căn cứ của lệnh gốc.
     */
    private void removePart(Account account, AccountType portal, String cause, Basis basis) {
        Set<Role> before = store.roles(account.id());
        for (Role role : before) {
            if ((role == Role.FAMILY_MEMBER) == (portal == AccountType.FAMILY_MEMBER)) {
                store.closeRole(account.id(), role);
            }
        }
        store.bumpPermissionVersion(account.id());
        store.endPortalSessions(account.id(), portal, "ACCOUNT_LEFT_ACTIVE");
        SchedulerUserAspect.runAsScheduler(() -> auditLog.write(AuditLogEntry.builder()
                .action(AccountAuditActions.ACCOUNT_PART_REMOVED)
                .entity(AccountAuditActions.ENTITY, account.id())
                .before(Map.of("roles", before.stream().map(Role::code).sorted().toList()))
                .after(Map.of(
                        "roles",
                        store.roles(account.id()).stream()
                                .map(Role::code)
                                .sorted()
                                .toList(),
                        "removedPortal",
                        portal.name(),
                        "cause",
                        cause))
                .basis(basis)
                .build()));
    }

    /**
     * Khóa tài khoản người cao tuổi khi sang trạng thái cuối (FR-072 (a), BR-M15-23; research A-16): Đã khóa nguyên nhân
     * kết thúc lưu trú, kết thúc phiên, gỡ thiết bị; đang khóa vì lý do khác thì đổi nguyên nhân để không mở lại được
     * (FR-073); sự kiện giao lại thì không làm gì. Nhật ký người thực hiện Bộ lập lịch kèm căn cứ.
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockResidentOnFinalStatus(long residentId, Basis basis) {
        Optional<Account> found = store.byResident(residentId);
        if (found.isEmpty()) {
            return;
        }
        Account account = store.lock(found.get().id()).orElseThrow();
        if (account.status() == AccountStatus.LOCKED && RESIDENCY_ENDED.equals(account.lockCause())) {
            return;
        }
        store.changeStatus(account.id(), AccountStatus.LOCKED, RESIDENCY_ENDED, null);
        store.endSessions(account.id(), "ACCOUNT_LEFT_ACTIVE");
        Map<String, Object> before = new LinkedHashMap<>();
        before.put("status", account.status().name());
        if (account.lockCause() != null) {
            before.put("lockCause", account.lockCause());
        }
        SchedulerUserAspect.runAsScheduler(() -> {
            devices.unbindActive(account.id(), "ACCOUNT_LOCKED", basis);
            auditLog.write(AuditLogEntry.builder()
                    .action(AccountAuditActions.ACCOUNT_LOCKED)
                    .entity(AccountAuditActions.ENTITY, account.id())
                    .before(before)
                    .after(Map.of("status", AccountStatus.LOCKED.name(), "lockCause", RESIDENCY_ENDED))
                    .basis(basis)
                    .build());
        });
    }

    @Override
    public List<AccountView> activeWithRole(Role role) {
        return store.activeWithRole(role).stream().map(this::view).toList();
    }

    @Override
    public Optional<AccountView> byId(long accountId) {
        return store.find(accountId).map(this::view);
    }

    @Override
    public Optional<AccountView> byStaff(long staffId) {
        return store.byStaff(staffId).map(this::view);
    }

    @Override
    public Map<Long, AccountView> byStaff(Collection<Long> staffIds) {
        var rows = store.byStaff(staffIds);
        var roles = store.roles(rows.stream().map(Account::id).toList());
        Map<Long, AccountView> result = new HashMap<>();
        for (var account : rows)
            result.put(
                    account.staffId(),
                    new AccountView(
                            account.id(),
                            account.type(),
                            account.status(),
                            Set.copyOf(roles.getOrDefault(account.id(), Set.of())),
                            account.staffId()));
        return result;
    }

    @Override
    public Optional<AccountView> byFamilyMember(long familyMemberId) {
        return store.byFamilyMember(familyMemberId).map(this::view);
    }

    /** Tài khoản người cao tuổi có từ US8 (T090). */
    @Override
    public Optional<AccountView> byResident(long residentId) {
        return store.byResident(residentId).map(this::view);
    }

    /** Cờ buộc đổi mật khẩu của tài khoản, cho {@code GET /me} (FR-006). */
    public boolean mustChangePassword(long accountId) {
        return store.mustChangePassword(accountId);
    }

    @Override
    public boolean hasRole(long accountId, Role... roles) {
        Set<Role> assigned = store.roles(accountId);
        return Arrays.stream(roles).anyMatch(assigned::contains);
    }

    /** Module chủ hồ sơ (008, 012) chưa có bản cài thì rỗng: họ tên chỉ để hiển thị, không chặn {@code /me}. */
    @Override
    public Map<Long, String> fullNames(Collection<Long> accountIds) {
        List<Account> accounts = store.findAll(accountIds);
        var staff = Optional.ofNullable(staffProfiles.getIfAvailable())
                .map(p -> p.fullNames(accounts.stream()
                        .map(Account::staffId)
                        .filter(Objects::nonNull)
                        .toList()))
                .orElse(Map.of());
        var family = Optional.ofNullable(familyRelationships.getIfAvailable())
                .map(r -> r.familyMemberNames(accounts.stream()
                        .map(Account::familyMemberId)
                        .filter(Objects::nonNull)
                        .toList()))
                .orElse(Map.of());
        Map<Long, String> names = new HashMap<>();
        for (Account a : accounts) {
            String name = switch (a.type()) {
                case STAFF -> staff.get(a.staffId());
                case FAMILY_MEMBER -> family.get(a.familyMemberId());
                case RESIDENT -> fullName(a.id()).orElse(null);
            };
            if (name != null) names.put(a.id(), name);
        }
        return names;
    }

    @Override
    public Optional<String> fullName(long accountId) {
        return store.find(accountId).flatMap(a -> switch (a.type()) {
            case STAFF -> Optional.ofNullable(staffProfiles.getIfAvailable()).flatMap(p -> p.fullName(a.staffId()));
            case FAMILY_MEMBER ->
                Optional.ofNullable(familyRelationships.getIfAvailable())
                        .flatMap(r -> r.familyMemberName(a.familyMemberId()));
            case RESIDENT ->
                Optional.ofNullable(residentProfiles.getIfAvailable())
                        .flatMap(p -> p.profile(a.residentId()))
                        .map(ResidentProfileView::fullName);
        });
    }

    /** Q-473: lệnh tạo tài khoản nhân viên gọi kèm lệnh tạo hồ sơ, import của 008; vai trò theo chức danh. */
    @Override
    @RequiresPermission(function = Function.ACCOUNT_PERMISSION_PARAMETER, operation = Operation.CREATE)
    @Transactional(propagation = Propagation.MANDATORY)
    public StaffAccountCredentials createStaffAccount(long staffId) {
        Role role = staffProfiles
                .getObject()
                .positionRole(staffId)
                .orElseThrow(() -> conflict("POSITION_NOT_SYSTEM_USER", "Chức danh không dùng hệ thống (FR-004a)"));
        Created created = createStaff(staffId, List.of(role));
        var account = created.details().account();
        return new StaffAccountCredentials(account.id(), account.username(), created.temporaryPassword());
    }

    /**
     * Q-474: gửi tài khoản nhân viên vừa tạo qua kênh tin nhắn của mã đặt lại mật khẩu (nội dung không ghi vào nhật ký
     * gửi); gọi sau commit nên nhật ký ghi ngoài transaction, chỉ có kết quả, không có mật khẩu.
     */
    @Override
    public boolean sendStaffCredentials(long accountId, String temporaryPassword) {
        Account account = store.find(accountId).orElseThrow(NotFoundException::new);
        if (account.type() != AccountType.STAFF || account.staffId() == null) {
            throw new IllegalArgumentException("Chỉ gửi tài khoản nhân viên (Q-474)");
        }
        PasswordResetSmsPort port = sms.getIfAvailable();
        Optional<String> phone = Optional.ofNullable(staffProfiles.getIfAvailable())
                .flatMap(p -> p.phoneNumber(account.staffId()))
                .filter(p -> !p.isBlank());
        boolean accepted = false;
        if (port != null && port.available() && phone.isPresent()) {
            try {
                accepted = port.send(
                        phone.get(),
                        "Elder Care: tai khoan nhan vien cua ban. Ten dang nhap: " + account.username()
                                + ". Mat khau tam: " + temporaryPassword
                                + ". Doi mat khau khi dang nhap lan dau, khong dua cho nguoi khac.");
            } catch (RuntimeException e) {
                accepted = false;
            }
        }
        auditLog.writeOutsideTransaction(AuditLogEntry.builder()
                .action(AccountAuditActions.ACCOUNT_CREDENTIALS_SENT)
                .entity(AccountAuditActions.ENTITY, accountId)
                .details(Map.of("accepted", accepted, "hasPhone", phone.isPresent()))
                .build());
        return accepted;
    }

    private AccountView view(Account account) {
        return new AccountView(
                account.id(),
                account.type(),
                account.status(),
                Set.copyOf(store.roles(account.id())),
                account.staffId());
    }
}
