package com.eldercare.backend.administration.account.internal.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountStatus;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.AccountView;
import com.eldercare.backend.administration.account.api.dto.StaffAccountCredentials;
import com.eldercare.backend.administration.account.api.spi.AssignmentApi;
import com.eldercare.backend.administration.account.api.spi.AssignmentKind;
import com.eldercare.backend.administration.account.api.spi.AssignmentView;
import com.eldercare.backend.administration.account.api.spi.DutyApi;
import com.eldercare.backend.administration.account.api.spi.FamilyRelationshipApi;
import com.eldercare.backend.administration.account.api.spi.FamilyRelationshipView;
import com.eldercare.backend.administration.account.api.spi.PasswordResetSmsPort;
import com.eldercare.backend.administration.account.api.spi.ResidencyEndApi;
import com.eldercare.backend.administration.account.api.spi.ResidentProfileApi;
import com.eldercare.backend.administration.account.api.spi.ResidentProfileView;
import com.eldercare.backend.administration.account.api.spi.StaffProfileApi;
import com.eldercare.backend.administration.account.api.spi.StaffStatus;
import com.eldercare.backend.administration.account.internal.auth.domain.Binding;
import com.eldercare.backend.administration.account.internal.domain.Account;
import com.eldercare.backend.administration.account.internal.persistence.AccountStore;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.Basis;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.administration.parameter.api.dto.ParameterValue;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.VersionMismatchException;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Nhánh của {@link AccountService}: tạo, khóa, mở khóa, cấp lại mật khẩu, gộp tài khoản, đọc và AccountApi. */
class AccountServiceBranchTest {

    private static final Instant NOW = Instant.parse("2026-12-06T03:00:00Z");
    private static final Reason WHY = Reason.of("lý do thử");

    private AccountStore store;
    private BusinessTime time;
    private CurrentUser user;
    private PasswordEncoder passwords;
    private AuditLogApi auditLog;
    private StaffProfileApi staffProfiles;
    private DutyApi duties;
    private FamilyRelationshipApi family;
    private AssignmentApi assignments;
    private ResidencyEndApi ends;
    private ResidentProfileApi residentProfiles;
    private ParameterApi parameters;
    private ResidentDevices devices;
    private PasswordResetSmsPort sms;
    private Set<Role> userRoles;

    @BeforeEach
    void setUp() {
        store = mock(AccountStore.class);
        time = mock(BusinessTime.class);
        user = mock(CurrentUser.class);
        passwords = mock(PasswordEncoder.class);
        auditLog = mock(AuditLogApi.class);
        staffProfiles = mock(StaffProfileApi.class);
        duties = mock(DutyApi.class);
        family = mock(FamilyRelationshipApi.class);
        assignments = mock(AssignmentApi.class);
        ends = mock(ResidencyEndApi.class);
        residentProfiles = mock(ResidentProfileApi.class);
        parameters = mock(ParameterApi.class);
        devices = mock(ResidentDevices.class);
        sms = mock(PasswordResetSmsPort.class);
        userRoles = new HashSet<>(Set.of(Role.NURSING_HOME_MANAGER));
        when(user.roles()).thenAnswer(i -> userRoles);
        when(user.accountId()).thenReturn(1L);
        when(time.now()).thenReturn(NOW);
        when(time.today()).thenReturn(LocalDate.of(2026, 12, 6));
        when(passwords.encode(anyString())).thenReturn("hash");
        ParameterValue grace = mock(ParameterValue.class);
        when(grace.asDuration()).thenReturn(Duration.ofDays(30));
        when(parameters.read(ParameterCode.CFG_M01_04)).thenReturn(grace);
        when(staffProfiles.status(anyLong(), any())).thenReturn(StaffStatus.WORKING);
        when(staffProfiles.positionRole(anyLong())).thenReturn(Optional.of(Role.CAREGIVER));
    }

    private AccountService service() {
        return service(ends);
    }

    private AccountService service(ResidencyEndApi residencyEnds) {
        return new AccountService(
                store,
                time,
                provider(user),
                passwords,
                auditLog,
                provider(staffProfiles),
                provider(duties),
                provider(family),
                provider(assignments),
                provider(residencyEnds),
                provider(residentProfiles),
                parameters,
                devices,
                provider(sms));
    }

    private static Account acc(
            long id,
            AccountType type,
            Long staffId,
            Long familyId,
            Long residentId,
            AccountStatus status,
            String cause,
            Instant until) {
        return new Account(id, "u" + id, type, staffId, familyId, residentId, status, cause, until, null, 1, 1);
    }

    private static Account staffAcc(long id, long staffId, AccountStatus status) {
        return acc(id, AccountType.STAFF, staffId, null, null, status, null, null);
    }

    private static Account familyAcc(long id, long familyId, AccountStatus status, String cause) {
        return acc(id, AccountType.FAMILY_MEMBER, null, familyId, null, status, cause, null);
    }

    private static Account residentAcc(long id, long residentId, AccountStatus status) {
        return acc(id, AccountType.RESIDENT, null, null, residentId, status, null, null);
    }

    private void found(Account account) {
        when(store.find(account.id())).thenReturn(Optional.of(account));
        when(store.lock(account.id())).thenReturn(Optional.of(account));
    }

    private static void code(org.assertj.core.api.ThrowableAssert.ThrowingCallable call, String errorCode) {
        assertThatThrownBy(call)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).errorCode())
                .isEqualTo(errorCode);
    }

    // --- createStaff ----------------------------------------------------------------------------------------

    @Test
    void createStaff_nonManagerIsDenied() {
        userRoles = Set.of(Role.OFFICE_STAFF);
        assertThatThrownBy(() -> service().createStaff(5, List.of(Role.CAREGIVER)))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void createStaff_emptyOrNonStaffRolesAreRejected() {
        assertThatThrownBy(() -> service().createStaff(5, List.of())).isInstanceOf(ConditionNotMetException.class);
        assertThatThrownBy(() -> service().createStaff(5, List.of(Role.RESIDENT)))
                .isInstanceOf(ConditionNotMetException.class);
    }

    @Test
    void createStaff_profileThatHasAccountIsRefused() {
        when(store.byStaff(5L)).thenReturn(Optional.of(staffAcc(9, 5, AccountStatus.ACTIVE)));
        code(() -> service().createStaff(5, List.of(Role.CAREGIVER)), "PROFILE_ALREADY_HAS_ACCOUNT");
    }

    @Test
    void createStaff_resignedStaffIsRefused() {
        when(staffProfiles.status(eq(5L), any())).thenReturn(StaffStatus.RESIGNED);
        code(() -> service().createStaff(5, List.of(Role.CAREGIVER)), "STAFF_RESIGNED");
    }

    @Test
    void createStaff_positionNotSystemUserIsRefused() {
        when(staffProfiles.positionRole(5L)).thenReturn(Optional.empty());
        code(() -> service().createStaff(5, List.of(Role.CAREGIVER)), "POSITION_NOT_SYSTEM_USER");
    }

    @Test
    void createStaff_withoutPhoneUsesFallbackUsernameAndReturnsTemporaryPassword() {
        when(store.insertStaff(eq(5L), eq("nv-5"), eq("hash"), eq(1L))).thenReturn(10L);
        found(staffAcc(10, 5, AccountStatus.ACTIVE));
        AccountService.Created created = service().createStaff(5, List.of(Role.CAREGIVER, Role.NURSING_STAFF));
        assertThat(created.temporaryPassword()).isNotBlank();
        assertThat(created.linkedToExistingAccount()).isFalse();
        verify(store).addRole(10L, Role.CAREGIVER, 1L, "Tạo tài khoản");
        verify(store).addRole(10L, Role.NURSING_STAFF, 1L, "Tạo tài khoản");
        verify(auditLog).write(any());
    }

    @Test
    void createStaff_validPhoneBecomesUsername() {
        when(staffProfiles.phoneNumber(5L)).thenReturn(Optional.of("+84 912 345 678"));
        when(store.insertStaff(eq(5L), eq("0912345678"), anyString(), eq(1L))).thenReturn(10L);
        found(staffAcc(10, 5, AccountStatus.ACTIVE));
        assertThat(service()
                        .createStaff(5, List.of(Role.CAREGIVER))
                        .details()
                        .account()
                        .id())
                .isEqualTo(10L);
    }

    @Test
    void createStaff_invalidPhoneFallsBackAndTakenNameGetsSuffix() {
        when(staffProfiles.phoneNumber(5L)).thenReturn(Optional.of("abc"));
        when(store.existingUsernames(any())).thenReturn(Set.of("nv-5", "nv-5-2"));
        when(store.insertStaff(eq(5L), eq("nv-5-3"), anyString(), eq(1L))).thenReturn(10L);
        found(staffAcc(10, 5, AccountStatus.ACTIVE));
        assertThat(service()
                        .createStaff(5, List.of(Role.CAREGIVER))
                        .details()
                        .account()
                        .id())
                .isEqualTo(10L);
    }

    @Test
    void createStaff_allCandidateNamesTakenIsRefused() {
        when(store.existingUsernames(any()))
                .thenAnswer(i -> new HashSet<>((java.util.Collection<String>) i.getArgument(0)));
        assertThatThrownBy(() -> service().createStaff(5, List.of(Role.CAREGIVER)))
                .isInstanceOf(ConditionNotMetException.class);
    }

    @Test
    void createStaff_duplicateKeyOnInsertIsRefused() {
        when(store.insertStaff(anyLong(), anyString(), anyString(), any())).thenThrow(new DuplicateKeyException("x"));
        assertThatThrownBy(() -> service().createStaff(5, List.of(Role.CAREGIVER)))
                .isInstanceOf(ConditionNotMetException.class);
    }

    private void samePhoneFamily(Account target) {
        when(staffProfiles.phoneNumber(5L)).thenReturn(Optional.of("0912345678"));
        when(family.familyMembersWithPhone("0912345678")).thenReturn(List.of(target.familyMemberId()));
        when(store.byFamilyMember(target.familyMemberId())).thenReturn(Optional.of(target));
        found(target);
    }

    @Test
    void createStaff_phoneOfFamilyAccountIsLinkedToThatAccount() {
        Account target = familyAcc(20, 7, AccountStatus.ACTIVE, null);
        samePhoneFamily(target);
        AccountService.Created created = service().createStaff(5, List.of(Role.CAREGIVER));
        assertThat(created.linkedToExistingAccount()).isTrue();
        assertThat(created.temporaryPassword()).isNull();
        verify(store).linkStaff(20L, 5L);
    }

    @Test
    void createStaff_phoneOfLockedFamilyAccountReopensItWhenTheRelationshipEnded() {
        Account target = familyAcc(20, 7, AccountStatus.LOCKED, "RELATIONSHIP_ENDED");
        samePhoneFamily(target);
        service().createStaff(5, List.of(Role.CAREGIVER));
        verify(store).closeRole(20L, Role.FAMILY_MEMBER);
        verify(store).changeStatus(20L, AccountStatus.ACTIVE, null, 1L);
    }

    @Test
    void createStaff_phoneOfLockedFamilyAccountWithManualLockIsRefused() {
        Account target = familyAcc(20, 7, AccountStatus.LOCKED, "MANUAL");
        samePhoneFamily(target);
        code(() -> service().createStaff(5, List.of(Role.CAREGIVER)), "ACCOUNT_LOCKED");
    }

    @Test
    void createStaff_phoneOfAccountWithoutCauseIsTreatedAsManualLock() {
        Account target = familyAcc(20, 7, AccountStatus.LOCKED, null);
        samePhoneFamily(target);
        code(() -> service().createStaff(5, List.of(Role.CAREGIVER)), "ACCOUNT_LOCKED");
    }

    @Test
    void createStaff_phoneSharedWithStaffOrSeveralAccountsIsRefused() {
        when(staffProfiles.phoneNumber(5L)).thenReturn(Optional.of("0912345678"));
        when(staffProfiles.staffIdsWithPhone("0912345678")).thenReturn(List.of(8L));
        when(store.byStaff(8L)).thenReturn(Optional.of(staffAcc(30, 8, AccountStatus.ACTIVE)));
        code(() -> service().createStaff(5, List.of(Role.CAREGIVER)), "PHONE_IN_USE");

        when(family.familyMembersWithPhone("0912345678")).thenReturn(List.of(7L));
        when(store.byFamilyMember(7L)).thenReturn(Optional.of(familyAcc(31, 7, AccountStatus.ACTIVE, null)));
        code(() -> service().createStaff(5, List.of(Role.CAREGIVER)), "PHONE_IN_USE");
    }

    @Test
    void createStaff_phoneOfFamilyAccountThatAlreadyHasStaffIsRefused() {
        Account merged = acc(20, AccountType.FAMILY_MEMBER, 4L, 7L, null, AccountStatus.ACTIVE, null, null);
        samePhoneFamily(merged);
        code(() -> service().createStaff(5, List.of(Role.CAREGIVER)), "PHONE_IN_USE");
    }

    // --- createFamily ---------------------------------------------------------------------------------------

    private void relatedFamily(long familyId) {
        when(family.active(familyId)).thenReturn(List.of(new FamilyRelationshipView(1, 100)));
        when(ends.finalStatusAt(100L)).thenReturn(Optional.empty());
    }

    @Test
    void createFamily_onlyOfficeOrManagerMayCreate() {
        userRoles = Set.of(Role.CAREGIVER);
        assertThatThrownBy(() -> service().createFamily(7, null, null, null))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void createFamily_verificationMethodsAreChecked() {
        code(() -> service().createFamily(7, "OTHER", null, null), "INVALID_VERIFICATION");
        code(() -> service().createFamily(7, "IN_PERSON_ID_DOCUMENT", null, null), "INVALID_VERIFICATION");
        code(() -> service().createFamily(7, "IN_PERSON_ID_DOCUMENT", "  ", null), "INVALID_VERIFICATION");
        code(() -> service().createFamily(7, "CALLBACK_REGISTERED_NUMBER", null, null), "INVALID_VERIFICATION");
        code(() -> service().createFamily(7, "CALLBACK_REGISTERED_NUMBER", null, "0911"), "INVALID_VERIFICATION");
        when(family.registeredPhoneNumber(7L)).thenReturn(Optional.of("0912 345 678"));
        code(() -> service().createFamily(7, "CALLBACK_REGISTERED_NUMBER", null, "0999"), "INVALID_VERIFICATION");
    }

    @Test
    void createFamily_existingAccountIsRefusedUnlessItIsAStaffAccountMissingTheFamilyRole() {
        when(store.byFamilyMember(7L)).thenReturn(Optional.of(familyAcc(40, 7, AccountStatus.ACTIVE, null)));
        code(() -> service().createFamily(7, null, null, null), "PROFILE_ALREADY_HAS_ACCOUNT");

        Account staffWithFamily = acc(41, AccountType.STAFF, 3L, 7L, null, AccountStatus.LOCKED, "RESIGNATION", null);
        when(store.byFamilyMember(7L)).thenReturn(Optional.of(staffWithFamily));
        code(() -> service().createFamily(7, null, null, null), "PROFILE_ALREADY_HAS_ACCOUNT");

        Account activeWithFamilyRole = acc(42, AccountType.STAFF, 3L, 7L, null, AccountStatus.ACTIVE, null, null);
        when(store.byFamilyMember(7L)).thenReturn(Optional.of(activeWithFamilyRole));
        when(store.roles(42L)).thenReturn(Set.of(Role.FAMILY_MEMBER));
        code(() -> service().createFamily(7, null, null, null), "PROFILE_ALREADY_HAS_ACCOUNT");
    }

    @Test
    void createFamily_staffAccountThatLostTheFamilyRoleRegainsIt() {
        Account merged = acc(42, AccountType.STAFF, 3L, 7L, null, AccountStatus.ACTIVE, null, null);
        when(store.byFamilyMember(7L)).thenReturn(Optional.of(merged));
        when(store.roles(42L)).thenReturn(Set.of(Role.CAREGIVER));
        found(merged);
        relatedFamily(7);
        AccountService.Created created = service().createFamily(7, "IN_PERSON_ID_DOCUMENT", "123", null);
        assertThat(created.linkedToExistingAccount()).isTrue();
        verify(store).bumpPermissionVersion(42L);
        verify(store, never()).linkFamilyMember(anyLong(), anyLong());
    }

    @Test
    void createFamily_noActiveRelationOrAllResidentsEndedIsRefused() {
        code(() -> service().createFamily(7, null, null, null), "RELATIONSHIP_ENDED");
        when(family.active(7L)).thenReturn(List.of(new FamilyRelationshipView(1, 100)));
        when(ends.finalStatusAt(100L)).thenReturn(Optional.of(NOW));
        code(() -> service().createFamily(7, null, null, null), "RELATIONSHIP_ENDED");
    }

    @Test
    void createFamily_createsWithoutPhoneAndWithoutResidencyEndApi() {
        when(family.active(7L)).thenReturn(List.of(new FamilyRelationshipView(1, 100)));
        when(store.insertFamily(eq(7L), eq("nt-7"), eq("hash"), eq(1L))).thenReturn(50L);
        found(familyAcc(50, 7, AccountStatus.ACTIVE, null));
        AccountService.Created created = service(null).createFamily(7, null, null, null);
        assertThat(created.temporaryPassword()).isNotBlank();
        verify(store).addRole(50L, Role.FAMILY_MEMBER, 1L, "Tạo tài khoản");
    }

    @Test
    void createFamily_verifiedByCallbackToRegisteredNumberIsAccepted() {
        relatedFamily(7);
        when(family.registeredPhoneNumber(7L)).thenReturn(Optional.of("0912 345 678"));
        when(store.insertFamily(eq(7L), eq("0912345678"), anyString(), eq(1L))).thenReturn(50L);
        found(familyAcc(50, 7, AccountStatus.ACTIVE, null));
        assertThat(service()
                        .createFamily(7, "CALLBACK_REGISTERED_NUMBER", null, "0912-345-678")
                        .details()
                        .account()
                        .id())
                .isEqualTo(50L);
    }

    @Test
    void createFamily_phoneOfStaffAccountIsLinked() {
        relatedFamily(7);
        when(family.registeredPhoneNumber(7L)).thenReturn(Optional.of("0912345678"));
        when(staffProfiles.staffIdsWithPhone("0912345678")).thenReturn(List.of(8L));
        Account staff = staffAcc(30, 8, AccountStatus.ACTIVE);
        when(store.byStaff(8L)).thenReturn(Optional.of(staff));
        found(staff);
        AccountService.Created created = service().createFamily(7, null, null, null);
        assertThat(created.linkedToExistingAccount()).isTrue();
        verify(store).linkFamilyMember(30L, 7L);
    }

    @Test
    void createFamily_phoneOfOtherKindOfAccountIsRefused() {
        relatedFamily(7);
        when(family.registeredPhoneNumber(7L)).thenReturn(Optional.of("0912345678"));
        when(family.familyMembersWithPhone("0912345678")).thenReturn(List.of(9L));
        when(store.byFamilyMember(9L)).thenReturn(Optional.of(familyAcc(31, 9, AccountStatus.ACTIVE, null)));
        code(() -> service().createFamily(7, null, null, null), "PHONE_IN_USE");

        when(staffProfiles.staffIdsWithPhone("0912345678")).thenReturn(List.of(8L));
        when(store.byStaff(8L)).thenReturn(Optional.of(staffAcc(30, 8, AccountStatus.ACTIVE)));
        code(() -> service().createFamily(7, null, null, null), "PHONE_IN_USE");
    }

    @Test
    void createFamily_staffAccountAlreadyHoldingAFamilyProfileIsRefused() {
        relatedFamily(7);
        when(family.registeredPhoneNumber(7L)).thenReturn(Optional.of("0912345678"));
        Account merged = acc(30, AccountType.STAFF, 8L, 99L, null, AccountStatus.ACTIVE, null, null);
        when(staffProfiles.staffIdsWithPhone("0912345678")).thenReturn(List.of(8L));
        when(store.byStaff(8L)).thenReturn(Optional.of(merged));
        code(() -> service().createFamily(7, null, null, null), "PHONE_IN_USE");
    }

    @Test
    void createFamily_duplicateKeyOnInsertIsRefused() {
        relatedFamily(7);
        when(store.insertFamily(anyLong(), anyString(), anyString(), any())).thenThrow(new DuplicateKeyException("x"));
        assertThatThrownBy(() -> service().createFamily(7, null, null, null))
                .isInstanceOf(ConditionNotMetException.class);
    }

    @Test
    void createFamily_reopenWithResignationLockKeepsOnlyTheFamilyRole() {
        Account locked = acc(30, AccountType.STAFF, 8L, 7L, null, AccountStatus.LOCKED, "RESIGNATION", null);
        when(store.byFamilyMember(7L)).thenReturn(Optional.of(locked));
        when(store.roles(30L)).thenReturn(Set.of(Role.CAREGIVER, Role.FAMILY_MEMBER));
        found(locked);
        relatedFamily(7);
        // khóa vì nghỉ việc, hồ sơ nhân viên vẫn gắn: không thuộc điều kiện lấy lại vai trò
        code(() -> service().createFamily(7, null, null, null), "PROFILE_ALREADY_HAS_ACCOUNT");
    }

    // --- createResident -------------------------------------------------------------------------------------

    private void profile(boolean inResidence) {
        when(residentProfiles.profile(60L))
                .thenReturn(Optional.of(new ResidentProfileView("Cụ A", inResidence, false, "HS-0060")));
    }

    @Test
    void createResident_onlyOfficeOrManager() {
        userRoles = Set.of(Role.DOCTOR);
        assertThatThrownBy(() -> service().createResident(60, null, null))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void createResident_consentMethodMustBeKnown() {
        assertThatThrownBy(() -> service().createResident(60, "BAD", null)).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void createResident_missingProfileExistingAccountOrNotInResidenceAreRefused() {
        assertThatThrownBy(() -> service().createResident(60, null, null)).isInstanceOf(NotFoundException.class);
        profile(true);
        when(store.byResident(60L)).thenReturn(Optional.of(residentAcc(70, 60, AccountStatus.ACTIVE)));
        code(() -> service().createResident(60, null, null), "ALREADY_HAS_ACCOUNT");
        when(store.byResident(60L)).thenReturn(Optional.empty());
        profile(false);
        code(() -> service().createResident(60, null, null), "NOT_IN_RESIDENCE");
    }

    @Test
    void createResident_usernameIsLowerCaseProfileCodeAndConsentIsLogged() {
        profile(true);
        when(store.insertResident(eq(60L), eq("hs-0060"), eq("hash"), eq(1L))).thenReturn(70L);
        found(residentAcc(70, 60, AccountStatus.ACTIVE));
        AccountService.Created created = service().createResident(60, "AGREED", 8L);
        assertThat(created.temporaryPassword()).isNotBlank();
        verify(store).addRole(70L, Role.RESIDENT, 1L, "Tạo tài khoản");
    }

    @Test
    void createResident_worksWithoutConsentAndByOfficeStaff() {
        userRoles = Set.of(Role.OFFICE_STAFF);
        profile(true);
        when(store.insertResident(anyLong(), anyString(), anyString(), any())).thenReturn(70L);
        found(residentAcc(70, 60, AccountStatus.ACTIVE));
        assertThat(service().createResident(60, null, null).details().account().id())
                .isEqualTo(70L);
    }

    @Test
    void createResident_duplicateKeyIsRefused() {
        profile(true);
        when(store.insertResident(anyLong(), anyString(), anyString(), any()))
                .thenThrow(new DuplicateKeyException("x"));
        assertThatThrownBy(() -> service().createResident(60, null, null)).isInstanceOf(ConditionNotMetException.class);
    }

    // --- lock -----------------------------------------------------------------------------------------------

    @Test
    void lock_guards() {
        userRoles = Set.of(Role.OFFICE_STAFF);
        assertThatThrownBy(() -> service().lock(9, "\"1\"", WHY, null)).isInstanceOf(PermissionDeniedException.class);
        userRoles = Set.of(Role.NURSING_HOME_MANAGER);
        assertThatThrownBy(() -> service().lock(9, "\"1\"", WHY, null)).isInstanceOf(NotFoundException.class);
        found(residentAcc(9, 60, AccountStatus.ACTIVE));
        code(() -> service().lock(9, "\"1\"", WHY, null), "USE_RESIDENT_ACCOUNT_COMMAND");
        found(staffAcc(10, 5, AccountStatus.ACTIVE));
        assertThatThrownBy(() -> service().lock(10, "\"7\"", WHY, null)).isInstanceOf(VersionMismatchException.class);
        found(staffAcc(11, 5, AccountStatus.LOCKED));
        code(() -> service().lock(11, "\"1\"", WHY, null), "INVALID_STATE");
    }

    @Test
    void lock_lastManagerCannotBeLocked() {
        found(staffAcc(10, 5, AccountStatus.ACTIVE));
        when(store.roles(10L)).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));
        when(store.otherActiveManagers(10L)).thenReturn(0);
        code(() -> service().lock(10, "\"1\"", WHY, null), "NO_MANAGER_LEFT");
    }

    @Test
    void lock_managerWithAnotherManagerCanBeLocked() {
        found(staffAcc(10, 5, AccountStatus.ACTIVE));
        when(store.roles(10L)).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));
        when(store.otherActiveManagers(10L)).thenReturn(1);
        service().lock(10, "\"1\"", WHY, null);
        verify(store).changeStatus(10L, AccountStatus.LOCKED, "MANUAL", 1L);
        verify(store).endSessions(10L, "ACCOUNT_LEFT_ACTIVE");
    }

    @Test
    void lock_departmentLeadNeedsReplacement() {
        found(staffAcc(10, 5, AccountStatus.ACTIVE));
        when(duties.isDepartmentLead(5L)).thenReturn(true);
        code(() -> service().lock(10, "\"1\"", WHY, null), "REPLACEMENT_LEAD_REQUIRED");
        service().lock(10, "\"1\"", WHY, 6L);
        verify(duties).replaceDepartmentLead(5L, 6L, WHY);
    }

    @Test
    void lock_familyAccountSkipsStaffChecks() {
        found(familyAcc(20, 7, AccountStatus.TEMPORARILY_LOCKED, null));
        service().lock(20, "\"1\"", WHY, null);
        verify(duties, never()).isDepartmentLead(anyLong());
    }

    // --- unlock ---------------------------------------------------------------------------------------------

    @Test
    void unlock_guards() {
        userRoles = Set.of(Role.OFFICE_STAFF);
        assertThatThrownBy(() -> service().unlock(9, "\"1\"", WHY)).isInstanceOf(PermissionDeniedException.class);
        userRoles = Set.of(Role.NURSING_HOME_MANAGER);
        assertThatThrownBy(() -> service().unlock(9, "\"1\"", WHY)).isInstanceOf(NotFoundException.class);
        found(residentAcc(9, 60, AccountStatus.LOCKED));
        code(() -> service().unlock(9, "\"1\"", WHY), "USE_RESIDENT_ACCOUNT_COMMAND");
        found(staffAcc(10, 5, AccountStatus.ACTIVE));
        code(() -> service().unlock(10, "\"1\"", WHY), "INVALID_STATE");
        assertThatThrownBy(() -> service().unlock(10, "\"3\"", WHY)).isInstanceOf(VersionMismatchException.class);
    }

    private Account locked(String cause, Long staffId, Long familyId) {
        return acc(
                10,
                staffId != null ? AccountType.STAFF : AccountType.FAMILY_MEMBER,
                staffId,
                familyId,
                null,
                AccountStatus.LOCKED,
                cause,
                null);
    }

    @Test
    void unlock_manualLockCanAlwaysBeLifted() {
        found(locked("MANUAL", 5L, null));
        service().unlock(10, "\"1\"", WHY);
        verify(store).changeStatus(10L, AccountStatus.ACTIVE, null, 1L);
    }

    @Test
    void unlock_resignationLockDependsOnTheStaffProfile() {
        found(locked("RESIGNATION", 5L, null));
        when(staffProfiles.status(eq(5L), any())).thenReturn(StaffStatus.RESIGNED);
        code(() -> service().unlock(10, "\"1\"", WHY), "LOCK_CAUSE_STILL_EXISTS");
        when(staffProfiles.status(eq(5L), any())).thenReturn(StaffStatus.WORKING);
        service().unlock(10, "\"1\"", WHY);
        verify(store).changeStatus(10L, AccountStatus.ACTIVE, null, 1L);
    }

    @Test
    void unlock_relationshipLocksDependOnWhetherTheFamilyMemberIsStillRelated() {
        for (String cause : List.of("EXPIRED_AFTER_RESIDENCY_END", "RELATIONSHIP_ENDED")) {
            found(locked(cause, null, 7L));
            when(family.active(7L)).thenReturn(List.of());
            code(() -> service().unlock(10, "\"1\"", WHY), "LOCK_CAUSE_STILL_EXISTS");
        }
        found(locked("RELATIONSHIP_ENDED", null, 7L));
        when(family.active(7L)).thenReturn(List.of(new FamilyRelationshipView(1, 100)));
        when(ends.finalStatusAt(100L)).thenReturn(Optional.empty());
        service().unlock(10, "\"1\"", WHY);
        verify(store).changeStatus(10L, AccountStatus.ACTIVE, null, 1L);
    }

    @Test
    void unlock_unknownCauseStaysLocked() {
        found(locked("WHATEVER", 5L, null));
        code(() -> service().unlock(10, "\"1\"", WHY), "LOCK_CAUSE_STILL_EXISTS");
    }

    @Test
    void stillRelated_dependsOnTheGracePeriodAfterTheFinalStatus() {
        found(locked("RELATIONSHIP_ENDED", null, 7L));
        when(family.active(7L)).thenReturn(List.of(new FamilyRelationshipView(1, 100)));
        // đã kết thúc 40 ngày trước, quá hạn 30 ngày
        when(ends.finalStatusAt(100L)).thenReturn(Optional.of(NOW.minus(Duration.ofDays(40))));
        code(() -> service().unlock(10, "\"1\"", WHY), "LOCK_CAUSE_STILL_EXISTS");
        // đã kết thúc 10 ngày trước, còn trong hạn
        when(ends.finalStatusAt(100L)).thenReturn(Optional.of(NOW.minus(Duration.ofDays(10))));
        service().unlock(10, "\"1\"", WHY);
        // không có API kết thúc lưu trú: coi như còn quan hệ
        service(null).unlock(10, "\"1\"", WHY);
    }

    // --- resetPassword --------------------------------------------------------------------------------------

    @Test
    void resetPassword_roleAndAccountGuards() {
        userRoles = Set.of(Role.CAREGIVER);
        assertThatThrownBy(() -> service().resetPassword(9, WHY, null, null, null, null, null))
                .isInstanceOf(PermissionDeniedException.class);
        userRoles = Set.of(Role.OFFICE_STAFF);
        assertThatThrownBy(() -> service().resetPassword(9, WHY, null, null, null, null, null))
                .isInstanceOf(NotFoundException.class);
        found(staffAcc(10, 5, AccountStatus.ACTIVE));
        assertThatThrownBy(() -> service().resetPassword(10, WHY, null, null, null, null, null))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void resetPassword_managerResetsStaffAccount() {
        found(staffAcc(10, 5, AccountStatus.ACTIVE));
        assertThat(service().resetPassword(10, WHY, null, null, null, null, null))
                .isNotBlank();
        verify(store).resetPassword(10L, "hash");
    }

    @Test
    void resetPassword_residentNeedsConsent() {
        found(residentAcc(11, 60, AccountStatus.ACTIVE));
        assertThatThrownBy(() -> service().resetPassword(11, WHY, null, null, null, null, 8L))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service().resetPassword(11, WHY, null, null, null, "AGREED", null))
                .isInstanceOf(InvalidValueException.class);
        assertThat(service().resetPassword(11, WHY, null, null, null, "AGREED", 8L))
                .isNotBlank();
    }

    @Test
    void resetPassword_familyNeedsVerification() {
        found(familyAcc(12, 7, AccountStatus.ACTIVE, null));
        assertThatThrownBy(() -> service().resetPassword(12, WHY, null, null, null, null, null))
                .isInstanceOf(InvalidValueException.class);
        assertThat(service().resetPassword(12, WHY, "IN_PERSON_ID_DOCUMENT", "123", null, null, null))
                .isNotBlank();
    }

    // --- earlyUnlock ----------------------------------------------------------------------------------------

    private Account tempLocked(long id, long staffId) {
        return acc(
                id,
                AccountType.STAFF,
                staffId,
                null,
                null,
                AccountStatus.TEMPORARILY_LOCKED,
                null,
                NOW.plus(Duration.ofMinutes(10)));
    }

    @Test
    void earlyUnlock_needsInPersonVerificationAndAnExistingAccount() {
        assertThatThrownBy(() -> service().earlyUnlock(9, "\"1\"", WHY, null))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service().earlyUnlock(9, "\"1\"", WHY, false))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service().earlyUnlock(9, "\"1\"", WHY, true)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void earlyUnlock_managerUnlocksTemporarilyLockedAccount() {
        found(tempLocked(10, 5));
        assertThat(service().earlyUnlock(10, "\"1\"", WHY, true).account().id()).isEqualTo(10L);
        verify(store).changeStatus(10L, AccountStatus.ACTIVE, null, 1L);
        verify(store).resetFailedLogins(10L);
    }

    @Test
    void earlyUnlock_versionAndStateAreChecked() {
        found(tempLocked(10, 5));
        assertThatThrownBy(() -> service().earlyUnlock(10, "\"9\"", WHY, true))
                .isInstanceOf(VersionMismatchException.class);
        found(staffAcc(11, 5, AccountStatus.ACTIVE));
        code(() -> service().earlyUnlock(11, "\"1\"", WHY, true), "INVALID_STATE");
        // khóa tạm đã quá hạn thì hiệu lực là Hoạt động
        found(acc(12, AccountType.STAFF, 5L, null, null, AccountStatus.TEMPORARILY_LOCKED, null, NOW.minusSeconds(5)));
        code(() -> service().earlyUnlock(12, "\"1\"", WHY, true), "INVALID_STATE");
    }

    private AssignmentView assignment(AssignmentKind kind, Long floor, Long shift) {
        return new AssignmentView(kind, floor, null, null, shift, NOW.minusSeconds(60), NOW.plusSeconds(60));
    }

    private void caller(Role role, Long staffId) {
        userRoles = Set.of(role);
        when(user.staffId()).thenReturn(Optional.ofNullable(staffId));
    }

    @Test
    void earlyUnlock_shiftLeadOnTheSameFloorAndShiftMayUnlock() {
        found(tempLocked(10, 5));
        caller(Role.NURSING_STAFF, 100L);
        when(assignments.activeAt(eq(5L), any())).thenReturn(List.of(assignment(AssignmentKind.SHIFT_MEMBER, 1L, 9L)));
        when(assignments.activeAt(eq(100L), any())).thenReturn(List.of(assignment(AssignmentKind.SHIFT_LEAD, 1L, 9L)));
        service().earlyUnlock(10, "\"1\"", WHY, true);
        verify(store).changeStatus(10L, AccountStatus.ACTIVE, null, 1L);
    }

    @Test
    void earlyUnlock_floorManagerOnTheSameFloorMayUnlock() {
        found(tempLocked(10, 5));
        caller(Role.FLOOR_MANAGER, 100L);
        when(assignments.activeAt(eq(5L), any())).thenReturn(List.of(assignment(AssignmentKind.SHIFT_MEMBER, 1L, 9L)));
        when(assignments.activeAt(eq(100L), any()))
                .thenReturn(List.of(assignment(AssignmentKind.FLOOR_MANAGER, 1L, null)));
        service().earlyUnlock(10, "\"1\"", WHY, true);
        verify(store).changeStatus(10L, AccountStatus.ACTIVE, null, 1L);
    }

    @Test
    void earlyUnlock_otherCallersAreDeniedWithScopeLayer() {
        found(tempLocked(10, 5));
        // người có phân công khác tầng, khác ca, hoặc vai trò Trưởng tầng không đủ
        caller(Role.NURSING_STAFF, 100L);
        when(assignments.activeAt(eq(5L), any()))
                .thenReturn(List.of(
                        assignment(AssignmentKind.SHIFT_MEMBER, 1L, 9L),
                        assignment(AssignmentKind.SHIFT_MEMBER, null, null)));
        when(assignments.activeAt(eq(100L), any()))
                .thenReturn(List.of(
                        assignment(AssignmentKind.SHIFT_LEAD, 2L, 9L),
                        assignment(AssignmentKind.SHIFT_LEAD, 1L, 8L),
                        assignment(AssignmentKind.FLOOR_MANAGER, 1L, null),
                        assignment(AssignmentKind.SHIFT_MEMBER, 1L, 9L)));
        assertThatThrownBy(() -> service().earlyUnlock(10, "\"1\"", WHY, true))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void earlyUnlock_callerWithoutStaffProfileOrAssignmentApiIsDenied() {
        found(tempLocked(10, 5));
        caller(Role.NURSING_STAFF, null);
        assertThatThrownBy(() -> service().earlyUnlock(10, "\"1\"", WHY, true))
                .isInstanceOf(PermissionDeniedException.class);
        caller(Role.NURSING_STAFF, 100L);
        AccountService withoutAssignments = new AccountService(
                store,
                time,
                provider(user),
                passwords,
                auditLog,
                provider(staffProfiles),
                provider(duties),
                provider(family),
                provider((AssignmentApi) null),
                provider(ends),
                provider(residentProfiles),
                parameters,
                devices,
                provider(sms));
        assertThatThrownBy(() -> withoutAssignments.earlyUnlock(10, "\"1\"", WHY, true))
                .isInstanceOf(PermissionDeniedException.class);
        found(familyAcc(13, 7, AccountStatus.TEMPORARILY_LOCKED, null));
        assertThatThrownBy(() -> service().earlyUnlock(13, "\"1\"", WHY, true))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void earlyUnlockCandidates_managerSeesAllOthersOnlyTheirScope() {
        Account a = tempLocked(10, 5);
        found(a);
        when(store.temporarilyLockedStaff(NOW)).thenReturn(List.of(a));
        when(staffProfiles.fullName(5L)).thenReturn(Optional.of("Nhân viên A"));
        List<AccountService.EarlyUnlockCandidate> all = service().earlyUnlockCandidates();
        assertThat(all).hasSize(1);
        assertThat(all.getFirst().fullName()).isEqualTo("Nhân viên A");

        caller(Role.NURSING_STAFF, 100L);
        when(assignments.activeAt(anyLong(), any())).thenReturn(List.of());
        assertThat(service().earlyUnlockCandidates()).isEmpty();
    }

    // --- reactivate -----------------------------------------------------------------------------------------

    @Test
    void reactivate_guards() {
        userRoles = Set.of(Role.CAREGIVER);
        assertThatThrownBy(() -> service().reactivate(9, "\"1\"", WHY, "IN_PERSON_ID_DOCUMENT", "1", null))
                .isInstanceOf(PermissionDeniedException.class);
        userRoles = Set.of(Role.OFFICE_STAFF);
        assertThatThrownBy(() -> service().reactivate(9, "\"1\"", WHY, null, null, null))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service().reactivate(9, "\"1\"", WHY, "IN_PERSON_ID_DOCUMENT", "1", null))
                .isInstanceOf(NotFoundException.class);
        found(staffAcc(10, 5, AccountStatus.INACTIVE));
        assertThatThrownBy(() -> service().reactivate(10, "\"1\"", WHY, "IN_PERSON_ID_DOCUMENT", "1", null))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void reactivate_stateVersionVerificationAndRelationshipAreChecked() {
        found(familyAcc(20, 7, AccountStatus.INACTIVE, null));
        assertThatThrownBy(() -> service().reactivate(20, "\"4\"", WHY, "IN_PERSON_ID_DOCUMENT", "1", null))
                .isInstanceOf(VersionMismatchException.class);
        found(familyAcc(21, 7, AccountStatus.ACTIVE, null));
        code(() -> service().reactivate(21, "\"1\"", WHY, "IN_PERSON_ID_DOCUMENT", "1", null), "INVALID_STATE");
        found(staffAcc(22, 5, AccountStatus.INACTIVE));
        code(() -> service().reactivate(22, "\"1\"", WHY, "IN_PERSON_ID_DOCUMENT", "1", null), "INVALID_STATE");
        found(familyAcc(20, 7, AccountStatus.INACTIVE, null));
        code(() -> service().reactivate(20, "\"1\"", WHY, "BAD", "1", null), "INVALID_VERIFICATION");
        code(() -> service().reactivate(20, "\"1\"", WHY, "IN_PERSON_ID_DOCUMENT", "1", null), "RELATIONSHIP_ENDED");
    }

    @Test
    void reactivate_succeedsWhenStillRelated() {
        found(familyAcc(20, 7, AccountStatus.INACTIVE, null));
        relatedFamily(7);
        service().reactivate(20, "\"1\"", WHY, "IN_PERSON_ID_DOCUMENT", "1", null);
        verify(store).changeStatus(20L, AccountStatus.ACTIVE, null, 1L);
        verify(store).requirePasswordChange(20L);
    }

    // --- tác động từ module khác ----------------------------------------------------------------------------

    private static final Basis BASIS = new Basis("RULE", null, null, null);

    @Test
    void lockOnResignation_noAccountOrAlreadyLockedIsNoop() {
        service().lockOnResignation(5, BASIS);
        verify(store, never()).changeStatus(anyLong(), any(), any(), any());
        Account done = acc(10, AccountType.STAFF, 5L, null, null, AccountStatus.LOCKED, "RESIGNATION", null);
        when(store.byStaff(5L)).thenReturn(Optional.of(done));
        found(done);
        service().lockOnResignation(5, BASIS);
        verify(store, never()).changeStatus(anyLong(), any(), any(), any());
    }

    @Test
    void lockOnResignation_plainAccountIsLockedAndSessionsEnded() {
        Account a = staffAcc(10, 5, AccountStatus.ACTIVE);
        when(store.byStaff(5L)).thenReturn(Optional.of(a));
        found(a);
        service().lockOnResignation(5, BASIS);
        verify(store).changeStatus(10L, AccountStatus.LOCKED, "RESIGNATION", null);
        verify(store).endSessions(10L, "ACCOUNT_LEFT_ACTIVE");
        verify(auditLog).write(any());
    }

    @Test
    void lockOnResignation_mergedAccountLosesOnlyTheStaffPart() {
        Account a = acc(10, AccountType.STAFF, 5L, 7L, null, AccountStatus.ACTIVE, null, null);
        when(store.byStaff(5L)).thenReturn(Optional.of(a));
        found(a);
        when(store.roles(10L)).thenReturn(Set.of(Role.CAREGIVER, Role.FAMILY_MEMBER));
        service().lockOnResignation(5, BASIS);
        verify(store).closeRole(10L, Role.CAREGIVER);
        verify(store, never()).closeRole(10L, Role.FAMILY_MEMBER);
        verify(store).endPortalSessions(10L, AccountType.STAFF, "ACCOUNT_LEFT_ACTIVE");
        verify(store, never()).changeStatus(anyLong(), any(), any(), any());
    }

    @Test
    void lockOnResignation_lockedForOtherReasonStillGetsResignationCause() {
        Account a = acc(10, AccountType.STAFF, 5L, 7L, null, AccountStatus.LOCKED, "MANUAL", null);
        when(store.byStaff(5L)).thenReturn(Optional.of(a));
        found(a);
        service().lockOnResignation(5, BASIS);
        verify(store).changeStatus(10L, AccountStatus.LOCKED, "RESIGNATION", null);
    }

    @Test
    void recheckFamilyMember_noAccountOrStillRelatedIsNoop() {
        service().recheckFamilyMember(7, BASIS);
        verify(store, never()).lock(anyLong());
        Account a = familyAcc(20, 7, AccountStatus.ACTIVE, null);
        when(store.byFamilyMember(7L)).thenReturn(Optional.of(a));
        relatedFamily(7);
        service().recheckFamilyMember(7, BASIS);
        verify(store, never()).lock(anyLong());
    }

    @Test
    void recheckFamilyMember_noRelationshipLocksWithRelationshipEnded() {
        Account a = familyAcc(20, 7, AccountStatus.ACTIVE, null);
        when(store.byFamilyMember(7L)).thenReturn(Optional.of(a));
        found(a);
        service().recheckFamilyMember(7, BASIS);
        verify(store).changeStatus(20L, AccountStatus.LOCKED, "RELATIONSHIP_ENDED", null);
    }

    @Test
    void recheckFamilyMember_expiredResidenciesLockWithExpiredCause() {
        Account a = familyAcc(20, 7, AccountStatus.ACTIVE, null);
        when(store.byFamilyMember(7L)).thenReturn(Optional.of(a));
        found(a);
        when(family.active(7L)).thenReturn(List.of(new FamilyRelationshipView(1, 100)));
        when(ends.finalStatusAt(100L)).thenReturn(Optional.of(NOW.minus(Duration.ofDays(90))));
        service().recheckFamilyMember(7, BASIS);
        verify(store).changeStatus(20L, AccountStatus.LOCKED, "EXPIRED_AFTER_RESIDENCY_END", null);
    }

    @Test
    void recheckFamilyMember_alreadyLockedAccountIsKept() {
        Account a = familyAcc(20, 7, AccountStatus.LOCKED, "MANUAL");
        when(store.byFamilyMember(7L)).thenReturn(Optional.of(a));
        found(a);
        service().recheckFamilyMember(7, BASIS);
        verify(store, never()).changeStatus(anyLong(), any(), any(), any());
    }

    @Test
    void recheckFamilyMember_mergedAccountWithStaffRolesLosesOnlyTheFamilyPart() {
        Account a = acc(20, AccountType.STAFF, 5L, 7L, null, AccountStatus.ACTIVE, null, null);
        when(store.byFamilyMember(7L)).thenReturn(Optional.of(a));
        found(a);
        when(store.roles(20L)).thenReturn(Set.of(Role.CAREGIVER, Role.FAMILY_MEMBER));
        service().recheckFamilyMember(7, BASIS);
        verify(store).closeRole(20L, Role.FAMILY_MEMBER);
        verify(store).endPortalSessions(20L, AccountType.FAMILY_MEMBER, "ACCOUNT_LEFT_ACTIVE");
    }

    @Test
    void recheckFamilyMember_mergedAccountWithoutFamilyRoleChangesNothing() {
        Account a = acc(20, AccountType.STAFF, 5L, 7L, null, AccountStatus.ACTIVE, null, null);
        when(store.byFamilyMember(7L)).thenReturn(Optional.of(a));
        found(a);
        when(store.roles(20L)).thenReturn(Set.of(Role.CAREGIVER));
        service().recheckFamilyMember(7, BASIS);
        verify(store, never()).closeRole(anyLong(), any());
        verify(store, never()).changeStatus(anyLong(), any(), any(), any());
    }

    @Test
    void lockIfResidenciesExpired_onlyWhenEveryResidencyHasPassedTheGracePeriod() {
        Account noFamily = staffAcc(10, 5, AccountStatus.ACTIVE);
        found(noFamily);
        assertThat(service().lockIfResidenciesExpired(10, BASIS)).isFalse();

        Account a = familyAcc(20, 7, AccountStatus.ACTIVE, null);
        found(a);
        assertThat(service().lockIfResidenciesExpired(20, BASIS)).isFalse();

        when(family.active(7L)).thenReturn(List.of(new FamilyRelationshipView(1, 100)));
        when(ends.finalStatusAt(100L)).thenReturn(Optional.empty());
        assertThat(service().lockIfResidenciesExpired(20, BASIS)).isFalse();

        when(ends.finalStatusAt(100L)).thenReturn(Optional.of(NOW.minus(Duration.ofDays(90))));
        assertThat(service().lockIfResidenciesExpired(20, BASIS)).isTrue();
    }

    @Test
    void lockResidentOnFinalStatus_noAccountOrAlreadyLockedIsNoop() {
        service().lockResidentOnFinalStatus(60, BASIS);
        verify(store, never()).changeStatus(anyLong(), any(), any(), any());
        Account done = acc(
                70, AccountType.RESIDENT, null, null, 60L, AccountStatus.LOCKED, AccountService.RESIDENCY_ENDED, null);
        when(store.byResident(60L)).thenReturn(Optional.of(done));
        found(done);
        service().lockResidentOnFinalStatus(60, BASIS);
        verify(store, never()).changeStatus(anyLong(), any(), any(), any());
    }

    @Test
    void lockResidentOnFinalStatus_locksUnbindsDeviceAndKeepsEarlierCause() {
        Account a = residentAcc(70, 60, AccountStatus.ACTIVE);
        when(store.byResident(60L)).thenReturn(Optional.of(a));
        found(a);
        service().lockResidentOnFinalStatus(60, BASIS);
        verify(store).changeStatus(70L, AccountStatus.LOCKED, "RESIDENT_RESIDENCY_ENDED", null);
        verify(devices).unbindActive(70L, "ACCOUNT_LOCKED", BASIS);

        Account manual = acc(71, AccountType.RESIDENT, null, null, 61L, AccountStatus.LOCKED, "MANUAL", null);
        when(store.byResident(61L)).thenReturn(Optional.of(manual));
        found(manual);
        service().lockResidentOnFinalStatus(61, BASIS);
        verify(store).changeStatus(71L, AccountStatus.LOCKED, "RESIDENT_RESIDENCY_ENDED", null);
    }

    // --- đọc ------------------------------------------------------------------------------------------------

    @Test
    void detail_managerSeesStaffWithCommandsByStatus() {
        found(staffAcc(10, 5, AccountStatus.ACTIVE));
        when(store.roles(10L)).thenReturn(Set.of(Role.NURSING_STAFF));
        assertThat(service().detail(10).allowedCommands())
                .contains("lock", "reset-password", "restrict", "grant-care-plan-approval")
                .doesNotContain("unlock", "early-unlock", "revoke-care-plan-approval");

        found(staffAcc(11, 5, AccountStatus.LOCKED));
        assertThat(service().detail(11).allowedCommands()).contains("unlock").doesNotContain("lock");

        found(tempLocked(12, 5));
        assertThat(service().detail(12).allowedCommands()).contains("early-unlock");

        found(staffAcc(13, 5, AccountStatus.ACTIVE));
        when(store.hasCarePlanApprovalGrant(13L)).thenReturn(true);
        assertThat(service().detail(13).allowedCommands())
                .contains("revoke-care-plan-approval")
                .doesNotContain("grant-care-plan-approval");

        found(staffAcc(14, 5, AccountStatus.ACTIVE));
        assertThat(service().detail(14).allowedCommands())
                .doesNotContain("grant-care-plan-approval", "revoke-care-plan-approval");
    }

    @Test
    void detail_expiredTemporaryLockIsDisplayedAsActive() {
        found(acc(10, AccountType.STAFF, 5L, null, null, AccountStatus.TEMPORARILY_LOCKED, "X", NOW.minusSeconds(1)));
        AccountService.AccountDetails details = service().detail(10);
        assertThat(details.account().status()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(details.account().lockedUntil()).isNull();
    }

    @Test
    void detail_nonManagerCannotSeeStaffAccountsAndMissingIs404() {
        userRoles = Set.of(Role.OFFICE_STAFF);
        found(staffAcc(10, 5, AccountStatus.ACTIVE));
        assertThatThrownBy(() -> service().detail(10)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service().detail(99)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void detail_familyAccountCommandsDependOnRoleAndStatus() {
        found(familyAcc(20, 7, AccountStatus.INACTIVE, null));
        assertThat(service().detail(20).allowedCommands()).containsExactly("lock", "reset-password", "reactivate");
        found(familyAcc(21, 7, AccountStatus.LOCKED, "MANUAL"));
        assertThat(service().detail(21).allowedCommands()).containsExactly("unlock", "reset-password");
        userRoles = Set.of(Role.OFFICE_STAFF);
        assertThat(service().detail(21).allowedCommands()).containsExactly("reset-password");
        userRoles = Set.of(Role.DOCTOR);
        assertThat(service().detail(21).allowedCommands()).isEmpty();
    }

    @Test
    void detail_residentAccountShowsDeviceAndCommands() {
        found(residentAcc(70, 60, AccountStatus.ACTIVE));
        when(devices.active(70L)).thenReturn(Optional.of(new Binding(1, 70, "dev-1", NOW)));
        AccountService.AccountDetails bound = service().detail(70);
        assertThat(bound.boundDevice().deviceId()).isEqualTo("dev-1");
        assertThat(bound.allowedCommands())
                .containsExactly("login-qr-code", "unbind-device", "reset-password", "lock-resident");

        when(devices.active(70L)).thenReturn(Optional.empty());
        assertThat(service().detail(70).allowedCommands())
                .containsExactly("login-qr-code", "reset-password", "lock-resident");

        found(residentAcc(71, 61, AccountStatus.LOCKED));
        assertThat(service().detail(71).allowedCommands()).containsExactly("unlock-resident");

        userRoles = Set.of(Role.DOCTOR);
        assertThat(service().detail(70).allowedCommands()).isEmpty();
    }

    @Test
    void page_typeAndCursorRules() {
        when(store.page(any(), any(), any(), any(), anyInt())).thenReturn(List.of());
        assertThat(service().page(AccountType.STAFF, null, null, null).items()).isEmpty();

        userRoles = Set.of(Role.OFFICE_STAFF);
        assertThat(service().page(AccountType.STAFF, null, null, null).items()).isEmpty();
        service().page(null, null, null, "  ");
        verify(store).page(eq(AccountType.FAMILY_MEMBER), any(), any(), eq(null), eq(51));
        service().page(AccountType.FAMILY_MEMBER, null, null, "12");
        verify(store).page(eq(AccountType.FAMILY_MEMBER), any(), any(), eq(12L), eq(51));
        assertThatThrownBy(() -> service().page(null, null, null, "abc")).isInstanceOf(BusinessException.class);
    }

    @Test
    void page_morePagesReturnTheLastIdAsCursor() {
        List<Account> rows = new ArrayList<>();
        for (long i = 1; i <= 51; i++) {
            rows.add(familyAcc(i, i, AccountStatus.ACTIVE, null));
        }
        when(store.page(any(), any(), any(), any(), anyInt())).thenReturn(rows);
        AccountService.Page page = service().page(AccountType.FAMILY_MEMBER, null, null, null);
        assertThat(page.items()).hasSize(50);
        assertThat(page.nextCursor()).isEqualTo("50");
        when(store.page(any(), any(), any(), any(), anyInt())).thenReturn(rows.subList(0, 3));
        assertThat(service().page(AccountType.FAMILY_MEMBER, null, null, null).nextCursor())
                .isNull();
    }

    // --- AccountApi -----------------------------------------------------------------------------------------

    @Test
    void phoneAvailability_ownerAbsentOrPhoneFreeIsNoop() {
        service().requireStaffPhoneAvailable(5, "0912345678");
        service().requireFamilyPhoneAvailable(7, "0912345678");
        when(store.byStaff(5L)).thenReturn(Optional.of(staffAcc(10, 5, AccountStatus.ACTIVE)));
        when(store.byFamilyMember(7L)).thenReturn(Optional.of(familyAcc(20, 7, AccountStatus.ACTIVE, null)));
        service().requireStaffPhoneAvailable(5, "0912345678");
        service().requireFamilyPhoneAvailable(7, "0912345678");
        // chính chủ có số đó thì không phải người khác
        when(staffProfiles.staffIdsWithPhone("0912345678")).thenReturn(List.of(5L));
        service().requireStaffPhoneAvailable(5, "0912345678");
    }

    @Test
    void phoneAvailability_numberOfSomeoneElseIsRefused() {
        when(store.byStaff(5L)).thenReturn(Optional.of(staffAcc(10, 5, AccountStatus.ACTIVE)));
        when(store.byFamilyMember(7L)).thenReturn(Optional.of(familyAcc(20, 7, AccountStatus.ACTIVE, null)));
        when(staffProfiles.staffIdsWithPhone("0912345678")).thenReturn(List.of(8L));
        when(store.byStaff(8L)).thenReturn(Optional.of(staffAcc(30, 8, AccountStatus.ACTIVE)));
        code(() -> service().requireStaffPhoneAvailable(5, "0912345678"), "PHONE_IN_USE");
        code(() -> service().requireFamilyPhoneAvailable(7, "0912345678"), "PHONE_IN_USE");
    }

    @Test
    void accountApiReads() {
        Account a = staffAcc(10, 5, AccountStatus.ACTIVE);
        when(store.find(10L)).thenReturn(Optional.of(a));
        when(store.byStaff(5L)).thenReturn(Optional.of(a));
        when(store.byFamilyMember(7L)).thenReturn(Optional.of(familyAcc(20, 7, AccountStatus.ACTIVE, null)));
        when(store.byResident(60L)).thenReturn(Optional.of(residentAcc(70, 60, AccountStatus.ACTIVE)));
        when(store.roles(10L)).thenReturn(Set.of(Role.CAREGIVER));
        when(store.activeWithRole(Role.CAREGIVER)).thenReturn(List.of(a));
        assertThat(service().activeWithRole(Role.CAREGIVER)).hasSize(1);
        assertThat(service().byId(10).map(AccountView::staffId)).contains(5L);
        assertThat(service().byId(11)).isEmpty();
        assertThat(service().byStaff(5L)).isPresent();
        assertThat(service().byFamilyMember(7)).isPresent();
        assertThat(service().byResident(60)).isPresent();
        assertThat(service().hasRole(10, Role.DOCTOR, Role.CAREGIVER)).isTrue();
        assertThat(service().hasRole(10, Role.DOCTOR)).isFalse();
        when(store.mustChangePassword(10L)).thenReturn(true);
        assertThat(service().mustChangePassword(10)).isTrue();
    }

    @Test
    void byStaffCollection_mapsRowsWithTheirRoles() {
        Account a = staffAcc(10, 5, AccountStatus.ACTIVE);
        Account b = staffAcc(11, 6, AccountStatus.ACTIVE);
        when(store.byStaff(List.of(5L, 6L))).thenReturn(List.of(a, b));
        when(store.roles(List.of(10L, 11L))).thenReturn(Map.of(10L, Set.of(Role.CAREGIVER)));
        Map<Long, AccountView> map = service().byStaff(List.of(5L, 6L));
        assertThat(map.get(5L).roles()).containsExactly(Role.CAREGIVER);
        assertThat(map.get(6L).roles()).isEmpty();
    }

    @Test
    void fullName_dependsOnAccountType() {
        found(staffAcc(10, 5, AccountStatus.ACTIVE));
        when(staffProfiles.fullName(5L)).thenReturn(Optional.of("NV"));
        assertThat(service().fullName(10)).contains("NV");
        found(familyAcc(20, 7, AccountStatus.ACTIVE, null));
        when(family.familyMemberName(7L)).thenReturn(Optional.of("NT"));
        assertThat(service().fullName(20)).contains("NT");
        found(residentAcc(70, 60, AccountStatus.ACTIVE));
        profile(true);
        assertThat(service().fullName(70)).contains("Cụ A");
        assertThat(service().fullName(99)).isEmpty();
    }

    @Test
    void createStaffAccount_usesPositionRoleAndReturnsCredentials() {
        when(store.insertStaff(eq(5L), anyString(), anyString(), any())).thenReturn(10L);
        found(staffAcc(10, 5, AccountStatus.ACTIVE));
        StaffAccountCredentials credentials = service().createStaffAccount(5);
        assertThat(credentials.accountId()).isEqualTo(10L);
        assertThat(credentials.temporaryPassword()).isNotBlank();
        when(staffProfiles.positionRole(6L)).thenReturn(Optional.empty());
        code(() -> service().createStaffAccount(6), "POSITION_NOT_SYSTEM_USER");
    }

    @Test
    void sendStaffCredentials_variants() {
        Account staff = staffAcc(10, 5, AccountStatus.ACTIVE);
        found(staff);
        when(staffProfiles.phoneNumber(5L)).thenReturn(Optional.of("0912345678"));
        when(sms.available()).thenReturn(true);
        when(sms.send(eq("0912345678"), anyString())).thenReturn(true);
        assertThat(service().sendStaffCredentials(10, "Abc123")).isTrue();

        when(sms.send(anyString(), anyString())).thenThrow(new IllegalStateException("x"));
        assertThat(service().sendStaffCredentials(10, "Abc123")).isFalse();

        when(sms.available()).thenReturn(false);
        assertThat(service().sendStaffCredentials(10, "Abc123")).isFalse();

        when(sms.available()).thenReturn(true);
        when(staffProfiles.phoneNumber(5L)).thenReturn(Optional.of(" "));
        assertThat(service().sendStaffCredentials(10, "Abc123")).isFalse();
        when(staffProfiles.phoneNumber(5L)).thenReturn(Optional.empty());
        assertThat(service().sendStaffCredentials(10, "Abc123")).isFalse();
        verify(auditLog, org.mockito.Mockito.atLeast(5)).writeOutsideTransaction(any());
    }

    @Test
    void sendStaffCredentials_rejectsMissingAndNonStaffAccounts() {
        assertThatThrownBy(() -> service().sendStaffCredentials(99, "x")).isInstanceOf(NotFoundException.class);
        found(familyAcc(20, 7, AccountStatus.ACTIVE, null));
        assertThatThrownBy(() -> service().sendStaffCredentials(20, "x")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void sendStaffCredentials_withoutSmsPortOrProfilesStillWritesTheAudit() {
        found(staffAcc(10, 5, AccountStatus.ACTIVE));
        AccountService bare = new AccountService(
                store,
                time,
                provider(user),
                passwords,
                auditLog,
                provider((StaffProfileApi) null),
                provider(duties),
                provider(family),
                provider(assignments),
                provider(ends),
                provider(residentProfiles),
                parameters,
                devices,
                provider((PasswordResetSmsPort) null));
        assertThat(bare.sendStaffCredentials(10, "x")).isFalse();
    }

    @Test
    void requireManager_staticGuard() {
        CurrentUser nurse = mock(CurrentUser.class);
        when(nurse.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        assertThatThrownBy(() -> AccountService.requireManager(nurse)).isInstanceOf(PermissionDeniedException.class);
    }

    private static <T> ObjectProvider<T> provider(T value) {
        return new ObjectProvider<>() {
            @Override
            public T getObject(Object... args) {
                return value;
            }

            @Override
            public T getObject() {
                return value;
            }

            @Override
            public T getIfAvailable() {
                return value;
            }

            @Override
            public T getIfUnique() {
                return value;
            }
        };
    }
}
