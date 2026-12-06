package com.eldercare.backend.billing;

import static com.eldercare.backend.billing.api.dto.ProcurementStatus.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.FieldVisibilityApi;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.ScopeApi;
import com.eldercare.backend.administration.account.api.spi.DutyApi;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.administration.parameter.api.dto.ParameterValue;
import com.eldercare.backend.billing.api.dto.ProcurementStatus;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementCommandInput;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementRequestRow;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementRequestRow.Advance;
import com.eldercare.backend.billing.internal.procurement.domain.ProcurementRequestRow.LinkedSource;
import com.eldercare.backend.billing.internal.procurement.persistence.ProcurementRequestStore;
import com.eldercare.backend.billing.internal.procurement.persistence.UrgentItemStore;
import com.eldercare.backend.billing.internal.procurement.service.ProcurementNotices;
import com.eldercare.backend.billing.internal.procurement.service.ProcurementRequestService;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.ReasonRequiredException;
import com.eldercare.backend.common.file.FileApi;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.roombedallocation.api.dto.ProcurementType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;

/** 019 (BR-M11-17 → 19, 24, 25): nhánh của lệnh ghi đã mua, hủy, ghi đã đưa tiền và xác nhận thanh toán. */
@SuppressWarnings("unchecked")
class ProcurementRequestServiceBranchTest {

    private static final long ME = 7L;
    private static final long ID = 100L;
    private static final long DEPARTMENT = 3L;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 6);
    private static final Instant NOW = Instant.parse("2026-12-06T03:00:00Z");

    private final ProcurementRequestStore store = mock(ProcurementRequestStore.class);
    private final DutyApi duty = mock(DutyApi.class);
    private final ObjectProvider<DutyApi> duties = mock(ObjectProvider.class);
    private final CurrentUser user = mock(CurrentUser.class);
    private final BusinessTime time = mock(BusinessTime.class);
    private final ParameterApi parameters = mock(ParameterApi.class);
    private final FileApi files = mock(FileApi.class);
    private final AuditLogApi audit = mock(AuditLogApi.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private ProcurementRequestService service;

    @BeforeEach
    void setUp() {
        when(duties.getObject()).thenReturn(duty);
        when(time.now()).thenReturn(NOW);
        when(time.today()).thenReturn(TODAY);
        when(user.staffId()).thenReturn(Optional.of(ME));
        when(user.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        when(duty.departmentLead(DEPARTMENT)).thenReturn(Optional.of(ME));
        var percent = mock(ParameterValue.class);
        when(percent.asPercent()).thenReturn(BigDecimal.TEN);
        when(parameters.read(ParameterCode.CFG_M11_07)).thenReturn(percent);
        service = new ProcurementRequestService(
                store,
                duties,
                user,
                time,
                parameters,
                files,
                audit,
                events,
                new ProcurementNotices(time, events),
                mock(PermissionApi.class),
                mock(ScopeApi.class),
                mock(FieldVisibilityApi.class),
                mock(ObjectProvider.class),
                mock(ObjectProvider.class),
                mock(UrgentItemStore.class));
    }

    /** Một yêu cầu mẫu; chỉ các trường mà nhánh đang thử cần đổi. */
    private static ProcurementRequestRow row(
            ProcurementStatus status,
            long approved,
            String approvalBasis,
            Advance advance,
            boolean selfAdvanced,
            List<LinkedSource> linked) {
        return new ProcurementRequestRow(
                ID,
                DEPARTMENT,
                9L,
                ProcurementType.OTHER,
                "NORMAL",
                null,
                List.of(),
                List.of(),
                approved,
                "Cần mua",
                null,
                null,
                null,
                approved,
                null,
                null,
                NOW.minusSeconds(86_400),
                null,
                null,
                null,
                List.of(),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                linked,
                status,
                null,
                NOW.minusSeconds(172_800),
                null,
                1,
                approvalBasis,
                null,
                selfAdvanced,
                advance,
                null,
                null);
    }

    private static ProcurementRequestRow approved(Advance advance) {
        return row(APPROVED, 1_000, null, advance, false, List.of());
    }

    private void lock(ProcurementRequestRow row) {
        when(store.lock(ID)).thenReturn(Optional.of(row));
    }

    private static ProcurementCommandInput purchase(
            Long actual, LocalDate on, String supplier, List<Long> receipts, Boolean selfAdvanced, String reason) {
        return new ProcurementCommandInput(
                reason, null, actual, on, supplier, receipts, null, null, selfAdvanced, null, null, null, null, null);
    }

    private static ProcurementCommandInput goodPurchase() {
        return purchase(1_000L, TODAY, " Nhà sách ", List.of(5L), null, null);
    }

    private void assertConflict(Runnable call, String code) {
        assertThatThrownBy(call::run)
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo(code));
    }

    private Map<String, Object> savedColumns(ProcurementStatus to) {
        var columns = ArgumentCaptor.forClass(Map.class);
        verify(store).transition(eq(ID), eq(to), any(), any(), columns.capture());
        return columns.getValue();
    }

    // ---- recordPurchased ------------------------------------------------------------------------------------------

    @Test
    void recordPurchased_unknownRequestIsNotFound() {
        when(store.lock(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.recordPurchased(null, ID, goodPurchase()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void recordPurchased_onlyAnApprovedRequestCanBeRecorded() {
        lock(row(DRAFT, 1_000, null, null, false, List.of()));

        assertConflict(() -> service.recordPurchased(null, ID, goodPurchase()), "STATE_CHANGED");
    }

    @Test
    void recordPurchased_departmentWithoutALeadIsBlocked() {
        lock(approved(null));
        when(duty.departmentLead(DEPARTMENT)).thenReturn(Optional.empty());

        assertConflict(() -> service.recordPurchased(null, ID, goodPurchase()), "DEPARTMENT_LEAD_MISSING");
    }

    @Test
    void recordPurchased_onlyTheDepartmentLeadMayRecord() {
        lock(approved(null));
        when(duty.departmentLead(DEPARTMENT)).thenReturn(Optional.of(99L));

        assertThatThrownBy(() -> service.recordPurchased(null, ID, goodPurchase()))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void recordPurchased_onlyAStaffAccountMayRecord() {
        lock(approved(null));
        when(user.staffId()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.recordPurchased(null, ID, goodPurchase()))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void recordPurchased_selfAdvanceIsRefusedOnceTheAdvanceIsRecorded() {
        lock(approved(new Advance(500, TODAY, "CASH", 1L, ME)));

        assertConflict(
                () -> service.recordPurchased(null, ID, purchase(1_000L, TODAY, "A", List.of(5L), true, null)),
                "ADVANCE_ALREADY_RECORDED");
    }

    @Test
    void recordPurchased_aRecordedAdvanceDoesNotBlockAnOrdinaryPurchase() {
        lock(approved(new Advance(500, TODAY, "CASH", 1L, ME)));

        service.recordPurchased(null, ID, purchase(1_000L, TODAY, "A", List.of(5L), false, null));

        assertThat(savedColumns(PENDING_RECONCILIATION)).containsEntry("self_advanced", false);
    }

    @Test
    void recordPurchased_amountDateAndSupplierAreAllRequired() {
        lock(approved(null));
        var receipts = List.of(5L);

        for (var input : List.of(
                purchase(null, TODAY, "A", receipts, null, null),
                purchase(-1L, TODAY, "A", receipts, null, null),
                purchase(1_000L, null, "A", receipts, null, null),
                purchase(1_000L, TODAY, null, receipts, null, null),
                purchase(1_000L, TODAY, "  ", receipts, null, null)))
            assertThatThrownBy(() -> service.recordPurchased(null, ID, input))
                    .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void recordPurchased_zeroAmountIsAccepted() {
        lock(approved(null));

        service.recordPurchased(null, ID, purchase(0L, TODAY, "A", List.of(5L), null, null));

        assertThat(savedColumns(PENDING_RECONCILIATION)).containsEntry("actual_amount", 0L);
    }

    @Test
    void recordPurchased_receiptsAreRequired() {
        lock(approved(null));
        for (var receipts : new List[] {null, List.of()})
            assertConflict(
                    () -> service.recordPurchased(
                            null, ID, purchase(1_000L, TODAY, "A", (List<Long>) receipts, null, null)),
                    "RECEIPT_REQUIRED");
    }

    @Test
    void recordPurchased_purchaseDateCannotBeInTheFuture() {
        lock(approved(null));

        assertConflict(
                () -> service.recordPurchased(
                        null, ID, purchase(1_000L, TODAY.plusDays(1), "A", List.of(5L), null, null)),
                "PURCHASE_DATE_IN_FUTURE");
    }

    @Test
    void recordPurchased_amountOverTheLimitNeedsAReason() {
        lock(approved(null));

        assertThatThrownBy(
                        () -> service.recordPurchased(null, ID, purchase(1_101L, TODAY, "A", List.of(5L), null, " ")))
                .isInstanceOf(ReasonRequiredException.class);
        verify(files, never()).attach(anyLong(), any(), anyLong());
    }

    @Test
    void recordPurchased_amountAtTheLimitNeedsNoReason() {
        lock(approved(null));

        service.recordPurchased(null, ID, purchase(1_100L, TODAY, "A", List.of(5L), null, null));

        assertThat(savedColumns(PENDING_RECONCILIATION)).containsEntry("excess_reason", null);
    }

    @Test
    void recordPurchased_excessIsKeptWithItsReasonAndAllReceiptsAreAttached() {
        lock(approved(null));

        service.recordPurchased(null, ID, purchase(1_101L, TODAY, " Nhà sách ", List.of(5L, 6L), null, "Giá tăng"));

        verify(files).attach(5L, ProcurementRequestService.RECEIPT, ID);
        verify(files).attach(6L, ProcurementRequestService.RECEIPT, ID);
        verify(store).transition(eq(ID), eq(PENDING_RECONCILIATION), eq("Giá tăng"), isNull(), any());
        assertThat(savedColumns(PENDING_RECONCILIATION))
                .containsEntry("supplier", "Nhà sách")
                .containsEntry("excess_reason", "Giá tăng");
    }

    @Test
    void recordPurchased_aRequestFromTheUrgentListIsAlwaysSelfAdvanced() {
        lock(row(APPROVED, 1_000, "URGENT_LIST", null, true, List.of()));

        service.recordPurchased(null, ID, goodPurchase());

        assertThat(savedColumns(PENDING_RECONCILIATION)).containsEntry("self_advanced", true);
    }

    // ---- cancel ---------------------------------------------------------------------------------------------------

    private static ProcurementCommandInput reason(String text) {
        return new ProcurementCommandInput(
                text, null, null, null, null, null, null, null, null, null, null, null, null, null);
    }

    @Test
    void cancel_aDraftIsCancelledOnlyByItsCreator() {
        lock(row(DRAFT, 1_000, null, null, false, List.of()));

        assertThatThrownBy(() -> service.cancel(null, ID, reason(null))).isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void cancel_aRequestInAnotherStatusCannotBeCancelled() {
        lock(row(PENDING_APPROVAL, 1_000, null, null, false, List.of()));

        assertConflict(() -> service.cancel(null, ID, reason("Không cần")), "STATE_CHANGED");
    }

    @Test
    void cancel_anApprovedRequestNeedsAReason() {
        lock(approved(null));

        assertThatThrownBy(() -> service.cancel(null, ID, reason(" "))).isInstanceOf(ReasonRequiredException.class);
    }

    @Test
    void cancel_anApprovedRequestWithLinkedSourcesIsRefused() {
        lock(row(
                APPROVED,
                1_000,
                null,
                null,
                false,
                List.of(new LinkedSource(
                        com.eldercare.backend.roombedallocation.api.dto.ProcurementSourceType.values()[0],
                        1L,
                        100,
                        NOW))));

        assertConflict(() -> service.cancel(null, ID, reason("Không cần")), "HAS_LINKED_SOURCES");
    }

    @Test
    void cancel_anApprovedRequestAfterTheAdvanceTellsTheAccountant() {
        lock(approved(new Advance(500, TODAY, "CASH", 1L, ME)));

        service.cancel(null, ID, reason("Không cần"));

        verify(store).transition(eq(ID), eq(CANCELLED), eq("Không cần"), any(Instant.class), any());
    }

    @Test
    void cancel_anApprovedRequestWithoutAnAdvanceIsCancelledWithoutNotice() {
        lock(approved(null));

        service.cancel(null, ID, reason("Không cần"));

        verify(store).transition(eq(ID), eq(CANCELLED), eq("Không cần"), any(Instant.class), any());
    }

    // ---- recordAdvance --------------------------------------------------------------------------------------------

    private static ProcurementCommandInput advance(Long amount, LocalDate on, String method) {
        return new ProcurementCommandInput(
                null, null, null, null, null, null, null, null, null, amount, on, method, null, null);
    }

    private void asAccountant() {
        when(user.roles()).thenReturn(Set.of(Role.ACCOUNTANT));
    }

    @Test
    void recordAdvance_onlyTheAccountantMayRecordIt() {
        lock(approved(null));

        assertThatThrownBy(() -> service.recordAdvance(null, ID, advance(500L, TODAY, "CASH")))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void recordAdvance_onlyOnceAndNeverForASelfAdvancedRequest() {
        asAccountant();

        lock(approved(new Advance(500, TODAY, "CASH", 1L, ME)));
        assertConflict(() -> service.recordAdvance(null, ID, advance(500L, TODAY, "CASH")), "ADVANCE_ALREADY_RECORDED");

        lock(row(APPROVED, 1_000, "URGENT_LIST", null, true, List.of()));
        assertConflict(() -> service.recordAdvance(null, ID, advance(500L, TODAY, "CASH")), "SELF_ADVANCED_NO_ADVANCE");
    }

    @Test
    void recordAdvance_amountMethodAndDateAreChecked() {
        asAccountant();
        lock(approved(null));

        for (var input : List.of(
                advance(null, TODAY, "CASH"),
                advance(0L, TODAY, "CASH"),
                advance(500L, TODAY, "CHEQUE"),
                advance(500L, null, "CASH"),
                advance(500L, TODAY.plusDays(1), "CASH")))
            assertThatThrownBy(() -> service.recordAdvance(null, ID, input)).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void recordAdvance_dateAndAmountAgainstTheApproval() {
        asAccountant();
        lock(approved(null));

        assertConflict(
                () -> service.recordAdvance(null, ID, advance(500L, TODAY.minusDays(2), "CASH")),
                "ADVANCE_DATE_BEFORE_APPROVAL");
        assertConflict(
                () -> service.recordAdvance(null, ID, advance(1_001L, TODAY, "BANK_TRANSFER")),
                "ADVANCE_ABOVE_APPROVED");
    }

    @Test
    void recordAdvance_needsADepartmentLeadToReceiveTheMoney() {
        asAccountant();
        lock(approved(null));
        when(duty.departmentLead(DEPARTMENT)).thenReturn(Optional.empty());

        assertConflict(() -> service.recordAdvance(null, ID, advance(500L, TODAY, "CASH")), "DEPARTMENT_LEAD_MISSING");
    }

    @Test
    void recordAdvance_theFullApprovedAmountIsAccepted() {
        asAccountant();
        lock(approved(null));

        service.recordAdvance(null, ID, advance(1_000L, TODAY.minusDays(1), "BANK_TRANSFER"));

        assertThat(savedColumns(APPROVED))
                .containsEntry("advance_amount", 1_000L)
                .containsEntry("advance_method", "BANK_TRANSFER")
                .containsEntry("advance_recipient_staff_id", ME);
    }

    // ---- confirmReimbursement -------------------------------------------------------------------------------------

    private ProcurementRequestRow awaiting(Long purchaseRecorder) {
        var base = row(AWAITING_REIMBURSEMENT, 1_000, null, null, true, List.of());
        return new ProcurementRequestRow(
                base.id(),
                base.departmentId(),
                base.createdByStaffId(),
                base.type(),
                base.priority(),
                base.neededBy(),
                base.relatedFileIds(),
                base.lines(),
                base.estimatedTotal(),
                base.reason(),
                base.neededOn(),
                base.reference(),
                base.originalRequestId(),
                base.approvedAmount(),
                base.reductionReason(),
                base.decidedByStaffId(),
                base.approvedAt(),
                800L,
                TODAY.minusDays(1),
                "A",
                List.of(1L),
                purchaseRecorder,
                NOW,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                List.of(),
                AWAITING_REIMBURSEMENT,
                null,
                base.createdAt(),
                null,
                1,
                null,
                null,
                true,
                null,
                null,
                NOW);
    }

    private static ProcurementCommandInput reimbursement(Long amount, LocalDate on, String method, String reason) {
        return new ProcurementCommandInput(
                reason, null, null, null, null, null, null, null, null, null, null, method, amount, on);
    }

    @Test
    void confirmReimbursement_onlyAnAccountantWhoDidNotRecordThePurchase() {
        lock(awaiting(1L));
        assertThatThrownBy(() -> service.confirmReimbursement(null, ID, reimbursement(800L, TODAY, "CASH", null)))
                .isInstanceOf(PermissionDeniedException.class);

        asAccountant();
        lock(awaiting(ME));
        assertConflict(
                () -> service.confirmReimbursement(null, ID, reimbursement(800L, TODAY, "CASH", null)),
                "PURCHASE_RECORDER_CANNOT_RECONCILE");
    }

    @Test
    void confirmReimbursement_amountMethodAndDateAreChecked() {
        asAccountant();
        lock(awaiting(1L));

        for (var input : List.of(
                reimbursement(null, TODAY, "CASH", null),
                reimbursement(0L, TODAY, "CASH", null),
                reimbursement(800L, TODAY, "CHEQUE", null),
                reimbursement(800L, null, "CASH", null),
                reimbursement(800L, TODAY.plusDays(1), "CASH", null)))
            assertThatThrownBy(() -> service.confirmReimbursement(null, ID, input))
                    .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void confirmReimbursement_cannotExceedThePurchaseOrPrecedeIt() {
        asAccountant();
        lock(awaiting(1L));

        assertConflict(
                () -> service.confirmReimbursement(null, ID, reimbursement(801L, TODAY, "CASH", null)),
                "REIMBURSEMENT_ABOVE_ACTUAL");
        assertConflict(
                () -> service.confirmReimbursement(null, ID, reimbursement(800L, TODAY.minusDays(2), "CASH", null)),
                "REIMBURSEMENT_DATE_BEFORE_PURCHASE");
    }

    @Test
    void confirmReimbursement_payingLessNeedsAReasonButPayingAllDoesNot() {
        asAccountant();
        lock(awaiting(1L));

        assertThatThrownBy(() -> service.confirmReimbursement(null, ID, reimbursement(700L, TODAY, "CASH", " ")))
                .isInstanceOf(ReasonRequiredException.class);

        service.confirmReimbursement(null, ID, reimbursement(700L, TODAY, "CASH", "Trừ phí giao"));
        verify(store).transition(eq(ID), eq(RECONCILED), eq("Trừ phí giao"), any(Instant.class), any());
    }

    @Test
    void confirmReimbursement_payingAllKeepsAnOptionalReasonOrNone() {
        asAccountant();
        lock(awaiting(1L));

        service.confirmReimbursement(null, ID, reimbursement(800L, TODAY, "CASH", " "));
        verify(store).transition(eq(ID), eq(RECONCILED), isNull(), any(Instant.class), any());

        service.confirmReimbursement(null, ID, reimbursement(800L, TODAY, "BANK_TRANSFER", " Đủ "));
        verify(store).transition(eq(ID), eq(RECONCILED), eq("Đủ"), any(Instant.class), any());
    }
}
