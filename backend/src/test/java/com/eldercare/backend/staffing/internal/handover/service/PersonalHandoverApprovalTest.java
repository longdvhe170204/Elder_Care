package com.eldercare.backend.staffing.internal.handover.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.*;
import com.eldercare.backend.administration.account.api.dto.*;
import com.eldercare.backend.administration.account.api.spi.DutyApi;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.care.api.TaskHandoverApi;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.*;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.incident.api.AlertHandoverApi;
import com.eldercare.backend.staffing.internal.handover.domain.PersonalHandoverGiven;
import com.eldercare.backend.staffing.internal.handover.domain.PersonalHandoverGiven.*;
import com.eldercare.backend.staffing.internal.handover.persistence.PersonalHandoverStore;
import com.eldercare.backend.staffing.internal.shift.domain.WorkShift;
import com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore;
import com.eldercare.backend.staffing.internal.staff.persistence.StaffStore;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;

/** Q-476: duyệt không chuyển việc; chỉ người được chỉ định nhận mới chuyển cả gói. */
class PersonalHandoverApprovalTest {
    PersonalHandoverStore store = mock(PersonalHandoverStore.class);
    ShiftStore shifts = mock(ShiftStore.class);
    StaffStore staff = mock(StaffStore.class);
    HandoverAccess access = mock(HandoverAccess.class);
    ObjectProvider<CurrentUser> users = mock(ObjectProvider.class);
    AccountApi accounts = mock(AccountApi.class);
    TaskHandoverApi tasks = mock(TaskHandoverApi.class);
    AlertHandoverApi alerts = mock(AlertHandoverApi.class);
    HandoverNotifications notifications = mock(HandoverNotifications.class);
    BusinessTime time = mock(BusinessTime.class);
    DutyApi duties = mock(DutyApi.class);
    AuditLogApi audit = mock(AuditLogApi.class);
    PersonalHandoverService service;
    Instant now = Instant.parse("2036-02-01T01:00:00Z");
    PersonalHandoverGiven given;
    CurrentUser manager = user(10, Role.FLOOR_MANAGER), receiver = user(20, Role.NURSING_STAFF);

    @BeforeEach
    void setup() {
        service = new PersonalHandoverService(
                store,
                shifts,
                staff,
                access,
                users,
                accounts,
                tasks,
                alerts,
                notifications,
                mock(ApplicationEventPublisher.class),
                time,
                mock(ParameterApi.class),
                duties,
                audit,
                mock(com.eldercare.backend.staffing.internal.assignment.persistence.AssignmentStore.class));
        given = new PersonalHandoverGiven(
                30, 40, 1, now, new Details("CAREGIVER", 50, 40, List.of(new Item("CARE_TASK", 60))));
        when(store.open(30, 40, 1)).thenReturn(Optional.of(given));
        when(time.now()).thenReturn(now);
        when(duties.assignedFloorManager(50, now)).thenReturn(Optional.of(10L));
        when(users.getObject()).thenReturn(manager);
        when(store.approval(given)).thenReturn(Optional.empty());
        var shift = mock(WorkShift.class);
        when(shift.id()).thenReturn(40L);
        when(shift.startsAt()).thenReturn(now.minusSeconds(3600));
        when(shift.endsAt()).thenReturn(now.plusSeconds(3600));
        when(shift.scopeId()).thenReturn(50L);
        when(shifts.shift(eq(40L), anyBoolean())).thenReturn(shift);
        when(accounts.byStaff(20))
                .thenReturn(Optional.of(new AccountView(
                        120, AccountType.STAFF, AccountStatus.ACTIVE, Set.of(Role.NURSING_STAFF), 20L)));
        when(accounts.byStaff(30))
                .thenReturn(Optional.of(
                        new AccountView(130, AccountType.STAFF, AccountStatus.ACTIVE, Set.of(Role.CAREGIVER), 30L)));
        when(access.present(eq(shift), any())).thenReturn(true);
        when(access.inWindow(shift)).thenReturn(true);
        when(access.permitted(any(), any(), anyBoolean(), any())).thenReturn(true);
        var profile = mock(com.eldercare.backend.staffing.internal.staff.domain.StaffProfile.class);
        when(profile.status()).thenReturn("WORKING");
        when(staff.find(20)).thenReturn(Optional.of(profile));
        when(tasks.openOf(40, 30)).thenReturn(List.of(60L));
    }

    @Test
    void Q476_approveCarerToNurse_doesNotTransfer() {
        service.approve(given.key(), 20);
        verify(store).approve(eq(given), eq(20L), eq(10L), eq(now));
        verify(tasks, never()).transfer(any(), anyLong(), anyLong(), anyLong());
        verify(alerts, never()).transferHeld(any(), anyLong(), anyLong(), anyString());
    }

    @Test
    void Q476_receiveRequiresApprovalAndExactRecipient() {
        when(users.getObject()).thenReturn(receiver);
        assertThatThrownBy(() -> service.receive(given.key())).isInstanceOf(ConditionNotMetException.class);
        when(store.approval(given)).thenReturn(Optional.of(new PersonalHandoverGiven.Approval(21, 10, now)));
        assertThatThrownBy(() -> service.receive(given.key())).isInstanceOf(PermissionDeniedException.class);
        verify(tasks, never()).transfer(any(), anyLong(), anyLong(), anyLong());
    }

    @Test
    void Q476_wrongManagerAndReverseRoleAreRejected() {
        var otherManager = user(11, Role.FLOOR_MANAGER);
        when(users.getObject()).thenReturn(otherManager);
        assertThatThrownBy(() -> service.approve(given.key(), 20)).isInstanceOf(PermissionDeniedException.class);
        when(users.getObject()).thenReturn(manager);
        given = new PersonalHandoverGiven(
                30, 40, 1, now, new Details("NURSING_STAFF", 50, 40, List.of(new Item("CARE_TASK", 60))));
        when(store.open(30, 40, 1)).thenReturn(Optional.of(given));
        when(accounts.byStaff(20))
                .thenReturn(Optional.of(
                        new AccountView(120, AccountType.STAFF, AccountStatus.ACTIVE, Set.of(Role.CAREGIVER), 20L)));
        assertThatThrownBy(() -> service.approve(given.key(), 20)).isInstanceOf(ConditionNotMetException.class);
    }

    @Test
    void Q476_approvedRecipientReceivesAndConditionsAreRechecked() {
        when(users.getObject()).thenReturn(receiver);
        when(store.approval(given)).thenReturn(Optional.of(new PersonalHandoverGiven.Approval(20, 10, now)));
        when(tasks.takeoverProblems(any(), eq(20L), any())).thenReturn(List.of("Chứng chỉ đã hết hạn"));
        assertThatThrownBy(() -> service.receive(given.key())).isInstanceOf(ConditionNotMetException.class);
        verify(tasks, never()).transfer(any(), anyLong(), anyLong(), anyLong());
        when(tasks.takeoverProblems(any(), eq(20L), any())).thenReturn(List.of());
        when(access.permitted(eq(Operation.CONFIRM), any(), anyBoolean(), any()))
                .thenReturn(false);
        when(store.pending(Instant.EPOCH)).thenReturn(List.of(given));
        assertThat(service.visible().getFirst().allowedCommands()).doesNotContain("receive");
        assertThatThrownBy(() -> service.receive(given.key())).isInstanceOf(PermissionDeniedException.class);
        when(access.permitted(eq(Operation.CONFIRM), any(), anyBoolean(), any()))
                .thenReturn(true);
        assertThat(service.visible().getFirst().allowedCommands()).contains("receive");
        service.receive(given.key());
        verify(tasks).transfer(List.of(60L), 30, 20, 40);
        verify(store).close(eq(given), eq(true), any());
    }

    static CurrentUser user(long staffId, Role role) {
        var u = mock(CurrentUser.class);
        when(u.staffId()).thenReturn(Optional.of(staffId));
        when(u.roles()).thenReturn(Set.of(role));
        when(u.accountId()).thenReturn(staffId + 100);
        return u;
    }
}
