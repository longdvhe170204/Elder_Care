package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.medication.api.dto.AdministerDoseRequest;
import com.eldercare.backend.medication.api.dto.MedicationSource;
import com.eldercare.backend.medication.api.dto.RefuseDoseRequest;
import com.eldercare.backend.medication.api.dto.SkipDoseRequest;
import com.eldercare.backend.medication.internal.catalog.domain.Medication;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.dose.domain.DoseResultType;
import com.eldercare.backend.medication.internal.dose.domain.DoseStatus;
import com.eldercare.backend.medication.internal.dose.domain.MedicationAuditActions;
import com.eldercare.backend.medication.internal.dose.domain.MedicationDose;
import com.eldercare.backend.medication.internal.dose.persistence.MedicationDoseRepository;
import com.eldercare.backend.medication.internal.dose.service.DoseAdministrationService;
import com.eldercare.backend.medication.internal.dose.service.DoseResultOfflineContent;
import com.eldercare.backend.medication.internal.dose.service.DoseResultOfflineHandler;
import com.eldercare.backend.medication.internal.dose.service.DoseWorkflowService;
import com.eldercare.backend.medication.internal.prescription.domain.FrequencyType;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberType;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.domain.TimeCriticality;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.schedule.service.MedicationScheduleCalculator;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.fake.medication.FakeM07Config;
import com.eldercare.backend.support.fake.medication.FakeShiftNursePort;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Nhận thuốc bắt buộc trước khi cho uống (BR-M07-26, Q-490), trên MySQL thật: Đã dùng, Từ chối cần chính người ghi đã
 * nhận; người khác không nhận, không ghi được; Trả lại cần lý do; ghi ngoại tuyến mang lần nhận.
 */
@Import(FakeM07Config.class)
class BR_M07_26_DoseReceiptIT extends M07IntegrationTestBase {

    @Autowired
    PrescriptionRepository prescriptionRepository;

    @Autowired
    MedicationRepository medicationRepository;

    @Autowired
    MedicationDoseRepository doseRepository;

    @Autowired
    DoseAdministrationService administration;

    @Autowired
    DoseWorkflowService workflow;

    @Autowired
    AuditLogApi auditLog;

    @Autowired
    DoseResultOfflineHandler offline;

    @Autowired
    PlatformTransactionManager transactions;

    @Autowired
    FakeShiftNursePort shiftNurses;

    @Autowired
    CurrentUser currentUser;

    private final long residentId = TestUsers.nextId();
    private Long medicationId;
    private Instant now;
    private long me;

    @BeforeEach
    void setUp() {
        jdbc.update(
                "INSERT INTO resident_module_state (resident_id, module, data, version, updated_at)"
                        + " VALUES (?, 'M07', JSON_OBJECT(), 0, UTC_TIMESTAMP(6)) ON DUPLICATE KEY UPDATE version = version",
                residentId);
        Medication medication = new Medication(
                "Amlodipin " + TestUsers.nextId(), "5 mg", "Uống", "Tablet", "viên", 30, 30, false, Set.of(103L));
        medicationRepository.save(medication);
        medicationId = medication.getId();
        now = time.now().truncatedTo(ChronoUnit.MICROS);
        me = currentUser.staffId().orElse(currentUser.accountId());
        shiftNurses.assignNurse(residentId, me);
    }

    private String dueDoseKey() {
        Prescription p = new Prescription(
                residentId,
                medicationId,
                new BigDecimal("1"),
                "viên",
                "Uống",
                PrescriptionType.PERIODIC,
                FrequencyType.TIMED_SLOTS,
                "[\"08:00\"]",
                null,
                null,
                null,
                null,
                null,
                now.minus(1, ChronoUnit.DAYS),
                null,
                MedicationSource.FACILITY,
                PrescriberType.EXTERNAL,
                "Bệnh viện A",
                "BS Hùng",
                10L,
                java.time.LocalDate.now().minusDays(1),
                null,
                "Sau ăn",
                PrescriptionStatus.ACTIVE,
                false,
                null,
                null,
                10L,
                now.minus(1, ChronoUnit.DAYS),
                Set.of(103L),
                now);
        p.applyBf07(TimeCriticality.NORMAL, null, null);
        prescriptionRepository.save(p);
        Instant scheduled = now.minus(5, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES);
        MedicationDose dose = new MedicationDose(
                p.getId(),
                residentId,
                medicationId,
                scheduled,
                scheduled.minus(30, ChronoUnit.MINUTES),
                scheduled.plus(30, ChronoUnit.MINUTES),
                BigDecimal.ONE,
                "viên",
                MedicationSource.FACILITY,
                false,
                DoseStatus.DUE,
                1L,
                now);
        dose.markDue(now);
        doseRepository.save(dose);
        return MedicationScheduleCalculator.doseKey(p.getId(), scheduled);
    }

    private String unsavedDoseKey() {
        Instant scheduled = now.minus(5, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES);
        Prescription p = new Prescription(
                residentId,
                medicationId,
                new BigDecimal("1"),
                "viên",
                "Uống",
                PrescriptionType.PERIODIC,
                FrequencyType.TIMED_SLOTS,
                "[\"" + java.time.LocalTime.ofInstant(scheduled, java.time.ZoneId.of("Asia/Ho_Chi_Minh")) + "\"]",
                null,
                null,
                null,
                null,
                null,
                now.minus(1, ChronoUnit.DAYS),
                null,
                MedicationSource.FACILITY,
                PrescriberType.EXTERNAL,
                "Bệnh viện A",
                "BS Hùng",
                10L,
                java.time.LocalDate.now().minusDays(1),
                null,
                "Sau ăn",
                PrescriptionStatus.ACTIVE,
                false,
                null,
                null,
                10L,
                now.minus(1, ChronoUnit.DAYS),
                Set.of(103L),
                now);
        p.applyBf07(TimeCriticality.NORMAL, null, null);
        prescriptionRepository.save(p);
        return MedicationScheduleCalculator.doseKey(p.getId(), scheduled);
    }

    @Test
    void BR_M07_26_twoReceiptsOfAnUnsavedDoseAtOnce_bothAnswerAndOneRowIsSaved() throws Exception {
        for (int round = 0; round < 5; round++) {
            String key = unsavedDoseKey();
            var barrier = new java.util.concurrent.CyclicBarrier(2);
            try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
                java.util.concurrent.Callable<Object> receive = () -> {
                    barrier.await();
                    return workflow.receive(key, me, now);
                };
                for (var result : pool.invokeAll(java.util.List.of(receive, receive))) result.get();
            }
            assertThat(dose(key).isReceivedBy(me)).isTrue();
        }
    }

    private MedicationDose dose(String key) {
        var parsed = administration.parseDoseKey(key);
        return doseRepository
                .findByPrescriptionIdAndScheduledTime(parsed.prescriptionId(), parsed.scheduledTime())
                .orElseThrow();
    }

    private static AdministerDoseRequest administered(Instant at) {
        return new AdministerDoseRequest(at, null, null, null, null, null, null, null, false, null, null);
    }

    private static BusinessException conflict(Runnable call, String code) {
        BusinessException e = catchThrowableOfType(BusinessException.class, call::run);
        assertThat(e).as("phải bị chặn " + code).isNotNull();
        assertThat(e.errorCode()).isEqualTo(code);
        return e;
    }

    @Test
    void administer_withoutReceive_is409DoseNotReceived() {
        String key = dueDoseKey();
        BusinessException e = conflict(
                () -> administration.administerDose(key, administered(now), me, null, now), "DOSE_NOT_RECEIVED");
        assertThat(e.status()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(dose(key).getStatus()).isEqualTo(DoseStatus.DUE);
    }

    @Test
    void refuse_withoutReceive_is409DoseNotReceived() {
        String key = dueDoseKey();
        conflict(
                () -> administration.refuseDose(
                        key, new RefuseDoseRequest("Không chịu uống", null, null, false), me, null, now),
                "DOSE_NOT_RECEIVED");
    }

    @Test
    void skip_and_postpone_doNotNeedReceive() {
        String skipKey = dueDoseKey();
        administration.skipDose(skipKey, new SkipDoseRequest("Đang ngủ say", null, null, false), me, null, now);
        assertThat(dose(skipKey).getStatus()).isEqualTo(DoseStatus.NOT_ADMINISTERED);

        String postponeKey = dueDoseKey();
        workflow.postpone(postponeKey, "Chờ ăn xong", me, now);
        assertThat(dose(postponeKey).getPostponedAt()).isNotNull();
    }

    @Test
    void receive_thenAdministerBySameNurse_succeeds_andKeepsReceiver() {
        String key = dueDoseKey();
        Instant receivedAt = now.minus(2, ChronoUnit.MINUTES);

        workflow.receive(key, me, receivedAt);
        assertThat(dose(key).isReceivedBy(me)).isTrue();
        assertThat(dose(key).getStatus()).isEqualTo(DoseStatus.DUE);

        administration.administerDose(key, administered(now), me, null, now);
        MedicationDose closed = dose(key);
        assertThat(closed.getStatus()).isEqualTo(DoseStatus.ADMINISTERED);
        assertThat(closed.getReceivedById()).isEqualTo(me);
        assertThat(closed.getReceivedAt()).isEqualTo(receivedAt);
    }

    @Test
    void receive_twiceBySameNurse_keepsFirstTime() {
        String key = dueDoseKey();
        Instant first = now.minus(3, ChronoUnit.MINUTES);
        workflow.receive(key, me, first);
        workflow.receive(key, me, now);
        assertThat(dose(key).getReceivedAt()).isEqualTo(first);
    }

    @Test
    void receive_byOtherNurse_is409ReceivedByOther_withReceiverName() {
        String key = dueDoseKey();
        long other = TestUsers.nextId();
        workflow.receive(key, other, now);

        BusinessException e = conflict(() -> workflow.receive(key, me, now), "DOSE_RECEIVED_BY_OTHER");
        assertThat(e.properties())
                .containsEntry("receivedBy", Long.toString(other))
                .containsKey("receivedAt");
    }

    @Test
    void administer_byOtherNurseAfterReceive_is409ReceivedByOther() {
        String key = dueDoseKey();
        long other = TestUsers.nextId();
        workflow.receive(key, other, now);

        conflict(() -> administration.administerDose(key, administered(now), me, null, now), "DOSE_RECEIVED_BY_OTHER");
        assertThat(dose(key).getStatus()).isEqualTo(DoseStatus.DUE);
    }

    @Test
    void returnReceipt_requiresReason_422() {
        String key = dueDoseKey();
        workflow.receive(key, me, now);
        BusinessException e =
                catchThrowableOfType(BusinessException.class, () -> workflow.returnReceipt(key, " ", me, now));
        assertThat(e).isNotNull();
        assertThat(e.errorCode()).isEqualTo("REASON_REQUIRED");
        assertThat(dose(key).isReceivedBy(me)).isTrue();
    }

    @Test
    void returnReceipt_byNonReceiver_is409ReceivedByOther() {
        String key = dueDoseKey();
        workflow.receive(key, TestUsers.nextId(), now);
        conflict(() -> workflow.returnReceipt(key, "Cầm nhầm", me, now), "DOSE_RECEIVED_BY_OTHER");
    }

    @Test
    void returnReceipt_afterResult_is409InvalidTransition() {
        String key = dueDoseKey();
        workflow.receive(key, me, now);
        administration.administerDose(key, administered(now), me, null, now);

        conflict(() -> workflow.returnReceipt(key, "Cầm nhầm", me, now), "INVALID_TRANSITION");
        assertThat(dose(key).getReceivedById()).isEqualTo(me);
    }

    @Test
    void returnReceipt_thenNewAssigneeCanReceive() {
        String key = dueDoseKey();
        long previous = TestUsers.nextId();
        workflow.receive(key, previous, now);
        conflict(() -> workflow.receive(key, me, now), "DOSE_RECEIVED_BY_OTHER");

        workflow.returnReceipt(key, "Đổi người phụ trách giữa ca", previous, now);
        workflow.receive(key, me, now);
        administration.administerDose(key, administered(now), me, null, now);
        assertThat(dose(key).getReceivedById()).isEqualTo(me);
    }

    @Test
    void receive_isWrittenToAuditLog_andReturnToo() {
        String key = dueDoseKey();
        workflow.receive(key, me, now);
        workflow.returnReceipt(key, "Cầm nhầm", me, now);
        String id = Long.toString(dose(key).getId());

        assertThat(auditLog.recorded(
                        MedicationAuditActions.DOSE_RECEIVED, MedicationAuditActions.DOSE_ENTITY, id, null))
                .hasSize(1);
        assertThat(auditLog.recorded(
                        MedicationAuditActions.DOSE_RECEIPT_RETURNED, MedicationAuditActions.DOSE_ENTITY, id, null))
                .singleElement()
                .satisfies(r -> assertThat(r.reason()).isEqualTo("Cầm nhầm"));
    }

    @Test
    void administer_reportedByOthers_doesNotNeedReceive() {
        String key = dueDoseKey();
        var reported = new AdministerDoseRequest(
                now, null, "FAMILY", null, "Nguyễn Văn B", "Con", null, "Ghi theo báo lại", false, null, null);
        administration.administerDose(key, reported, me, null, now);
        assertThat(dose(key).getStatus()).isEqualTo(DoseStatus.ADMINISTERED);
    }

    private String sync(String key, DoseResultType type, Instant receivedAt) {
        var content = new DoseResultOfflineContent(
                key,
                residentId,
                type,
                now,
                type == DoseResultType.ADMINISTERED ? null : "Lý do",
                null,
                null,
                null,
                null,
                receivedAt);
        return new TransactionTemplate(transactions).execute(status -> offline.apply(content, null, now));
    }

    @Test
    void offlineAdministered_withReceivedAt_recordsReceiptAtDeviceTime_andResult() {
        String key = dueDoseKey();
        Instant receivedAt = now.minus(4, ChronoUnit.MINUTES);

        sync(key, DoseResultType.ADMINISTERED, receivedAt);

        MedicationDose closed = dose(key);
        assertThat(closed.getStatus()).isEqualTo(DoseStatus.ADMINISTERED);
        assertThat(closed.getReceivedById()).isEqualTo(currentUser.accountId());
        assertThat(closed.getReceivedAt()).isEqualTo(receivedAt);
    }

    @Test
    void offlineAdministered_withoutReceivedAt_isRejectedDoseNotReceived() {
        String key = dueDoseKey();
        conflict(() -> sync(key, DoseResultType.ADMINISTERED, null), "DOSE_NOT_RECEIVED");
        assertThat(dose(key).getStatus()).isEqualTo(DoseStatus.DUE);
    }

    @Test
    void offlineAdministered_whenOtherNurseReceivedOnline_isRejectedReceivedByOther() {
        String key = dueDoseKey();
        workflow.receive(key, TestUsers.nextId(), now);
        conflict(() -> sync(key, DoseResultType.ADMINISTERED, now), "DOSE_RECEIVED_BY_OTHER");
        assertThat(dose(key).getStatus()).isEqualTo(DoseStatus.DUE);
    }

    @Test
    void offlineSkipped_withoutReceivedAt_isAccepted() {
        String key = dueDoseKey();
        sync(key, DoseResultType.NOT_ADMINISTERED, null);
        assertThat(dose(key).getStatus()).isEqualTo(DoseStatus.NOT_ADMINISTERED);
    }

    @Test
    void administer_recordedAfterDisconnect_doesNotNeedReceive_butBlocksOtherReceiver() {
        String free = dueDoseKey();
        var afterDisconnect =
                new AdministerDoseRequest(now, null, null, null, null, null, null, null, true, null, null);
        administration.administerDose(free, afterDisconnect, me, null, now);
        assertThat(dose(free).getStatus()).isEqualTo(DoseStatus.ADMINISTERED);

        String taken = dueDoseKey();
        workflow.receive(taken, TestUsers.nextId(), now);
        conflict(() -> administration.administerDose(taken, afterDisconnect, me, null, now), "DOSE_RECEIVED_BY_OTHER");
        conflict(
                () -> administration.refuseDose(
                        taken, new RefuseDoseRequest("Không uống", null, null, true), me, null, now),
                "DOSE_RECEIVED_BY_OTHER");
    }

    @Test
    void administer_beforeReceivedMinute_is422_sameMinuteIsAccepted() {
        String early = dueDoseKey();
        workflow.receive(early, me, now);
        ConditionNotMetException e = catchThrowableOfType(
                ConditionNotMetException.class,
                () -> administration.administerDose(
                        early, administered(now.minus(2, ChronoUnit.MINUTES)), me, null, now));
        assertThat(e).isNotNull();
        assertThat(e.unmetConditions()).extracting(c -> c.code()).contains("ADMINISTERED_BEFORE_RECEIPT");
        assertThat(dose(early).getStatus()).isEqualTo(DoseStatus.DUE);

        administration.administerDose(early, administered(now.truncatedTo(ChronoUnit.MINUTES)), me, null, now);
        assertThat(dose(early).getStatus()).isEqualTo(DoseStatus.ADMINISTERED);
    }

    @Test
    void offlineAdministered_beforeReceivedAt_isRejected() {
        String key = dueDoseKey();
        var content = new DoseResultOfflineContent(
                key,
                residentId,
                DoseResultType.ADMINISTERED,
                now.minus(5, ChronoUnit.MINUTES),
                null,
                null,
                null,
                null,
                null,
                now.minus(1, ChronoUnit.MINUTES));
        ConditionNotMetException e = catchThrowableOfType(
                ConditionNotMetException.class,
                () -> new TransactionTemplate(transactions).execute(status -> offline.apply(content, null, now)));
        assertThat(e).isNotNull();
        assertThat(dose(key).getStatus()).isEqualTo(DoseStatus.DUE);
    }

    @Test
    void handoffReceipt_handlesLostTakeOverAndAlreadyAdministered() {
        long other = TestUsers.nextId();

        String key1 = dueDoseKey();
        workflow.receive(key1, other, now);
        workflow.handoffReceipt(
                key1,
                com.eldercare.backend.medication.internal.dose.service.DoseWorkflowService.HandoffOutcome
                        .LOST_OR_DAMAGED,
                "Điều dưỡng A ngất làm rơi vỡ liều",
                null,
                null,
                me,
                now);
        assertThat(dose(key1).isReceived()).isFalse();

        workflow.receive(key1, me, now);
        assertThat(dose(key1).isReceivedBy(me)).isTrue();

        String key2 = dueDoseKey();
        workflow.receive(key2, other, now);
        workflow.handoffReceipt(
                key2,
                com.eldercare.backend.medication.internal.dose.service.DoseWorkflowService.HandoffOutcome.TAKE_OVER,
                "Điều dưỡng A ngất, liều vẫn nguyên tại giường",
                null,
                null,
                me,
                now);
        assertThat(dose(key2).isReceivedBy(me)).isTrue();

        String key3 = dueDoseKey();
        workflow.receive(key3, other, now);
        workflow.handoffReceipt(
                key3,
                com.eldercare.backend.medication.internal.dose.service.DoseWorkflowService.HandoffOutcome
                        .ALREADY_ADMINISTERED,
                "Cụ đã uống trước khi A ngất",
                now,
                null,
                me,
                now);
        assertThat(dose(key3).getStatus()).isEqualTo(DoseStatus.ADMINISTERED);
    }
}
