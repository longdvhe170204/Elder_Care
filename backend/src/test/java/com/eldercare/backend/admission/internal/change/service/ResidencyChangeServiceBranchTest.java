package com.eldercare.backend.admission.internal.change.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.ScopeApi;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.PermissionResult;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.spi.StaffProfileApi;
import com.eldercare.backend.administration.account.api.spi.StaffStatus;
import com.eldercare.backend.administration.approval.api.ApprovalRequestApi;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestDetails;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.administration.approval.api.dto.CreateRequest;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.shared.api.dto.EntityRef;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.api.dto.ContractStatus;
import com.eldercare.backend.admission.api.events.RepresentativeRequestNeedsCompletion;
import com.eldercare.backend.admission.api.events.ResidencyChangeConfirmationRequested;
import com.eldercare.backend.admission.api.events.ResidencyChangeNeedsConfirmation;
import com.eldercare.backend.admission.api.spi.RepresentativePort;
import com.eldercare.backend.admission.internal.change.domain.Addendum;
import com.eldercare.backend.admission.internal.change.domain.ChangeConfirmationRequest;
import com.eldercare.backend.admission.internal.change.domain.ChangeType;
import com.eldercare.backend.admission.internal.change.domain.ResidentOpinion;
import com.eldercare.backend.admission.internal.change.persistence.AddendumStore;
import com.eldercare.backend.admission.internal.change.persistence.ResidentOpinionStore;
import com.eldercare.backend.admission.internal.contract.domain.Contract;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent;
import com.eldercare.backend.admission.internal.contract.domain.ContractVersion;
import com.eldercare.backend.admission.internal.contract.persistence.ContractStore;
import com.eldercare.backend.admission.internal.transition.service.ResidencyLock;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.file.FileApi;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.ResidenceType;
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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Nhánh của {@link ResidencyChangeService}: chọn hợp đồng, lập, sửa, gửi người đại diện xác nhận, ý kiến người cao tuổi,
 * ghi nhận phụ lục đã ký, xem và liệt kê.
 */
class ResidencyChangeServiceBranchTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 6);
    private static final LocalDate EFFECTIVE = LocalDate.of(2026, 12, 20);
    private static final Instant NOW = Instant.parse("2026-12-06T03:00:00Z");
    private static final Target TARGET = new Target("M02.CONTRACT", "1", 20L, null);
    private static final Reason REASON = new Reason("Gia đình đề nghị");

    private ContractStore contracts;
    private AddendumStore addenda;
    private ResidencyChangeRules rules;
    private ResidencyChangeHandler handler;
    private ApplicationEventPublisher events;
    private ApprovalRequestApi approvals;
    private CurrentUser user;
    private AccountApi accounts;
    private PermissionApi permissions;
    private FileApi files;
    private ChangeConfirmations confirmations;
    private RepresentativePort representatives;
    private AuditLogApi auditLog;
    private ResidencyLock lock;
    private StaffProfileApi staff;
    private ResidentOpinionStore opinions;
    private ScopeApi scopes;
    private ResidencyChangeService service;

    @BeforeEach
    void setUp() {
        contracts = mock(ContractStore.class);
        addenda = mock(AddendumStore.class);
        rules = mock(ResidencyChangeRules.class);
        handler = mock(ResidencyChangeHandler.class);
        events = mock(ApplicationEventPublisher.class);
        approvals = mock(ApprovalRequestApi.class);
        user = mock(CurrentUser.class);
        accounts = mock(AccountApi.class);
        permissions = mock(PermissionApi.class);
        files = mock(FileApi.class);
        confirmations = mock(ChangeConfirmations.class);
        representatives = mock(RepresentativePort.class);
        auditLog = mock(AuditLogApi.class);
        lock = mock(ResidencyLock.class);
        staff = mock(StaffProfileApi.class);
        opinions = mock(ResidentOpinionStore.class);
        scopes = mock(ScopeApi.class);
        BusinessTime time = mock(BusinessTime.class);
        when(time.today()).thenReturn(TODAY);
        when(time.now()).thenReturn(NOW);
        when(user.accountId()).thenReturn(50L);
        when(user.type()).thenReturn(AccountType.STAFF);
        when(user.roles()).thenReturn(Set.of(Role.OFFICE_STAFF));
        when(permissions.hasPermission(any(), any(), any()))
                .thenReturn(new PermissionResult(true, Optional.empty(), Optional.empty(), Optional.empty()));
        service = new ResidencyChangeService(
                lock,
                provider(staff),
                opinions,
                provider(scopes),
                confirmations,
                provider(representatives),
                auditLog,
                contracts,
                addenda,
                rules,
                handler,
                events,
                time,
                provider(approvals),
                provider(user),
                provider(accounts),
                provider(permissions),
                files);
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

    private static Contract contract(ContractStatus status) {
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
                null,
                null,
                null,
                null,
                null,
                false,
                null,
                status,
                null,
                null,
                null,
                1,
                1,
                Instant.EPOCH);
    }

    private static final String CONTENT =
            "{\"contractId\":1,\"changeTypes\":[\"DURATION\"],\"newValue\":{\"endDate\":\"2027-03-01\"}}";

    private static ApprovalRequestView request(long id, String type, String status, String content, Instant decided) {
        return new ApprovalRequestView(
                id,
                "REQ-" + id,
                type,
                status,
                json(content),
                TARGET,
                50,
                Instant.EPOCH,
                null,
                EFFECTIVE,
                EFFECTIVE,
                null,
                null,
                decided,
                null,
                false,
                null,
                null,
                false,
                null,
                null,
                null,
                3);
    }

    private static ApprovalRequestView request(String status) {
        return request(7, ResidencyChangeHandler.TYPE, status, CONTENT, null);
    }

    private static ApprovalRequestDetails details(ApprovalRequestView request) {
        return new ApprovalRequestDetails(request, List.of());
    }

    private void contractReady(ContractStatus status) {
        when(contracts.find(1L)).thenReturn(Optional.of(contract(status)));
        when(handler.base(1L))
                .thenReturn(Optional.of(new ContractVersion(
                        1,
                        1,
                        0,
                        LocalDate.of(2026, 1, 1),
                        null,
                        json("{\"residenceType\":\"LONG_TERM_RESIDENTIAL\"}"))));
        when(rules.previousValue(any(), any())).thenReturn(JSON.createObjectNode());
        when(rules.costImpact(any(), any(), any())).thenReturn(JSON.createArrayNode());
    }

    private void created(String status) {
        ApprovalRequestView request = request(status);
        when(approvals.create(any())).thenReturn(request);
        when(approvals.detail(7L)).thenReturn(details(request));
    }

    private List<Object> published() {
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(events, org.mockito.Mockito.atLeast(0)).publishEvent(captor.capture());
        return captor.getAllValues();
    }

    // --- contractFor, targetOf ---------------------------------------------------------------------------------

    @Test
    void contractFor_explicitContractIdIsReturnedAsIs() {
        assertThat(service.contractFor(9L, null)).isEqualTo(9L);
    }

    @Test
    void contractFor_neitherContractNorResidentIsInvalid() {
        assertThatThrownBy(() -> service.contractFor(null, null)).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void contractFor_residentUsesTheirActiveContract() {
        Contract ended = contract(ContractStatus.ENDED);
        Contract active = new Contract(
                8,
                "HD-8",
                20,
                contract(ContractStatus.ACTIVE).content(),
                null,
                null,
                null,
                null,
                null,
                false,
                null,
                ContractStatus.ACTIVE,
                null,
                null,
                null,
                1,
                1,
                Instant.EPOCH);
        when(contracts.ofResident(20L)).thenReturn(List.of(ended, active));
        assertThat(service.contractFor(null, 20L)).isEqualTo(8L);
    }

    @Test
    void contractFor_residentWithoutAnActiveContractIsConflict() {
        when(contracts.ofResident(20L)).thenReturn(List.of(contract(ContractStatus.ENDED)));
        assertThatThrownBy(() -> service.contractFor(null, 20L))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("CONTRACT_NOT_ACTIVE"));
    }

    @Test
    void targetOf_knownContractBuildsTheContractTarget() {
        when(contracts.find(1L)).thenReturn(Optional.of(contract(ContractStatus.ACTIVE)));
        assertThat(service.targetOf(1L).residentId()).isEqualTo(20L);
    }

    @Test
    void targetOf_unknownContractIsNotFound() {
        when(contracts.find(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.targetOf(1L)).isInstanceOf(NotFoundException.class);
    }

    // --- create ------------------------------------------------------------------------------------------------

    @Test
    void create_staffRequestStoresSystemValuesAndAttributes() {
        contractReady(ContractStatus.ACTIVE);
        created("DRAFT");
        ObjectNode previous = JSON.createObjectNode();
        previous.put("endDate", "2026-12-31");
        when(rules.previousValue(any(), any())).thenReturn(previous);
        service.create(TARGET, json(CONTENT), EFFECTIVE, REASON);
        ArgumentCaptor<CreateRequest> captor = ArgumentCaptor.forClass(CreateRequest.class);
        verify(approvals).create(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo(ResidencyChangeHandler.TYPE);
        assertThat(captor.getValue()
                        .content()
                        .get("previousValue")
                        .get("endDate")
                        .asString())
                .isEqualTo("2026-12-31");
        assertThat(captor.getValue().content().has("costImpact")).isTrue();
        assertThat(captor.getValue().submitImmediately()).isFalse();
        verify(addenda).addAttributes(eq(7L), eq(1L), eq(20L), eq(Set.of(ChangeType.DURATION)), anyLong());
        verify(handler).created(any(), eq(7L));
        assertThat(published()).noneMatch(e -> e instanceof RepresentativeRequestNeedsCompletion);
        assertThat(published()).noneMatch(e -> e instanceof ResidencyChangeNeedsConfirmation);
    }

    @Test
    void create_unknownContractIsNotFound() {
        when(contracts.find(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(TARGET, json(CONTENT), EFFECTIVE, REASON))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void create_inactiveContractIsConflict() {
        contractReady(ContractStatus.ENDED);
        assertThatThrownBy(() -> service.create(TARGET, json(CONTENT), EFFECTIVE, REASON))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("CONTRACT_NOT_ACTIVE"));
    }

    @Test
    void create_missingEffectiveDateIsInvalid() {
        contractReady(ContractStatus.ACTIVE);
        assertThatThrownBy(() -> service.create(TARGET, json(CONTENT), null, REASON))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void create_effectiveDateBeforeContractStartIsRejected() {
        contractReady(ContractStatus.ACTIVE);
        assertThatThrownBy(() -> service.create(TARGET, json(CONTENT), LocalDate.of(2025, 12, 31), REASON))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo("EFFECTIVE_DATE_BEFORE_CONTRACT_START"));
    }

    @Test
    void create_contractStartDateItselfIsAccepted() {
        contractReady(ContractStatus.ACTIVE);
        created("DRAFT");
        service.create(TARGET, json(CONTENT), LocalDate.of(2026, 1, 1), REASON);
        verify(approvals).create(any());
    }

    @Test
    void create_contractWithoutSignedContentIsConflict() {
        contractReady(ContractStatus.ACTIVE);
        when(handler.base(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(TARGET, json(CONTENT), EFFECTIVE, REASON))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("CONTRACT_NOT_ACTIVE"));
    }

    @Test
    void create_pastRequestedDateCostsTheImpactFromToday() {
        contractReady(ContractStatus.ACTIVE);
        created("DRAFT");
        service.create(TARGET, json(CONTENT), LocalDate.of(2026, 12, 1), REASON);
        verify(rules).costImpact(any(), any(), eq(TODAY));
    }

    @Test
    void create_futureRequestedDateCostsTheImpactFromThatDate() {
        contractReady(ContractStatus.ACTIVE);
        created("DRAFT");
        service.create(TARGET, json(CONTENT), EFFECTIVE, REASON);
        verify(rules).costImpact(any(), any(), eq(EFFECTIVE));
    }

    @Test
    void create_familyMemberRequestSavesTheDigestAndAsksOfficeToComplete() {
        contractReady(ContractStatus.ACTIVE);
        created("DRAFT");
        when(user.type()).thenReturn(AccountType.FAMILY_MEMBER);
        when(user.roles()).thenReturn(Set.of(Role.FAMILY_MEMBER));
        service.create(TARGET, json(CONTENT), EFFECTIVE, REASON);
        verify(opinions).savePortalDigest(eq(7L), any(), eq(NOW));
        assertThat(published()).anyMatch(e -> e instanceof RepresentativeRequestNeedsCompletion);
    }

    @Test
    void create_doctorRequestAsksOfficeToConfirmWithTheRepresentative() {
        contractReady(ContractStatus.ACTIVE);
        created("DRAFT");
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        service.create(TARGET, json(CONTENT), EFFECTIVE, REASON);
        assertThat(published()).anyMatch(e -> e instanceof ResidencyChangeNeedsConfirmation);
        verify(opinions, never()).savePortalDigest(anyLong(), any(), any());
    }

    @Test
    void create_managerRequestAsksNoOneToConfirm() {
        contractReady(ContractStatus.ACTIVE);
        created("DRAFT");
        when(user.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));
        service.create(TARGET, json(CONTENT), EFFECTIVE, REASON);
        assertThat(published()).noneMatch(e -> e instanceof ResidencyChangeNeedsConfirmation);
    }

    private static final String CONFIRMATION = "\"representativeConfirmation\":{\"method\":\"PHONE\","
            + "\"confirmedOn\":\"2026-12-05\",\"evidenceFileId\":15,\"representativeFamilyMemberId\":300}";
    private static final String CONTENT_CONFIRMED = "{\"contractId\":1,\"changeTypes\":[\"DURATION\"],"
            + "\"newValue\":{\"endDate\":\"2027-03-01\"}," + CONFIRMATION + "}";

    @Test
    void create_confirmationFromOfficeStaffIsRecordedAndEvidenceAttached() {
        contractReady(ContractStatus.ACTIVE);
        created("DRAFT");
        when(representatives.isActiveRepresentative(eq(300L), eq(20L), any())).thenReturn(true);
        service.create(TARGET, json(CONTENT_CONFIRMED), EFFECTIVE, REASON);
        ArgumentCaptor<CreateRequest> captor = ArgumentCaptor.forClass(CreateRequest.class);
        verify(approvals).create(captor.capture());
        JsonNode stored = captor.getValue().content().get("representativeConfirmation");
        assertThat(stored.get("recordedBy").asLong()).isEqualTo(50L);
        verify(files).attach(15L, "M02.CONTRACT_SCAN", 1L);
    }

    @Test
    void create_confirmationFromAnyoneButOfficeIsRefused() {
        contractReady(ContractStatus.ACTIVE);
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        assertThatThrownBy(() -> service.create(TARGET, json(CONTENT_CONFIRMED), EFFECTIVE, REASON))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void create_confirmationFromAFamilyAccountWithManagerRoleIsRefused() {
        contractReady(ContractStatus.ACTIVE);
        when(user.type()).thenReturn(AccountType.FAMILY_MEMBER);
        when(user.roles()).thenReturn(Set.of(Role.OFFICE_STAFF));
        assertThatThrownBy(() -> service.create(TARGET, json(CONTENT_CONFIRMED), EFFECTIVE, REASON))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void create_confirmationDatedInTheFutureIsRejected() {
        contractReady(ContractStatus.ACTIVE);
        String future = CONTENT_CONFIRMED.replace("2026-12-05", "2026-12-07");
        assertThatThrownBy(() -> service.create(TARGET, json(future), EFFECTIVE, REASON))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo("CONFIRMATION_DATE_IN_FUTURE"));
    }

    @Test
    void create_confirmationDatedTodayIsAccepted() {
        contractReady(ContractStatus.ACTIVE);
        created("DRAFT");
        when(representatives.isActiveRepresentative(eq(300L), eq(20L), any())).thenReturn(true);
        service.create(TARGET, json(CONTENT_CONFIRMED.replace("2026-12-05", "2026-12-06")), EFFECTIVE, REASON);
        verify(approvals).create(any());
    }

    @Test
    void create_confirmationWithoutAnNamedRepresentativeIsInvalid() {
        contractReady(ContractStatus.ACTIVE);
        String unnamed = CONTENT_CONFIRMED.replace(",\"representativeFamilyMemberId\":300", "");
        assertThatThrownBy(() -> service.create(TARGET, json(unnamed), EFFECTIVE, REASON))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void create_confirmerWhoIsNotTheRepresentativeIsConflict() {
        contractReady(ContractStatus.ACTIVE);
        when(representatives.isActiveRepresentative(eq(300L), eq(20L), any())).thenReturn(false);
        assertThatThrownBy(() -> service.create(TARGET, json(CONTENT_CONFIRMED), EFFECTIVE, REASON))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo("CONFIRMER_NOT_REPRESENTATIVE"));
    }

    // --- edit --------------------------------------------------------------------------------------------------

    @Test
    void edit_requestOfAnotherTypeIsNotFound() {
        when(approvals.detail(7L)).thenReturn(details(request(7, "OTHER.TYPE", "DRAFT", CONTENT, null)));
        assertThatThrownBy(() -> service.edit(TARGET, 7L, "\"3\"", json(CONTENT), EFFECTIVE, REASON))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void edit_userWhoMayNotActOnTheDraftIsRefused() {
        when(approvals.detail(7L)).thenReturn(details(request("DRAFT")));
        when(handler.mayActOnDraft(any(), any())).thenReturn(false);
        assertThatThrownBy(() -> service.edit(TARGET, 7L, "\"3\"", json(CONTENT), EFFECTIVE, REASON))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void edit_replacesTheDraftSupersedesConfirmationsAndReplacesAttributes() {
        contractReady(ContractStatus.ACTIVE);
        when(approvals.detail(7L)).thenReturn(details(request("DRAFT")));
        when(handler.mayActOnDraft(any(), any())).thenReturn(true);
        service.edit(TARGET, 7L, "\"3\"", json(CONTENT), EFFECTIVE, REASON);
        verify(approvals).editDraft(eq(7L), eq("\"3\""), any(), eq(EFFECTIVE), eq(REASON));
        verify(confirmations).supersede(7L);
        verify(addenda).replaceAttributes(7L, 1L, 20L, Set.of(ChangeType.DURATION), 50L);
    }

    @Test
    void edit_unknownContractIsNotFound() {
        when(approvals.detail(7L)).thenReturn(details(request("DRAFT")));
        when(handler.mayActOnDraft(any(), any())).thenReturn(true);
        when(contracts.find(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.edit(TARGET, 7L, "\"3\"", json(CONTENT), EFFECTIVE, REASON))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void edit_newEvidenceFileIsAttachedOnce() {
        contractReady(ContractStatus.ACTIVE);
        when(approvals.detail(7L)).thenReturn(details(request("DRAFT")));
        when(handler.mayActOnDraft(any(), any())).thenReturn(true);
        when(representatives.isActiveRepresentative(eq(300L), eq(20L), any())).thenReturn(true);
        service.edit(TARGET, 7L, "\"3\"", json(CONTENT_CONFIRMED), EFFECTIVE, REASON);
        verify(files).attach(15L, "M02.CONTRACT_SCAN", 1L);
    }

    @Test
    void edit_evidenceFileAlreadyAttachedIsNotAttachedAgain() {
        contractReady(ContractStatus.ACTIVE);
        String stored = CONTENT_CONFIRMED.replace(
                CONFIRMATION,
                "\"representativeConfirmation\":{\"method\":\"PHONE\",\"confirmedOn\":\"2026-12-05\","
                        + "\"evidenceFileId\":15,\"representativeFamilyMemberId\":300,\"recordedBy\":50,"
                        + "\"recordedAt\":\"2026-12-05T03:00:00Z\"}");
        when(approvals.detail(7L)).thenReturn(details(request(7, ResidencyChangeHandler.TYPE, "DRAFT", stored, null)));
        when(handler.mayActOnDraft(any(), any())).thenReturn(true);
        when(representatives.isActiveRepresentative(eq(300L), eq(20L), any())).thenReturn(true);
        service.edit(TARGET, 7L, "\"3\"", json(CONTENT_CONFIRMED), EFFECTIVE, REASON);
        verify(files, never()).attach(anyLong(), any(), anyLong());
    }

    @Test
    void edit_replacedEvidenceFileIsAttached() {
        contractReady(ContractStatus.ACTIVE);
        String stored = CONTENT_CONFIRMED.replace("\"evidenceFileId\":15", "\"evidenceFileId\":14");
        when(approvals.detail(7L)).thenReturn(details(request(7, ResidencyChangeHandler.TYPE, "DRAFT", stored, null)));
        when(handler.mayActOnDraft(any(), any())).thenReturn(true);
        when(representatives.isActiveRepresentative(eq(300L), eq(20L), any())).thenReturn(true);
        service.edit(TARGET, 7L, "\"3\"", json(CONTENT_CONFIRMED), EFFECTIVE, REASON);
        verify(files).attach(15L, "M02.CONTRACT_SCAN", 1L);
    }

    // --- sendForConfirmation -----------------------------------------------------------------------------------

    private void sendable() {
        ApprovalRequestView request = request("DRAFT");
        when(approvals.detail(7L)).thenReturn(details(request));
        when(handler.confirmationRequired(any())).thenReturn(true);
        when(contracts.find(1L)).thenReturn(Optional.of(contract(ContractStatus.ACTIVE)));
        when(representatives.activeRepresentative(20L)).thenReturn(Optional.of(300L));
        ChangeConfirmationRequest content = new ChangeConfirmationRequest(7, 50, NOW, null, null, null, null, null);
        when(confirmations.send(anyLong(), anyLong(), anyLong(), any()))
                .thenReturn(new SimpleRecord<>(
                        31, 20L, new EntityRef("M02.REQUEST", 7), "SENT", content, null, null, null, null, NOW, 50, 1));
    }

    @Test
    void sendForConfirmation_requestOfAnotherTypeIsNotFound() {
        when(approvals.detail(7L)).thenReturn(details(request(7, "OTHER.TYPE", "DRAFT", CONTENT, null)));
        assertThatThrownBy(() -> service.sendForConfirmation(TARGET, 7L, "\"3\""))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void sendForConfirmation_onlyOfficeOrManagerMaySend() {
        sendable();
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        assertThatThrownBy(() -> service.sendForConfirmation(TARGET, 7L, "\"3\""))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void sendForConfirmation_managerMaySend() {
        sendable();
        when(user.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));
        service.sendForConfirmation(TARGET, 7L, "\"3\"");
        verify(confirmations).send(7L, 20L, 50L, NOW);
    }

    @Test
    void sendForConfirmation_staleVersionIsRejected() {
        sendable();
        assertThatThrownBy(() -> service.sendForConfirmation(TARGET, 7L, "\"2\""))
                .isInstanceOf(com.eldercare.backend.common.error.VersionMismatchException.class);
    }

    @Test
    void sendForConfirmation_missingIfMatchIsRejected() {
        sendable();
        assertThatThrownBy(() -> service.sendForConfirmation(TARGET, 7L, null))
                .isInstanceOf(com.eldercare.backend.common.error.VersionMismatchException.class);
    }

    @Test
    void sendForConfirmation_requestPastDraftIsConflict() {
        sendable();
        when(approvals.detail(7L)).thenReturn(details(request("PENDING_APPROVAL")));
        assertThatThrownBy(() -> service.sendForConfirmation(TARGET, 7L, "\"3\""))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("REQUEST_NOT_DRAFT"));
    }

    @Test
    void sendForConfirmation_requestSentByTheRepresentativeNeedsNoConfirmation() {
        sendable();
        when(handler.confirmationRequired(any())).thenReturn(false);
        assertThatThrownBy(() -> service.sendForConfirmation(TARGET, 7L, "\"3\""))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("CONFIRMATION_NOT_REQUIRED"));
    }

    @Test
    void sendForConfirmation_unknownContractIsNotFound() {
        sendable();
        when(contracts.find(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.sendForConfirmation(TARGET, 7L, "\"3\""))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void sendForConfirmation_residentWithoutRepresentativeIsConflict() {
        sendable();
        when(representatives.activeRepresentative(20L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.sendForConfirmation(TARGET, 7L, "\"3\""))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("NO_REPRESENTATIVE"));
    }

    @Test
    void sendForConfirmation_sendsAuditsAndNotifiesTheRepresentative() {
        sendable();
        service.sendForConfirmation(TARGET, 7L, "\"3\"");
        verify(confirmations).send(7L, 20L, 50L, NOW);
        verify(auditLog).write(any());
        assertThat(published())
                .anySatisfy(e -> assertThat(e).isInstanceOfSatisfying(ResidencyChangeConfirmationRequested.class, n -> {
                    assertThat(n.requestId()).isEqualTo(7L);
                    assertThat(n.changeTypes()).containsExactly("DURATION");
                }));
    }

    // --- ý kiến người cao tuổi ---------------------------------------------------------------------------------

    private static ResidentOpinion opinion(ResidentOpinion.Opinion opinion) {
        return new ResidentOpinion(1, 7, 20, opinion, ResidentOpinion.Source.RESIDENT, null, "digest", 50, NOW, null);
    }

    private void opinionRequest(String status) {
        when(approvals.find(7L)).thenReturn(Optional.of(request(status)));
        when(opinions.ofRequest(7L)).thenReturn(List.of());
    }

    @Test
    void requireOpinionEvidence_residentSelfStatedNeedsAFile() {
        assertThatThrownBy(() -> ResidencyChangeService.requireOpinionEvidence(
                        ResidentOpinion.Opinion.AGREE, ResidentOpinion.Source.RESIDENT, null, null))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("OPINION_EVIDENCE_REQUIRED"));
        assertThatThrownBy(() -> ResidencyChangeService.requireOpinionEvidence(
                        ResidentOpinion.Opinion.DISAGREE, ResidentOpinion.Source.RESIDENT, null, null))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void requireOpinionEvidence_residentSelfStatedWithAFileIsAccepted() {
        ResidencyChangeService.requireOpinionEvidence(
                ResidentOpinion.Opinion.AGREE, ResidentOpinion.Source.RESIDENT, null, 5L);
    }

    @Test
    void requireOpinionEvidence_staffObservationNeedsANote() {
        assertThatThrownBy(() -> ResidencyChangeService.requireOpinionEvidence(
                        ResidentOpinion.Opinion.AGREE, ResidentOpinion.Source.STAFF_OBSERVATION, null, null))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("OPINION_NOTE_REQUIRED"));
        assertThatThrownBy(() -> ResidencyChangeService.requireOpinionEvidence(
                        ResidentOpinion.Opinion.AGREE, ResidentOpinion.Source.STAFF_OBSERVATION, "  ", null))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void requireOpinionEvidence_unableToExpressByTheResidentNeedsANote() {
        assertThatThrownBy(() -> ResidencyChangeService.requireOpinionEvidence(
                        ResidentOpinion.Opinion.UNABLE_TO_EXPRESS, ResidentOpinion.Source.RESIDENT, null, null))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("OPINION_NOTE_REQUIRED"));
    }

    @Test
    void requireOpinionEvidence_staffObservationWithANoteIsAccepted() {
        ResidencyChangeService.requireOpinionEvidence(
                ResidentOpinion.Opinion.UNABLE_TO_EXPRESS,
                ResidentOpinion.Source.STAFF_OBSERVATION,
                "Có điều dưỡng chứng kiến",
                null);
    }

    @Test
    void recordOpinion_staffObservationIsStoredWithTheDigestAndNote() {
        opinionRequest("DRAFT");
        service.recordOpinion(
                7L,
                new ResidencyChangeService.OpinionInput(
                        ResidentOpinion.Opinion.AGREE,
                        ResidentOpinion.Source.STAFF_OBSERVATION,
                        "  Điều dưỡng chứng kiến  ",
                        null));
        verify(opinions)
                .insert(
                        eq(7L),
                        eq(20L),
                        eq(ResidentOpinion.Opinion.AGREE),
                        eq(ResidentOpinion.Source.STAFF_OBSERVATION),
                        eq("Điều dưỡng chứng kiến"),
                        eq(null),
                        any(),
                        eq(50L),
                        eq(NOW));
        verify(files, never()).attach(anyLong(), any(), anyLong());
    }

    @Test
    void recordOpinion_blankNoteIsStoredAsNullWhenAFileIsGiven() {
        opinionRequest("PENDING_APPROVAL");
        when(opinions.insert(anyLong(), anyLong(), any(), any(), any(), any(), any(), anyLong(), any()))
                .thenReturn(61L);
        service.recordOpinion(
                7L,
                new ResidencyChangeService.OpinionInput(
                        ResidentOpinion.Opinion.AGREE, ResidentOpinion.Source.RESIDENT, "   ", 5L));
        verify(opinions).insert(anyLong(), anyLong(), any(), any(), eq(null), eq(5L), any(), anyLong(), any());
        verify(files).attach(5L, ResidencyChangeService.OPINION_EVIDENCE_OWNER_TYPE, 61L);
    }

    @Test
    void recordOpinion_missingInputIsInvalid() {
        opinionRequest("DRAFT");
        assertThatThrownBy(() -> service.recordOpinion(7L, null)).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.recordOpinion(
                        7L, new ResidencyChangeService.OpinionInput(null, ResidentOpinion.Source.RESIDENT, "x", 5L)))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.recordOpinion(
                        7L, new ResidencyChangeService.OpinionInput(ResidentOpinion.Opinion.AGREE, null, "x", 5L)))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void recordOpinion_noteLongerThanTheLimitIsInvalid() {
        opinionRequest("DRAFT");
        String tooLong = "x".repeat(ResidentOpinion.NOTE_MAX + 1);
        assertThatThrownBy(() -> service.recordOpinion(
                        7L,
                        new ResidencyChangeService.OpinionInput(
                                ResidentOpinion.Opinion.AGREE,
                                ResidentOpinion.Source.STAFF_OBSERVATION,
                                tooLong,
                                null)))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void recordOpinion_noteAtTheLimitIsAccepted() {
        opinionRequest("DRAFT");
        String atLimit = "x".repeat(ResidentOpinion.NOTE_MAX);
        service.recordOpinion(
                7L,
                new ResidencyChangeService.OpinionInput(
                        ResidentOpinion.Opinion.AGREE, ResidentOpinion.Source.STAFF_OBSERVATION, atLimit, null));
        verify(opinions).insert(anyLong(), anyLong(), any(), any(), eq(atLimit), any(), any(), anyLong(), any());
    }

    @Test
    void recordOpinion_closedRequestIsConflict() {
        opinionRequest("APPROVED");
        assertThatThrownBy(() -> service.recordOpinion(
                        7L,
                        new ResidencyChangeService.OpinionInput(
                                ResidentOpinion.Opinion.AGREE, ResidentOpinion.Source.STAFF_OBSERVATION, "x", null)))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("REQUEST_NOT_OPEN"));
    }

    @Test
    void recordOpinion_unknownRequestIsNotFound() {
        when(approvals.find(7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.recordOpinion(
                        7L,
                        new ResidencyChangeService.OpinionInput(
                                ResidentOpinion.Opinion.AGREE, ResidentOpinion.Source.STAFF_OBSERVATION, "x", null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void recordOpinion_requestOfAnotherTypeIsNotFound() {
        when(approvals.find(7L)).thenReturn(Optional.of(request(7, "OTHER.TYPE", "DRAFT", CONTENT, null)));
        assertThatThrownBy(() -> service.opinions(7L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void opinions_requestWithoutAResidentIsNotFound() {
        ApprovalRequestView r = request("DRAFT");
        ApprovalRequestView noResident = new ApprovalRequestView(
                r.id(),
                r.displayCode(),
                r.type(),
                r.status(),
                r.content(),
                new Target("M02.CONTRACT", "1", null, null),
                r.requesterId(),
                r.createdAt(),
                null,
                EFFECTIVE,
                EFFECTIVE,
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
                3);
        when(approvals.find(7L)).thenReturn(Optional.of(noResident));
        assertThatThrownBy(() -> service.opinions(7L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void opinions_familyAccountIsRefused() {
        opinionRequest("DRAFT");
        when(user.type()).thenReturn(AccountType.FAMILY_MEMBER);
        assertThatThrownBy(() -> service.opinions(7L)).isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void opinions_managerMayReadButNotWrite() {
        opinionRequest("DRAFT");
        when(user.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));
        assertThat(service.opinions(7L)).isEmpty();
        assertThatThrownBy(() -> service.recordOpinion(
                        7L,
                        new ResidencyChangeService.OpinionInput(
                                ResidentOpinion.Opinion.AGREE, ResidentOpinion.Source.STAFF_OBSERVATION, "x", null)))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void opinions_doctorMayReadAndWrite() {
        opinionRequest("DRAFT");
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        assertThat(service.opinions(7L)).isEmpty();
        service.recordOpinion(
                7L,
                new ResidencyChangeService.OpinionInput(
                        ResidentOpinion.Opinion.AGREE, ResidentOpinion.Source.STAFF_OBSERVATION, "x", null));
        verify(opinions).insert(anyLong(), anyLong(), any(), any(), any(), any(), any(), anyLong(), any());
    }

    @Test
    void opinions_nurseInTheResidentsScopeMayReadAndWrite() {
        opinionRequest("DRAFT");
        when(user.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        when(scopes.inScope(any(), any())).thenReturn(true);
        assertThat(service.opinions(7L)).isEmpty();
    }

    @Test
    void opinions_nurseOutsideTheScopeIsRefused() {
        opinionRequest("DRAFT");
        when(user.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        when(scopes.inScope(any(), any())).thenReturn(false);
        assertThatThrownBy(() -> service.opinions(7L)).isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void opinions_otherRolesAreRefused() {
        opinionRequest("DRAFT");
        when(user.roles()).thenReturn(Set.of(Role.CAREGIVER));
        assertThatThrownBy(() -> service.opinions(7L)).isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void opinions_viewsCarryTheRecorderNameAndTheOutdatedMark() {
        opinionRequest("DRAFT");
        ResidentOpinion o = opinion(ResidentOpinion.Opinion.AGREE);
        when(opinions.ofRequest(7L)).thenReturn(List.of(o));
        when(accounts.fullName(50L)).thenReturn(Optional.of("Trần Thị B"));
        when(handler.outdated(any(), eq(o))).thenReturn(true);
        List<ResidencyChangeService.OpinionView> views = service.opinions(7L);
        assertThat(views).hasSize(1);
        assertThat(views.getFirst().recordedBy()).isEqualTo("Trần Thị B");
        assertThat(views.getFirst().outdated()).isTrue();
    }

    @Test
    void opinions_unknownRecorderHasNoName() {
        opinionRequest("DRAFT");
        when(opinions.ofRequest(7L)).thenReturn(List.of(opinion(ResidentOpinion.Opinion.AGREE)));
        when(accounts.fullName(50L)).thenReturn(Optional.empty());
        assertThat(service.opinions(7L).getFirst().recordedBy()).isNull();
    }

    @Test
    void mayViewOpinion_unknownOpinionIsNotViewable() {
        when(opinions.requestOf(61L)).thenReturn(Optional.empty());
        assertThat(service.mayViewOpinion(61L)).isFalse();
    }

    @Test
    void mayViewOpinion_viewerAllowedOnTheRequestMayView() {
        when(opinions.requestOf(61L)).thenReturn(Optional.of(7L));
        opinionRequest("DRAFT");
        assertThat(service.mayViewOpinion(61L)).isTrue();
    }

    @Test
    void mayViewOpinion_refusedViewerMayNot() {
        when(opinions.requestOf(61L)).thenReturn(Optional.of(7L));
        opinionRequest("DRAFT");
        when(user.roles()).thenReturn(Set.of(Role.CAREGIVER));
        assertThat(service.mayViewOpinion(61L)).isFalse();
    }

    @Test
    void mayViewOpinion_requestThatNoLongerExistsIsNotViewable() {
        when(opinions.requestOf(61L)).thenReturn(Optional.of(7L));
        when(approvals.find(7L)).thenReturn(Optional.empty());
        assertThat(service.mayViewOpinion(61L)).isFalse();
    }

    // --- recordSignature ---------------------------------------------------------------------------------------

    private static final Instant APPROVED_AT = Instant.parse("2026-12-03T03:00:00Z");

    private ResidencyChangeService.SignatureInput signature(LocalDate signed, Long facility) {
        return new ResidencyChangeService.SignatureInput(signed, 300L, facility, 15L, "Đã ký tại viện");
    }

    private void signable() {
        ApprovalRequestView approved = request(7, ResidencyChangeHandler.TYPE, "APPROVED", CONTENT, APPROVED_AT);
        when(approvals.detail(7L)).thenReturn(details(approved));
        when(addenda.lockByRequest(7L)).thenReturn(Optional.of(addendum(Addendum.Status.PENDING_SIGNATURE)));
        when(representatives.isActiveRepresentative(eq(300L), eq(20L), any())).thenReturn(true);
    }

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
                APPROVED_AT,
                1,
                true,
                null,
                null,
                null,
                null);
    }

    @Test
    void recordSignature_onlyOfficeMayRecord() {
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        assertThatThrownBy(() -> service.recordSignature(TARGET, 7L, "\"3\"", signature(TODAY, null)))
                .isInstanceOf(PermissionDeniedException.class);
        // Q-554: Quản lý viện chỉ xem phụ lục, không ghi nhận đã ký
        when(user.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));
        assertThatThrownBy(() -> service.recordSignature(TARGET, 7L, "\"3\"", signature(TODAY, null)))
                .isInstanceOf(PermissionDeniedException.class)
                .hasMessageContaining("Chỉ Hành chính");
    }

    @Test
    void recordSignature_incompleteInputIsInvalid() {
        assertThatThrownBy(() -> service.recordSignature(TARGET, 7L, "\"3\"", null))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.recordSignature(
                        TARGET, 7L, "\"3\"", new ResidencyChangeService.SignatureInput(null, 300L, null, 15L, null)))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.recordSignature(
                        TARGET, 7L, "\"3\"", new ResidencyChangeService.SignatureInput(TODAY, null, null, 15L, null)))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.recordSignature(
                        TARGET, 7L, "\"3\"", new ResidencyChangeService.SignatureInput(TODAY, 300L, null, null, null)))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void recordSignature_requestOfAnotherTypeIsNotFound() {
        when(approvals.detail(7L)).thenReturn(details(request(7, "OTHER.TYPE", "APPROVED", CONTENT, APPROVED_AT)));
        assertThatThrownBy(() -> service.recordSignature(TARGET, 7L, "\"3\"", signature(TODAY, null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void recordSignature_staleVersionIsRejected() {
        signable();
        assertThatThrownBy(() -> service.recordSignature(TARGET, 7L, "\"2\"", signature(TODAY, null)))
                .isInstanceOf(com.eldercare.backend.common.error.VersionMismatchException.class);
    }

    @Test
    void recordSignature_requestNotApprovedIsConflict() {
        signable();
        when(approvals.detail(7L))
                .thenReturn(details(request(7, ResidencyChangeHandler.TYPE, "PENDING_APPROVAL", CONTENT, null)));
        assertThatThrownBy(() -> service.recordSignature(TARGET, 7L, "\"3\"", signature(TODAY, null)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo("ADDENDUM_NOT_PENDING_SIGNATURE"));
    }

    @Test
    void recordSignature_missingAddendumIsConflict() {
        signable();
        when(addenda.lockByRequest(7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.recordSignature(TARGET, 7L, "\"3\"", signature(TODAY, null)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo("ADDENDUM_NOT_PENDING_SIGNATURE"));
    }

    @Test
    void recordSignature_addendumAlreadySignedIsConflict() {
        signable();
        when(addenda.lockByRequest(7L)).thenReturn(Optional.of(addendum(Addendum.Status.PENDING_EFFECTIVE)));
        assertThatThrownBy(() -> service.recordSignature(TARGET, 7L, "\"3\"", signature(TODAY, null)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo("ADDENDUM_NOT_PENDING_SIGNATURE"));
    }

    @Test
    void recordSignature_signedDateInTheFutureIsRejected() {
        signable();
        assertThatThrownBy(() -> service.recordSignature(TARGET, 7L, "\"3\"", signature(TODAY.plusDays(1), null)))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("SIGNED_DATE_INVALID"));
    }

    @Test
    void recordSignature_signedDateBeforeApprovalIsRejected() {
        signable();
        assertThatThrownBy(
                        () -> service.recordSignature(TARGET, 7L, "\"3\"", signature(LocalDate.of(2026, 12, 2), null)))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("SIGNED_DATE_INVALID"));
    }

    @Test
    void recordSignature_signedDateOnTheApprovalDayIsAccepted() {
        signable();
        service.recordSignature(TARGET, 7L, "\"3\"", signature(LocalDate.of(2026, 12, 3), null));
        verify(addenda)
                .markSigned(eq(4L), eq(LocalDate.of(2026, 12, 3)), eq(15L), eq(300L), eq(null), eq(50L), any(), any());
    }

    @Test
    void recordSignature_withoutADecisionTimeUsesTheAddendumCreationDay() {
        signable();
        ApprovalRequestView noDecision = request(7, ResidencyChangeHandler.TYPE, "APPROVED", CONTENT, null);
        when(approvals.detail(7L)).thenReturn(details(noDecision));
        assertThatThrownBy(
                        () -> service.recordSignature(TARGET, 7L, "\"3\"", signature(LocalDate.of(2026, 12, 2), null)))
                .isInstanceOf(BusinessException.class);
        service.recordSignature(TARGET, 7L, "\"3\"", signature(LocalDate.of(2026, 12, 3), null));
        verify(addenda).markSigned(anyLong(), any(), anyLong(), anyLong(), any(), anyLong(), any(), any());
    }

    @Test
    void recordSignature_signerWhoIsNotTheRepresentativeIsConflict() {
        signable();
        when(representatives.isActiveRepresentative(eq(300L), eq(20L), any())).thenReturn(false);
        assertThatThrownBy(() -> service.recordSignature(TARGET, 7L, "\"3\"", signature(TODAY, null)))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("SIGNER_NOT_REPRESENTATIVE"));
    }

    @Test
    void recordSignature_facilitySignatoryWithoutAProfileIsRejected() {
        signable();
        when(staff.fullName(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.recordSignature(TARGET, 7L, "\"3\"", signature(TODAY, 9L)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo("FACILITY_SIGNATORY_INVALID"));
        verify(staff, never()).status(anyLong(), any());
    }

    @Test
    void recordSignature_facilitySignatoryWhoIsNotWorkingIsRejected() {
        signable();
        when(staff.fullName(9L)).thenReturn(Optional.of("Lê C"));
        when(staff.status(9L, TODAY)).thenReturn(StaffStatus.RESIGNED);
        assertThatThrownBy(() -> service.recordSignature(TARGET, 7L, "\"3\"", signature(TODAY, 9L)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo("FACILITY_SIGNATORY_INVALID"));
    }

    @Test
    void recordSignature_workingFacilitySignatoryIsRecorded() {
        signable();
        when(staff.fullName(9L)).thenReturn(Optional.of("Lê C"));
        when(staff.status(9L, TODAY)).thenReturn(StaffStatus.WORKING);
        service.recordSignature(TARGET, 7L, "\"3\"", signature(TODAY, 9L));
        verify(addenda).markSigned(eq(4L), eq(TODAY), eq(15L), eq(300L), eq(9L), eq(50L), any(), any());
        verify(auditLog).write(any());
    }

    @Test
    void recordSignature_signingOnTheEffectiveDateKeepsTheEffectiveDate() {
        signable();
        service.recordSignature(TARGET, 7L, "\"3\"", signature(TODAY, null));
        verify(approvals, never()).postponeEffectiveDate(anyLong(), any(), any());
        verify(addenda, never()).postponeEffective(anyLong(), any());
        verify(handler, never()).moveReservation(any(), any());
        verify(files).attach(15L, "M02.CONTRACT_SCAN", 1L);
        verify(lock).lock(20L);
    }

    @Test
    void recordSignature_signingAfterTheEffectiveDatePostponesIt() {
        signable();
        ApprovalRequestView early = request(7, ResidencyChangeHandler.TYPE, "APPROVED", CONTENT, APPROVED_AT);
        ApprovalRequestView effectiveYesterday = new ApprovalRequestView(
                early.id(),
                early.displayCode(),
                early.type(),
                early.status(),
                early.content(),
                early.target(),
                early.requesterId(),
                early.createdAt(),
                null,
                TODAY.minusDays(1),
                TODAY.minusDays(1),
                null,
                null,
                APPROVED_AT,
                null,
                false,
                null,
                null,
                false,
                null,
                null,
                null,
                3);
        when(approvals.detail(7L)).thenReturn(details(effectiveYesterday));
        service.recordSignature(TARGET, 7L, "\"3\"", signature(TODAY, null));
        verify(approvals).postponeEffectiveDate(eq(7L), eq(TODAY), any(Reason.class));
        verify(addenda).postponeEffective(4L, TODAY);
        verify(handler).moveReservation(any(), eq(TODAY));
    }

    // --- get, list, addendaOf ----------------------------------------------------------------------------------

    private void viewable(ApprovalRequestView request) {
        when(approvals.detail(request.id())).thenReturn(details(request));
        when(addenda.findByRequest(request.id())).thenReturn(Optional.empty());
        when(confirmations.voidedAt(request.id())).thenReturn(Optional.empty());
        when(opinions.current(request.id())).thenReturn(Optional.empty());
        when(confirmations.latest(request.id())).thenReturn(Optional.empty());
        when(handler.assessedLevel(anyLong())).thenReturn(Optional.empty());
        when(accounts.fullName(anyLong())).thenReturn(Optional.empty());
    }

    @Test
    void get_requestOfAnotherTypeIsNotFound() {
        when(approvals.detail(7L)).thenReturn(details(request(7, "OTHER.TYPE", "DRAFT", CONTENT, null)));
        assertThatThrownBy(() -> service.get(7L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void get_buildsTheViewWithTheDerivedFields() {
        viewable(request("DRAFT"));
        when(addenda.findByRequest(7L)).thenReturn(Optional.of(addendum(Addendum.Status.PENDING_SIGNATURE)));
        when(accounts.fullName(50L)).thenReturn(Optional.of("Trần Thị B"));
        when(handler.confirmationRequired(any())).thenReturn(true);
        ResidencyChangeService.View view = service.get(7L);
        assertThat(view.addendumId()).isEqualTo(4L);
        assertThat(view.requestedBy()).isEqualTo("Trần Thị B");
        assertThat(view.financeVisible()).isTrue();
        assertThat(view.confirmationRequired()).isTrue();
        assertThat(view.confirmation()).isEmpty();
        assertThat(view.currentOpinionOutdated()).isFalse();
        verify(handler).assessedLevel(20L);
    }

    @Test
    void get_withoutAnAddendumHasNoAddendumId() {
        viewable(request("DRAFT"));
        assertThat(service.get(7L).addendumId()).isNull();
    }

    @Test
    void get_financeIsHiddenWhenTheViewerHasNoContractPermission() {
        viewable(request("DRAFT"));
        when(permissions.hasPermission(any(), any(), any()))
                .thenReturn(new PermissionResult(false, Optional.empty(), Optional.empty(), Optional.empty()));
        assertThat(service.get(7L).financeVisible()).isFalse();
    }

    @Test
    void get_requestWithoutAResidentHasNoAssessedLevel() {
        ApprovalRequestView r = request("DRAFT");
        ApprovalRequestView noResident = new ApprovalRequestView(
                r.id(),
                r.displayCode(),
                r.type(),
                r.status(),
                r.content(),
                new Target("M02.CONTRACT", "1", null, null),
                r.requesterId(),
                r.createdAt(),
                null,
                EFFECTIVE,
                EFFECTIVE,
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
                3);
        viewable(noResident);
        assertThat(service.get(7L).assessed()).isEmpty();
        verify(handler, never()).assessedLevel(anyLong());
    }

    @Test
    void get_currentOpinionIsMarkedOutdatedWhenTheContentMoved() {
        viewable(request("DRAFT"));
        ResidentOpinion o = opinion(ResidentOpinion.Opinion.AGREE);
        when(opinions.current(7L)).thenReturn(Optional.of(o));
        when(handler.outdated(any(), eq(o))).thenReturn(true);
        ResidencyChangeService.View view = service.get(7L);
        assertThat(view.currentOpinion()).contains(o);
        assertThat(view.currentOpinionOutdated()).isTrue();
    }

    private static final String RECORDED_CONFIRMATION = "{\"contractId\":1,\"changeTypes\":[\"DURATION\"],"
            + "\"newValue\":{\"endDate\":\"2027-03-01\"},\"representativeConfirmation\":{\"method\":\"PHONE\","
            + "\"confirmedOn\":\"2026-12-05\",\"evidenceFileId\":15,\"representativeFamilyMemberId\":300,"
            + "\"recordedBy\":50,\"recordedAt\":\"2026-12-05T03:00:00Z\"}}";

    private ApprovalRequestView withConfirmation() {
        return request(7, ResidencyChangeHandler.TYPE, "DRAFT", RECORDED_CONFIRMATION, null);
    }

    @Test
    void get_confirmationIsShownWithTheRecorderName() {
        viewable(withConfirmation());
        when(accounts.fullName(50L)).thenReturn(Optional.of("Trần Thị B"));
        ResidencyChangeService.View view = service.get(7L);
        assertThat(view.confirmation()).isPresent();
        assertThat(view.confirmationRecordedBy()).isEqualTo("Trần Thị B");
    }

    @Test
    void get_confirmationVoidedAfterItWasRecordedIsHidden() {
        viewable(withConfirmation());
        when(confirmations.voidedAt(7L)).thenReturn(Optional.of(Instant.parse("2026-12-05T04:00:00Z")));
        ResidencyChangeService.View view = service.get(7L);
        assertThat(view.confirmation()).isEmpty();
        assertThat(view.confirmationRecordedBy()).isNull();
    }

    @Test
    void get_confirmationRecordedAfterTheVoidIsShown() {
        viewable(withConfirmation());
        when(confirmations.voidedAt(7L)).thenReturn(Optional.of(Instant.parse("2026-12-05T02:00:00Z")));
        assertThat(service.get(7L).confirmation()).isPresent();
    }

    @Test
    void get_confirmationWithoutARecordedTimeIsHiddenOnceVoided() {
        String noTime = RECORDED_CONFIRMATION.replace(",\"recordedAt\":\"2026-12-05T03:00:00Z\"", "");
        viewable(request(7, ResidencyChangeHandler.TYPE, "DRAFT", noTime, null));
        when(confirmations.voidedAt(7L)).thenReturn(Optional.of(Instant.parse("2026-12-05T02:00:00Z")));
        assertThat(service.get(7L).confirmation()).isEmpty();
    }

    @Test
    void list_byContractReturnsOnlyRequestsOfThatContract() {
        ApprovalRequestView first = request(7, ResidencyChangeHandler.TYPE, "DRAFT", CONTENT, null);
        ApprovalRequestView second = request(8, ResidencyChangeHandler.TYPE, "APPROVED", CONTENT, null);
        viewable(first);
        viewable(second);
        when(contracts.find(1L)).thenReturn(Optional.of(contract(ContractStatus.ACTIVE)));
        when(addenda.requestsOf(20L)).thenReturn(List.of(7L, 8L, 9L));
        when(addenda.contractOf(7L)).thenReturn(Optional.of(1L));
        when(addenda.contractOf(8L)).thenReturn(Optional.of(1L));
        when(addenda.contractOf(9L)).thenReturn(Optional.of(2L));
        assertThat(service.list(1L, null)).hasSize(2);
    }

    @Test
    void list_byUnknownContractIsEmpty() {
        when(contracts.find(1L)).thenReturn(Optional.empty());
        assertThat(service.list(1L, null)).isEmpty();
    }

    @Test
    void list_withoutContractListsAllRequestsAndFiltersByStatus() {
        viewable(request(7, ResidencyChangeHandler.TYPE, "DRAFT", CONTENT, null));
        viewable(request(8, ResidencyChangeHandler.TYPE, "APPROVED", CONTENT, null));
        when(addenda.allRequests()).thenReturn(List.of(7L, 8L));
        assertThat(service.list(null, Set.of("APPROVED"))).hasSize(1);
        assertThat(service.list(null, Set.of())).hasSize(2);
        assertThat(service.list(null, null)).hasSize(2);
    }

    @Test
    void list_skipsRequestsOfAnotherTypeAndRequestsTheUserCannotSee() {
        viewable(request(7, ResidencyChangeHandler.TYPE, "DRAFT", CONTENT, null));
        when(approvals.detail(8L)).thenReturn(details(request(8, "OTHER.TYPE", "DRAFT", CONTENT, null)));
        when(approvals.detail(9L)).thenThrow(new NotFoundException());
        when(addenda.allRequests()).thenReturn(List.of(7L, 8L, 9L));
        assertThat(service.list(null, null)).hasSize(1);
    }

    @Test
    void addendaOf_readsTheContractsAddenda() {
        when(addenda.ofContract(1L)).thenReturn(List.of(addendum(Addendum.Status.APPLIED)));
        assertThat(service.addendaOf(TARGET, 1L)).hasSize(1);
    }

    @Test
    void unusedMocksAreNotTouchedByReads() {
        viewable(request("DRAFT"));
        service.get(7L);
        verify(lock, never()).lock(anyLong());
        verify(events, never()).publishEvent(any(Object.class));
    }
}
