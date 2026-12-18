package com.eldercare.backend.admission.internal.change.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.account.api.dto.AccountStatus;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.AccountView;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.approval.api.ApprovalRequestApi;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.administration.approval.api.dto.ApprovalStatus;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterValue;
import com.eldercare.backend.administration.shared.api.dto.EntityRef;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.admission.api.UnitPriceApi;
import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.api.events.AddendumApplied;
import com.eldercare.backend.admission.api.events.AddendumAppliedNotice;
import com.eldercare.backend.admission.api.events.AddendumPendingSignatureNotice;
import com.eldercare.backend.admission.api.events.DepositAmountChanged;
import com.eldercare.backend.admission.api.events.ResidenceTypeChanged;
import com.eldercare.backend.admission.api.events.ResidencyChangeOutcomeNotice;
import com.eldercare.backend.admission.api.events.ResidencyChangeReturnedToDraft;
import com.eldercare.backend.admission.api.events.ResidencyChangeSubmittedNotice;
import com.eldercare.backend.admission.internal.change.domain.Addendum;
import com.eldercare.backend.admission.internal.change.domain.ChangeConfirmationRequest;
import com.eldercare.backend.admission.internal.change.domain.ChangeType;
import com.eldercare.backend.admission.internal.change.domain.RepresentativeConfirmation;
import com.eldercare.backend.admission.internal.change.persistence.AddendumStore;
import com.eldercare.backend.admission.internal.change.persistence.ResidentOpinionStore;
import com.eldercare.backend.admission.internal.contract.domain.Contract;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent;
import com.eldercare.backend.admission.internal.contract.domain.ContractVersion;
import com.eldercare.backend.admission.internal.contract.persistence.ContractStore;
import com.eldercare.backend.admission.internal.transition.service.ResidencyLock;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.AssessmentApi;
import com.eldercare.backend.resident.api.CareLevelApi;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.IdentityView;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import com.eldercare.backend.roombedallocation.api.BedAllocationCommandApi;
import com.eldercare.backend.roombedallocation.api.LocationStructureApi;
import com.eldercare.backend.roombedallocation.api.RoomPolicyApi;
import com.eldercare.backend.roombedallocation.api.dto.RoomTypeRef;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Nhánh luồng của {@link ResidencyChangeHandler}: duyệt tạo phụ lục, dời giữ giường khi ký muộn, trả về Nháp, gửi duyệt,
 * áp dụng phụ lục, điều kiện áp dụng và các việc liên quan tới chuyển giường gấp.
 */
class ResidencyChangeHandlerFlowBranchTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 6);
    private static final LocalDate EFFECTIVE = LocalDate.of(2026, 12, 20);
    private static final Instant NOW = Instant.parse("2026-12-06T03:00:00Z");

    private ContractStore contracts;
    private AddendumStore addenda;
    private ResidencyChangeRules rules;
    private ResidencyLock lock;
    private AddendumClosing closing;
    private CareLevelApi careLevels;
    private UnitPriceApi prices;
    private AuditLogApi auditLog;
    private ApplicationEventPublisher events;
    private AccountApi accounts;
    private BedAllocationCommandApi beds;
    private LocationStructureApi structure;
    private ApprovalRequestApi approvals;
    private ChangeConfirmations confirmations;
    private ResidentApi residents;
    private ParameterApi parameters;
    private ResidencyChangeHandler handler;

    @BeforeEach
    void setUp() {
        contracts = mock(ContractStore.class);
        addenda = mock(AddendumStore.class);
        rules = mock(ResidencyChangeRules.class);
        lock = mock(ResidencyLock.class);
        closing = mock(AddendumClosing.class);
        careLevels = mock(CareLevelApi.class);
        prices = mock(UnitPriceApi.class);
        auditLog = mock(AuditLogApi.class);
        events = mock(ApplicationEventPublisher.class);
        accounts = mock(AccountApi.class);
        beds = mock(BedAllocationCommandApi.class);
        structure = mock(LocationStructureApi.class);
        approvals = mock(ApprovalRequestApi.class);
        confirmations = mock(ChangeConfirmations.class);
        residents = mock(ResidentApi.class);
        parameters = mock(ParameterApi.class);
        BusinessTime time = mock(BusinessTime.class);
        when(time.today()).thenReturn(TODAY);
        when(time.now()).thenReturn(NOW);
        ParameterValue months = mock(ParameterValue.class);
        when(months.asInt()).thenReturn(2);
        when(parameters.read(any())).thenReturn(months);
        handler = new ResidencyChangeHandler(
                confirmations,
                provider(mock(AssessmentApi.class)),
                mock(ResidentOpinionStore.class),
                provider(beds),
                provider(structure),
                provider(approvals),
                contracts,
                addenda,
                rules,
                lock,
                closing,
                careLevels,
                prices,
                auditLog,
                events,
                time,
                provider(mock(com.eldercare.backend.administration.account.api.CurrentUser.class)),
                provider(mock(com.eldercare.backend.admission.api.spi.RepresentativePort.class)),
                provider(accounts),
                provider(residents),
                parameters,
                provider(roomPolicy()));
    }

    private static RoomPolicyApi roomPolicy() {
        RoomPolicyApi policy = mock(RoomPolicyApi.class);
        when(policy.currentRoomAllows(anyLong(), any())).thenReturn(true);
        return policy;
    }

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> provider(T value) {
        ObjectProvider<T> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(value);
        when(provider.getIfAvailable()).thenReturn(value);
        return provider;
    }

    // --- dữ liệu -----------------------------------------------------------------------------------------------

    private static JsonNode json(String text) {
        return JSON.readTree(text);
    }

    private static Contract contract(LocalDate end, LocalDate overdueSince) {
        ContractContent content = new ContractContent(
                ResidenceType.LONG_TERM_RESIDENTIAL,
                LocalDate.of(2026, 1, 1),
                null,
                CareLevel.BASIC,
                3L,
                9L,
                BillingPeriod.MONTH,
                List.of(),
                false,
                BigDecimal.ZERO,
                null,
                List.of(),
                null);
        return new Contract(
                1,
                "HD-1",
                20,
                content,
                end,
                null,
                null,
                null,
                null,
                false,
                null,
                null,
                null,
                overdueSince,
                null,
                1,
                1,
                Instant.EPOCH);
    }

    private static final String LONG_TERM_BASE = "{\"residenceType\":\"LONG_TERM_RESIDENTIAL\",\"careLevel\":\"BASIC\","
            + "\"roomTypeId\":3,\"residencyFeeBillingPeriod\":\"MONTH\",\"startDate\":\"2026-01-01\","
            + "\"endDate\":\"2026-12-31\",\"services\":[]}";
    private static final String DAY_CARE_BASE = "{\"residenceType\":\"DAY_CARE\",\"careLevel\":\"BASIC\","
            + "\"residencyFeeBillingPeriod\":\"MONTH\",\"startDate\":\"2026-01-01\",\"services\":[],"
            + "\"arrivalSchedule\":[]}";

    private void base(String content, LocalDate end, LocalDate overdueSince) {
        Contract c = contract(end, overdueSince);
        when(contracts.find(1L)).thenReturn(Optional.of(c));
        when(contracts.lock(1L)).thenReturn(Optional.of(c));
        when(contracts.latestVersion(1L))
                .thenReturn(Optional.of(new ContractVersion(1, 1, 0, LocalDate.of(2026, 1, 1), null, json(content))));
    }

    private static ApprovalRequestView request(String status, long requesterId, String content, LocalDate actual) {
        return new ApprovalRequestView(
                7,
                "REQ-7",
                ResidencyChangeHandler.TYPE,
                status,
                json(content),
                new Target("M02.CONTRACT", "1", 20L, null),
                requesterId,
                Instant.EPOCH,
                null,
                EFFECTIVE,
                actual,
                null,
                null,
                null,
                null,
                false,
                null,
                null,
                false,
                null,
                null,
                null,
                1);
    }

    private static ApprovalRequestView request(String content) {
        return request(ApprovalStatus.APPROVED, 50, content, EFFECTIVE);
    }

    private static final String DURATION =
            "{\"contractId\":1,\"changeTypes\":[\"DURATION\"],\"newValue\":{\"endDate\":\"2027-03-01\"}}";
    private static final String SHORTER_DURATION =
            "{\"contractId\":1,\"changeTypes\":[\"DURATION\"],\"newValue\":{\"endDate\":\"2026-10-01\"}}";
    private static final String BED = "{\"contractId\":1,\"changeTypes\":[\"BED\"],\"newValue\":{\"newBedId\":5}}";
    private static final String BED_AFTER_URGENT = "{\"contractId\":1,\"changeTypes\":[\"BED\"],"
            + "\"newValue\":{\"newBedId\":5},\"reference\":{\"type\":\"BED_TRANSFER_ORDER\",\"id\":88}}";
    private static final String FIRST_BED = "{\"contractId\":1,\"changeTypes\":[\"RESIDENCE_TYPE\",\"BED\"],"
            + "\"newValue\":{\"residenceType\":\"LONG_TERM_RESIDENTIAL\",\"newBedId\":5}}";
    private static final String RESIDENCE_TYPE = "{\"contractId\":1,\"changeTypes\":[\"RESIDENCE_TYPE\"],"
            + "\"newValue\":{\"residenceType\":\"SHORT_TERM_RESIDENTIAL\",\"endDate\":\"2027-01-31\"}}";
    private static final String DEPOSIT = "{\"contractId\":1,\"changeTypes\":[\"DURATION\"],"
            + "\"newValue\":{\"endDate\":\"2027-03-01\",\"depositAmount\":7000000}}";

    private List<Object> published() {
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(events, org.mockito.Mockito.atLeast(0)).publishEvent(captor.capture());
        return captor.getAllValues();
    }

    private void account(long id, AccountType type, Set<Role> roles, Long staffId) {
        when(accounts.byId(id))
                .thenReturn(Optional.of(new AccountView(id, type, AccountStatus.ACTIVE, roles, staffId)));
    }

    // --- onApprove ---------------------------------------------------------------------------------------------

    @Test
    void onApprove_createsAPendingSignatureAddendumAndLocksTheAttributes() {
        base(LONG_TERM_BASE, LocalDate.of(2026, 12, 31), null);
        when(addenda.insert(anyLong(), anyLong(), any(), any(), any(), any(), any(), anyBoolean(), any()))
                .thenReturn(99L);
        handler.onApprove(request(DURATION), EFFECTIVE);
        verify(lock).lock(20L);
        verify(addenda)
                .insert(
                        eq(1L),
                        eq(7L),
                        eq(Set.of(ChangeType.DURATION)),
                        any(),
                        any(),
                        eq(EFFECTIVE),
                        eq(NOW),
                        eq(true),
                        eq(Addendum.Status.PENDING_SIGNATURE));
        verify(addenda).addAttributes(7L, 1L, 20L, Set.of(ChangeType.DURATION), 50L);
        verify(addenda).setPending(7L, true);
        verify(auditLog).write(any());
        assertThat(published())
                .anySatisfy(e -> assertThat(e).isInstanceOfSatisfying(AddendumPendingSignatureNotice.class, n -> {
                    assertThat(n.addendumId()).isEqualTo(99L);
                    assertThat(n.effectiveDate()).isEqualTo(EFFECTIVE);
                }));
    }

    @Test
    void onApprove_unknownContractIsNotFound() {
        when(contracts.find(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> handler.onApprove(request(DURATION), EFFECTIVE))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void onApprove_contractThatCannotBeLockedIsNotFound() {
        base(LONG_TERM_BASE, null, null);
        when(contracts.lock(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> handler.onApprove(request(DURATION), EFFECTIVE))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void onApprove_anotherRequestHoldingTheSameAttributeIsReportedAsUnmet() {
        base(LONG_TERM_BASE, null, null);
        doThrow(new DuplicateKeyException("dup")).when(addenda).setPending(7L, true);
        assertThatThrownBy(() -> handler.onApprove(request(DURATION), EFFECTIVE))
                .isInstanceOfSatisfying(
                        ConditionNotMetException.class,
                        e -> assertThat(e.getMessage()).isNotNull());
        verify(auditLog, never()).write(any());
    }

    @Test
    void onApprove_afterUrgentTransferReportsTheApprovalToTheBedModule() {
        base(LONG_TERM_BASE, null, null);
        handler.onApprove(request(BED_AFTER_URGENT), EFFECTIVE);
        verify(beds).urgentTransferRequestResult(88L, true);
        verify(beds, never()).reserveScheduledTransfer(anyLong(), anyLong(), anyLong(), any());
    }

    @Test
    void onApprove_dayCareToResidentialReservesTheFirstAllocation() {
        base(DAY_CARE_BASE, null, null);
        handler.onApprove(request(FIRST_BED), EFFECTIVE);
        verify(beds).reserveFirstAllocation(eq(7L), eq(20L), eq(5L), eq(EFFECTIVE), any(), any());
        verify(beds, never()).reserveScheduledTransfer(anyLong(), anyLong(), anyLong(), any());
    }

    @Test
    void onApprove_bedChangeReservesAScheduledTransfer() {
        base(LONG_TERM_BASE, null, null);
        handler.onApprove(request(BED), EFFECTIVE);
        verify(beds).reserveScheduledTransfer(7L, 20L, 5L, EFFECTIVE);
    }

    @Test
    void onApprove_changeWithoutABedTouchesNoAllocation() {
        base(LONG_TERM_BASE, null, null);
        handler.onApprove(request(DURATION), EFFECTIVE);
        verify(beds, never()).reserveScheduledTransfer(anyLong(), anyLong(), anyLong(), any());
        verify(beds, never()).reserveFirstAllocation(anyLong(), anyLong(), anyLong(), any(), any(), any());
    }

    // --- moveReservation ---------------------------------------------------------------------------------------

    @Test
    void moveReservation_afterUrgentTransferDoesNothing() {
        handler.moveReservation(request(BED_AFTER_URGENT), EFFECTIVE.plusDays(5));
        verify(beds, never()).cancelScheduledAllocation(anyLong(), any());
    }

    @Test
    void moveReservation_requestWithoutABedDoesNothing() {
        handler.moveReservation(request(DURATION), EFFECTIVE.plusDays(5));
        verify(beds, never()).cancelScheduledAllocation(anyLong(), any());
    }

    @Test
    void moveReservation_nonBedChangeCarryingABedIdDoesNothing() {
        base(LONG_TERM_BASE, null, null);
        String content = "{\"contractId\":1,\"changeTypes\":[\"DURATION\"],"
                + "\"newValue\":{\"endDate\":\"2027-03-01\",\"newBedId\":5}}";
        handler.moveReservation(request(content), EFFECTIVE.plusDays(5));
        verify(beds, never()).cancelScheduledAllocation(anyLong(), any());
    }

    @Test
    void moveReservation_unknownContractIsNotFound() {
        when(contracts.find(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> handler.moveReservation(request(BED), EFFECTIVE.plusDays(5)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void moveReservation_bedChangeMovesTheScheduledTransfer() {
        base(LONG_TERM_BASE, null, null);
        LocalDate later = EFFECTIVE.plusDays(5);
        when(beds.checkScheduledReservation(20L, 5L, later)).thenReturn(List.of());
        handler.moveReservation(request(BED), later);
        verify(beds).cancelScheduledAllocation(eq(7L), any(Reason.class));
        verify(beds).reserveScheduledTransfer(7L, 20L, 5L, later);
        verify(beds, never()).reserveFirstAllocation(anyLong(), anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void moveReservation_bedChangeThatNoLongerFitsIsReportedAndNotReserved() {
        base(LONG_TERM_BASE, null, null);
        LocalDate later = EFFECTIVE.plusDays(5);
        when(beds.checkScheduledReservation(20L, 5L, later))
                .thenReturn(List.of(new UnmetCondition("BED_OCCUPIED", "Giường đã có người")));
        assertThatThrownBy(() -> handler.moveReservation(request(BED), later))
                .isInstanceOf(ConditionNotMetException.class);
        verify(beds, never()).reserveScheduledTransfer(anyLong(), anyLong(), anyLong(), any());
    }

    @Test
    void moveReservation_firstAllocationMovesTheFirstReservation() {
        base(DAY_CARE_BASE, null, null);
        LocalDate later = EFFECTIVE.plusDays(5);
        when(beds.checkFirstAllocationReservation(eq(20L), eq(5L), eq(later), any(), any()))
                .thenReturn(List.of());
        handler.moveReservation(request(FIRST_BED), later);
        verify(beds).cancelScheduledAllocation(eq(7L), any(Reason.class));
        verify(beds).reserveFirstAllocation(eq(7L), eq(20L), eq(5L), eq(later), any(), any());
        verify(beds, never()).reserveScheduledTransfer(anyLong(), anyLong(), anyLong(), any());
    }

    @Test
    void moveReservation_firstAllocationThatNoLongerFitsIsReported() {
        base(DAY_CARE_BASE, null, null);
        LocalDate later = EFFECTIVE.plusDays(5);
        when(beds.checkFirstAllocationReservation(eq(20L), eq(5L), eq(later), any(), any()))
                .thenReturn(List.of(new UnmetCondition("BED_OCCUPIED", "Giường đã có người")));
        assertThatThrownBy(() -> handler.moveReservation(request(FIRST_BED), later))
                .isInstanceOf(ConditionNotMetException.class);
        verify(beds, never()).reserveFirstAllocation(anyLong(), anyLong(), anyLong(), any(), any(), any());
    }

    // --- trả về Nháp, gửi duyệt --------------------------------------------------------------------------------

    @Test
    void onReturnToDraft_voidsConfirmationsAndNotifiesTheStaffRequester() {
        account(50, AccountType.STAFF, Set.of(Role.OFFICE_STAFF), 9L);
        handler.onReturnToDraft(request(DURATION), new Reason("Sửa lại ngày"));
        verify(confirmations).voidAll(7L, NOW);
        assertThat(published())
                .anySatisfy(e -> assertThat(e).isInstanceOfSatisfying(ResidencyChangeReturnedToDraft.class, n -> {
                    assertThat(n.requesterStaffId()).isEqualTo(9L);
                    assertThat(n.reason()).isEqualTo("Sửa lại ngày");
                    assertThat(n.residentId()).isEqualTo(20L);
                }));
    }

    @Test
    void onReturnToDraft_familyRequesterHasNoStaffToNotify() {
        account(50, AccountType.FAMILY_MEMBER, Set.of(Role.FAMILY_MEMBER), null);
        handler.onReturnToDraft(request(DURATION), new Reason("Sửa lại ngày"));
        assertThat(published())
                .anySatisfy(e -> assertThat(e)
                        .isInstanceOfSatisfying(
                                ResidencyChangeReturnedToDraft.class,
                                n -> assertThat(n.requesterStaffId()).isNull()));
    }

    @Test
    void onReturnToDraft_unknownRequesterHasNoStaffToNotify() {
        when(accounts.byId(50L)).thenReturn(Optional.empty());
        handler.onReturnToDraft(request(DURATION), new Reason("Sửa lại ngày"));
        assertThat(published())
                .anySatisfy(e -> assertThat(e)
                        .isInstanceOfSatisfying(
                                ResidencyChangeReturnedToDraft.class,
                                n -> assertThat(n.requesterStaffId()).isNull()));
    }

    @Test
    void onSubmit_notifiesWithTheAppConfirmersAccount() {
        var record = mockRecord(ChangeConfirmationRequest.ACCEPTED, 300L);
        when(confirmations.latest(7L)).thenReturn(Optional.of(record));
        handler.onSubmit(request(ApprovalStatus.PENDING_APPROVAL, 50, DURATION, null));
        assertThat(published())
                .anySatisfy(e -> assertThat(e).isInstanceOfSatisfying(ResidencyChangeSubmittedNotice.class, n -> {
                    assertThat(n.confirmerAccountId()).isEqualTo(300L);
                    assertThat(n.changeTypes()).containsExactly("DURATION");
                }));
    }

    private static SimpleRecord<ChangeConfirmationRequest> mockRecord(String status, long respondedBy) {
        ChangeConfirmationRequest content =
                new ChangeConfirmationRequest(7, 50, NOW, 300L, respondedBy, NOW, null, null);
        return new SimpleRecord<>(
                1, 20L, new EntityRef("M02.REQUEST", 7), status, content, null, null, null, null, NOW, 50, 1);
    }

    @Test
    void onSubmit_withoutAnyConfirmationHasNoConfirmerAccount() {
        when(confirmations.latest(7L)).thenReturn(Optional.empty());
        when(confirmations.validConfirmation(anyLong(), any())).thenReturn(Optional.empty());
        handler.onSubmit(request(ApprovalStatus.PENDING_APPROVAL, 50, DURATION, null));
        assertThat(published())
                .anySatisfy(e -> assertThat(e)
                        .isInstanceOfSatisfying(
                                ResidencyChangeSubmittedNotice.class,
                                n -> assertThat(n.confirmerAccountId()).isNull()));
    }

    @Test
    void onSubmit_aDeclinedConfirmationIsNotUsed() {
        when(confirmations.latest(7L)).thenReturn(Optional.of(mockRecord(ChangeConfirmationRequest.DECLINED, 300L)));
        when(confirmations.validConfirmation(anyLong(), any())).thenReturn(Optional.empty());
        handler.onSubmit(request(ApprovalStatus.PENDING_APPROVAL, 50, DURATION, null));
        assertThat(published())
                .anySatisfy(e -> assertThat(e)
                        .isInstanceOfSatisfying(
                                ResidencyChangeSubmittedNotice.class,
                                n -> assertThat(n.confirmerAccountId()).isNull()));
    }

    @Test
    void onSubmit_evidenceConfirmationUsesTheRepresentativesAccount() {
        when(confirmations.latest(7L)).thenReturn(Optional.empty());
        var confirmation = new RepresentativeConfirmation(
                RepresentativeConfirmation.Method.PHONE, TODAY, 15L, 300L, null, 50L, NOW);
        when(confirmations.validConfirmation(anyLong(), any())).thenReturn(Optional.of(confirmation));
        when(accounts.byFamilyMember(300L))
                .thenReturn(Optional.of(
                        new AccountView(77, AccountType.FAMILY_MEMBER, AccountStatus.ACTIVE, Set.of(), null)));
        handler.onSubmit(request(ApprovalStatus.PENDING_APPROVAL, 50, DURATION, null));
        assertThat(published())
                .anySatisfy(e -> assertThat(e)
                        .isInstanceOfSatisfying(
                                ResidencyChangeSubmittedNotice.class,
                                n -> assertThat(n.confirmerAccountId()).isEqualTo(77L)));
    }

    @Test
    void submittedNoticeSummary_namesTheResidentContractAndTypes() {
        when(residents.identity(20L)).thenReturn(new IdentityView(20, "NCT-1", "Nguyễn Văn A", Optional.empty()));
        base(LONG_TERM_BASE, null, null);
        String content = "{\"contractId\":1,\"changeTypes\":[\"DURATION\",\"BED\"],"
                + "\"newValue\":{\"endDate\":\"2027-03-01\",\"newBedId\":5}}";
        String summary = handler.submittedNoticeSummary(request(ApprovalStatus.PENDING_APPROVAL, 50, content, null))
                .orElseThrow();
        assertThat(summary)
                .isEqualTo("Điều chỉnh hợp đồng HD-1 của Nguyễn Văn A: Ngày kết thúc, Loại phòng;"
                        + " ngày hiệu lực mong muốn 20/12/2026.");
    }

    @Test
    void submittedNoticeSummary_omitsTheNumberWhenTheContractIsUnknown() {
        when(residents.identity(20L)).thenReturn(new IdentityView(20, "NCT-1", "Nguyễn Văn A", Optional.empty()));
        when(contracts.find(1L)).thenReturn(Optional.empty());
        String summary = handler.submittedNoticeSummary(request(ApprovalStatus.PENDING_APPROVAL, 50, DURATION, null))
                .orElseThrow();
        assertThat(summary).startsWith("Điều chỉnh hợp đồng của Nguyễn Văn A: Ngày kết thúc;");
    }

    @Test
    void outcome_publishesTheOutcomeWithTheChangeTypes() {
        handler.outcome(request(DURATION), ResidencyChangeOutcomeNotice.Outcome.REJECTED);
        assertThat(published())
                .anySatisfy(e -> assertThat(e).isInstanceOfSatisfying(ResidencyChangeOutcomeNotice.class, n -> {
                    assertThat(n.outcome()).isEqualTo(ResidencyChangeOutcomeNotice.Outcome.REJECTED);
                    assertThat(n.changeTypes()).containsExactly("DURATION");
                }));
    }

    // --- kiểm lúc duyệt ----------------------------------------------------------------------------------------

    @Test
    void checkOnApprove_unknownContractIsNotFound() {
        when(contracts.find(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> handler.checkOnApprove(request(DURATION))).isInstanceOf(NotFoundException.class);
    }

    @Test
    void checkOnApprove_contractWithoutSignedContentIsNotActive() {
        when(contracts.find(1L)).thenReturn(Optional.of(contract(null, null)));
        when(contracts.latestVersion(1L)).thenReturn(Optional.empty());
        assertThat(handler.checkOnApprove(request(DURATION)))
                .extracting(UnmetCondition::code)
                .containsExactly("CONTRACT_NOT_ACTIVE");
    }

    @Test
    void checkOnApprove_combinesTheRulesAndTheSubmitChecks() {
        base(LONG_TERM_BASE, null, null);
        account(50, AccountType.FAMILY_MEMBER, Set.of(Role.FAMILY_MEMBER), null);
        when(rules.check(any(), any(), any(), any(), any()))
                .thenReturn(List.of(new UnmetCondition("RULE_FAILED", "Quy tắc")));
        assertThat(handler.checkOnApprove(request(DURATION)))
                .extracting(UnmetCondition::code)
                .containsExactly("RULE_FAILED");
    }

    @Test
    void checkOnApprove_usesTheEffectiveDateFromTodayWhenTheRequestedDateHasPassed() {
        base(LONG_TERM_BASE, null, null);
        account(50, AccountType.FAMILY_MEMBER, Set.of(Role.FAMILY_MEMBER), null);
        ApprovalRequestView r = request(DURATION);
        ApprovalRequestView past = new ApprovalRequestView(
                r.id(),
                r.displayCode(),
                r.type(),
                r.status(),
                r.content(),
                r.target(),
                r.requesterId(),
                r.createdAt(),
                null,
                TODAY.minusDays(2),
                null,
                null,
                null,
                null,
                null,
                false,
                null,
                null,
                false,
                null,
                null,
                null,
                1);
        handler.checkOnApprove(past);
        verify(rules).check(any(), any(), any(), eq(TODAY), eq(7L));
    }

    // --- điều kiện áp dụng -------------------------------------------------------------------------------------

    private static Addendum addendum(Addendum.Status status) {
        return new Addendum(
                4,
                1,
                7,
                Set.of(ChangeType.DURATION),
                null,
                null,
                EFFECTIVE,
                status,
                null,
                Instant.EPOCH,
                1,
                true,
                null,
                null,
                null,
                null);
    }

    @Test
    void checkApplyConditions_satisfiedConditionsCloseNothing() {
        base(LONG_TERM_BASE, null, null);
        when(addenda.findByRequest(7L)).thenReturn(Optional.of(addendum(Addendum.Status.PENDING_EFFECTIVE)));
        when(rules.checkApply(any(), any(), any(), any(), anyLong())).thenReturn(List.of());
        assertThat(handler.checkApplyConditions(request(DURATION))).isEmpty();
        verify(closing, never()).close(anyLong(), anyLong(), any());
    }

    @Test
    void checkApplyConditions_missingContractClosesTheAddendumAndReportsFailure() {
        when(contracts.find(1L)).thenReturn(Optional.empty());
        List<UnmetCondition> unmet = handler.checkApplyConditions(request(DURATION));
        assertThat(unmet).extracting(UnmetCondition::code).containsExactly("CONTRACT_NOT_ACTIVE");
        verify(lock).lock(20L);
        verify(closing).close(eq(7L), eq(20L), any());
        assertThat(published())
                .anySatisfy(e -> assertThat(e)
                        .isInstanceOfSatisfying(
                                ResidencyChangeOutcomeNotice.class,
                                n -> assertThat(n.outcome())
                                        .isEqualTo(ResidencyChangeOutcomeNotice.Outcome.APPLY_FAILED)));
    }

    @Test
    void checkApplyConditions_missingAddendumIsNotPending() {
        base(LONG_TERM_BASE, null, null);
        when(addenda.findByRequest(7L)).thenReturn(Optional.empty());
        assertThat(handler.checkApplyConditions(request(DURATION)))
                .extracting(UnmetCondition::code)
                .containsExactly("ADDENDUM_NOT_PENDING");
    }

    @Test
    void checkApplyConditions_addendumStillWaitingForSignatureIsNotPending() {
        base(LONG_TERM_BASE, null, null);
        when(addenda.findByRequest(7L)).thenReturn(Optional.of(addendum(Addendum.Status.PENDING_SIGNATURE)));
        assertThat(handler.checkApplyConditions(request(DURATION)))
                .extracting(UnmetCondition::code)
                .containsExactly("ADDENDUM_NOT_PENDING");
    }

    @Test
    void checkApplyConditions_contractWithoutSignedContentIsNotActive() {
        when(contracts.find(1L)).thenReturn(Optional.of(contract(null, null)));
        when(addenda.findByRequest(7L)).thenReturn(Optional.of(addendum(Addendum.Status.PENDING_EFFECTIVE)));
        when(contracts.latestVersion(1L)).thenReturn(Optional.empty());
        assertThat(handler.checkApplyConditions(request(DURATION)))
                .extracting(UnmetCondition::code)
                .containsExactly("CONTRACT_NOT_ACTIVE");
    }

    @Test
    void checkApplyConditions_failedRulesAreReturnedAndTheAddendumIsClosed() {
        base(LONG_TERM_BASE, null, null);
        when(addenda.findByRequest(7L)).thenReturn(Optional.of(addendum(Addendum.Status.PENDING_EFFECTIVE)));
        when(rules.checkApply(any(), any(), any(), any(), anyLong()))
                .thenReturn(List.of(new UnmetCondition("RESIDENT_IN_FINAL_STATUS", "Đã ở trạng thái cuối")));
        assertThat(handler.checkApplyConditions(request(DURATION)))
                .extracting(UnmetCondition::code)
                .containsExactly("RESIDENT_IN_FINAL_STATUS");
        verify(closing).close(eq(7L), eq(20L), any());
    }

    // --- áp dụng -----------------------------------------------------------------------------------------------

    private void applySetup(String baseContent, LocalDate end, LocalDate overdueSince) {
        base(baseContent, end, overdueSince);
        when(addenda.lockByRequest(7L)).thenReturn(Optional.of(addendum(Addendum.Status.PENDING_EFFECTIVE)));
        when(contracts.appendVersion(anyLong(), anyInt(), any(), any(), anyLong()))
                .thenReturn(55L);
    }

    @Test
    void apply_extendingTheEndDateMovesItAndClearsTheOverdueMark() {
        applySetup(LONG_TERM_BASE, LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1));
        var result = handler.apply(request(DURATION), EFFECTIVE);
        verify(contracts).appendVersion(eq(1L), eq(1), eq(EFFECTIVE), any(), eq(4L));
        verify(contracts).setCurrentEndDate(1L, LocalDate.of(2027, 3, 1), null);
        verify(beds).extendExpectedEnd(eq(20L), any());
        verify(addenda).markApplied(4L, 55L);
        verify(addenda).setPending(7L, false);
        assertThat(result.type()).isEqualTo(ResidencyChangeHandler.ADDENDUM_ENTITY);
        assertThat(result.id()).isEqualTo("4");
    }

    @Test
    void apply_extendingAContractWithNoEndDateIsAnExtension() {
        applySetup(LONG_TERM_BASE, null, LocalDate.of(2026, 12, 1));
        handler.apply(request(DURATION), EFFECTIVE);
        verify(contracts).setCurrentEndDate(1L, LocalDate.of(2027, 3, 1), null);
    }

    @Test
    void apply_shorteningTheEndDateKeepsTheOverdueMark() {
        applySetup(LONG_TERM_BASE, LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1));
        handler.apply(request(SHORTER_DURATION), EFFECTIVE);
        verify(contracts).setCurrentEndDate(1L, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 1));
    }

    @Test
    void apply_sameEndDateChangesNothingOnTheContract() {
        applySetup(LONG_TERM_BASE, LocalDate.of(2027, 3, 1), null);
        handler.apply(request(DURATION), EFFECTIVE);
        verify(contracts, never()).setCurrentEndDate(anyLong(), any(), any());
        verify(beds, never()).extendExpectedEnd(anyLong(), any());
    }

    @Test
    void apply_changeWithoutAnEndDateLeavesTheContractEndUntouched() {
        applySetup(DAY_CARE_BASE, null, null);
        String content = "{\"contractId\":1,\"changeTypes\":[\"ARRIVAL_SCHEDULE\"],\"newValue\":{\"arrivalSchedule\":["
                + "{\"dayOfWeek\":1,\"arrivalTime\":\"08:00\",\"departureTime\":\"12:00\"}]}}";
        handler.apply(request(content), EFFECTIVE);
        verify(contracts, never()).setCurrentEndDate(anyLong(), any(), any());
    }

    @Test
    void apply_careLevelChangeIsAppliedToTheResident() {
        applySetup(LONG_TERM_BASE, null, null);
        when(prices.careServiceOf(CareLevel.SPECIAL))
                .thenReturn(Optional.of(new com.eldercare.backend.admission.api.dto.ServiceView(
                        40L, null, "Chăm sóc đặc biệt", "tháng", BillingPeriod.MONTH, true, null)));
        when(contracts.serviceKind(40L))
                .thenReturn(Optional.of(new com.eldercare.backend.admission.internal.contract.domain.ServiceKind(
                        "CARE", CareLevel.SPECIAL, null, BillingPeriod.MONTH, true)));
        String content = "{\"contractId\":1,\"changeTypes\":[\"CARE_LEVEL\"],\"newValue\":{\"careLevel\":\"SPECIAL\"}}";
        handler.apply(request(content), EFFECTIVE);
        verify(careLevels).applyChange(20L, CareLevel.SPECIAL, EFFECTIVE, 7L);
    }

    @Test
    void apply_changeThatIsNotCareLevelDoesNotTouchTheCareLevel() {
        applySetup(LONG_TERM_BASE, null, null);
        handler.apply(request(DURATION), EFFECTIVE);
        verify(careLevels, never()).applyChange(anyLong(), any(), any(), anyLong());
    }

    @Test
    void apply_bedChangeStartsTheScheduledTransfer() {
        applySetup(LONG_TERM_BASE, null, null);
        when(structure.roomTypeOfBed(5L)).thenReturn(Optional.of(new RoomTypeRef(4L, "Phòng đơn")));
        handler.apply(request(BED), EFFECTIVE);
        verify(beds).applyScheduledTransfer(eq(7L), any());
    }

    @Test
    void apply_firstBedOfADayCareContractStartsTheScheduledTransfer() {
        applySetup(DAY_CARE_BASE, null, null);
        handler.apply(request(FIRST_BED), EFFECTIVE);
        verify(beds).applyScheduledTransfer(eq(7L), any());
        verify(beds).residenceTypeChanged(20L);
    }

    @Test
    void apply_bedChangeAfterAnUrgentTransferDoesNotMoveTheResidentAgain() {
        applySetup(LONG_TERM_BASE, null, null);
        handler.apply(request(BED_AFTER_URGENT), EFFECTIVE);
        verify(beds, never()).applyScheduledTransfer(anyLong(), any());
    }

    @Test
    void apply_changeWithoutABedDoesNotStartATransfer() {
        applySetup(LONG_TERM_BASE, null, null);
        handler.apply(request(DURATION), EFFECTIVE);
        verify(beds, never()).applyScheduledTransfer(anyLong(), any());
    }

    @Test
    void apply_changedDepositPublishesTheNewAmount() {
        applySetup(LONG_TERM_BASE, null, null);
        handler.apply(request(DEPOSIT), EFFECTIVE);
        assertThat(published())
                .anySatisfy(e -> assertThat(e).isInstanceOfSatisfying(DepositAmountChanged.class, d -> {
                    assertThat(d.contractId()).isEqualTo(1L);
                    assertThat(d.newAmount()).isEqualByComparingTo("7000000");
                }));
    }

    @Test
    void apply_unchangedDepositPublishesNoDepositEvent() {
        applySetup(LONG_TERM_BASE, null, null);
        handler.apply(request(DURATION), EFFECTIVE);
        assertThat(published()).noneMatch(e -> e instanceof DepositAmountChanged);
    }

    @Test
    void apply_depositIsNotRecomputedWhenTheContractRequiresNoDeposit() {
        String noDeposit = LONG_TERM_BASE.replace("\"services\":[]", "\"services\":[],\"noDepositRequired\":true");
        applySetup(noDeposit, null, null);
        handler.apply(request(DURATION), EFFECTIVE);
        verify(parameters, never()).read(any());
    }

    @Test
    void apply_depositIsNotRecomputedWhenTheChangeStatesItsOwnDeposit() {
        applySetup(LONG_TERM_BASE, null, null);
        handler.apply(request(DEPOSIT), EFFECTIVE);
        verify(parameters, never()).read(any());
    }

    @Test
    void apply_depositIsRecomputedFromTheParameterWhenNeitherSideFixesIt() {
        applySetup(LONG_TERM_BASE, null, null);
        handler.apply(request(DURATION), EFFECTIVE);
        verify(parameters).read(any());
    }

    @Test
    void apply_residenceTypeChangeNotifiesTheBedModuleAndPublishesTheEvent() {
        applySetup(DAY_CARE_BASE, null, null);
        handler.apply(request(RESIDENCE_TYPE), EFFECTIVE);
        verify(beds).residenceTypeChanged(20L);
        assertThat(published()).anyMatch(e -> e instanceof ResidenceTypeChanged);
    }

    @Test
    void apply_otherChangesDoNotAnnounceAResidenceTypeChange() {
        applySetup(LONG_TERM_BASE, null, null);
        handler.apply(request(DURATION), EFFECTIVE);
        verify(beds, never()).residenceTypeChanged(anyLong());
        assertThat(published()).noneMatch(e -> e instanceof ResidenceTypeChanged);
    }

    @Test
    void apply_publishesTheAppliedEventsAndWritesTheAudit() {
        applySetup(LONG_TERM_BASE, null, null);
        handler.apply(request(DURATION), EFFECTIVE);
        verify(auditLog).write(any());
        assertThat(published()).anyMatch(e -> e instanceof AddendumApplied);
        assertThat(published()).anyMatch(e -> e instanceof AddendumAppliedNotice);
    }

    @Test
    void apply_unknownContractIsNotFound() {
        when(contracts.find(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> handler.apply(request(DURATION), EFFECTIVE)).isInstanceOf(NotFoundException.class);
    }

    // --- chuyển giường gấp -------------------------------------------------------------------------------------

    @Test
    void created_afterUrgentTransferClearsTheReminderMark() {
        handler.created(
                com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent.parse(
                        json(BED_AFTER_URGENT)),
                7L);
        verify(beds).requestCreatedAfterUrgentTransfer(88L, 7L);
    }

    @Test
    void created_ordinaryRequestTouchesNothing() {
        handler.created(
                com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent.parse(json(BED)), 7L);
        verify(beds, never()).requestCreatedAfterUrgentTransfer(anyLong(), anyLong());
    }

    @Test
    void rejected_afterUrgentTransferReportsTheRefusal() {
        handler.rejected(request(BED_AFTER_URGENT));
        verify(beds).urgentTransferRequestResult(88L, false);
    }

    @Test
    void rejected_ordinaryRequestTouchesNothing() {
        handler.rejected(request(BED));
        verify(beds, never()).urgentTransferRequestResult(anyLong(), anyBoolean());
    }

    @Test
    void withdrawn_requestNotTiedToAnUrgentTransferTouchesNothing() {
        handler.withdrawn(request(BED));
        verify(beds, never()).urgentTransferRequestWithdrawn(anyLong());
    }

    private ApprovalRequestView otherRequest(long id, String type, String status, String content) {
        return new ApprovalRequestView(
                id,
                "REQ-" + id,
                type,
                status,
                json(content),
                new Target("M02.CONTRACT", "1", 20L, null),
                50,
                Instant.EPOCH,
                null,
                EFFECTIVE,
                null,
                null,
                null,
                null,
                null,
                false,
                null,
                null,
                false,
                null,
                null,
                null,
                1);
    }

    @Test
    void withdrawn_noOtherLiveRequestResetsTheMark() {
        when(addenda.requestsOf(20L)).thenReturn(List.of(7L));
        handler.withdrawn(request(BED_AFTER_URGENT));
        verify(beds).urgentTransferRequestWithdrawn(88L);
    }

    @Test
    void withdrawn_anotherLiveRequestForTheSameTransferKeepsTheMark() {
        when(addenda.requestsOf(20L)).thenReturn(List.of(7L, 8L));
        when(approvals.find(8L))
                .thenReturn(Optional.of(otherRequest(
                        8, ResidencyChangeHandler.TYPE, ApprovalStatus.PENDING_APPROVAL, BED_AFTER_URGENT)));
        handler.withdrawn(request(BED_AFTER_URGENT));
        verify(beds, never()).urgentTransferRequestWithdrawn(anyLong());
    }

    @Test
    void withdrawn_aClosedOrDifferentRequestDoesNotKeepTheMark() {
        when(addenda.requestsOf(20L)).thenReturn(List.of(7L, 8L, 9L, 10L, 11L));
        when(approvals.find(8L))
                .thenReturn(Optional.of(
                        otherRequest(8, ResidencyChangeHandler.TYPE, ApprovalStatus.REJECTED, BED_AFTER_URGENT)));
        when(approvals.find(9L))
                .thenReturn(Optional.of(otherRequest(9, "OTHER.TYPE", ApprovalStatus.APPROVED, BED_AFTER_URGENT)));
        when(approvals.find(10L))
                .thenReturn(Optional.of(otherRequest(
                        10,
                        ResidencyChangeHandler.TYPE,
                        ApprovalStatus.APPLIED,
                        "{\"contractId\":1,\"changeTypes\":[\"BED\"],\"newValue\":{\"newBedId\":5},"
                                + "\"reference\":{\"type\":\"BED_TRANSFER_ORDER\",\"id\":99}}")));
        when(approvals.find(11L)).thenReturn(Optional.empty());
        handler.withdrawn(request(BED_AFTER_URGENT));
        verify(beds).urgentTransferRequestWithdrawn(88L);
    }

    @Test
    void withdrawn_anApprovedOrAppliedRequestForTheSameTransferKeepsTheMark() {
        when(addenda.requestsOf(20L)).thenReturn(List.of(7L, 8L));
        when(approvals.find(8L))
                .thenReturn(Optional.of(
                        otherRequest(8, ResidencyChangeHandler.TYPE, ApprovalStatus.APPLIED, BED_AFTER_URGENT)));
        handler.withdrawn(request(BED_AFTER_URGENT));
        verify(beds, never()).urgentTransferRequestWithdrawn(anyLong());
    }
}
