package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.medication.api.dto.MedicationSource;
import com.eldercare.backend.medication.api.events.MedicationBilledEvent;
import com.eldercare.backend.medication.internal.catalog.domain.Medication;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.dose.domain.RecordPrnBody;
import com.eldercare.backend.medication.internal.dose.service.PrnMedicationService;
import com.eldercare.backend.medication.internal.family.domain.ConfirmBatchUseBody;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatchResponse;
import com.eldercare.backend.medication.internal.family.domain.ReceiveBatchBody;
import com.eldercare.backend.medication.internal.family.service.FamilyMedicationService;
import com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberBody;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberType;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionResponse;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.service.PrescriptionService;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.fake.medication.FakeM07Config;
import com.eldercare.backend.support.fake.medication.FakeShiftNursePort;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

/**
 * Q-461 (BR-M07-05, BR-M07-33, 11.4): luồng thuốc nhẹ do gia đình chuẩn bị, không toa. Điều dưỡng tiếp nhận lô, nhập đơn
 * dùng khi cần theo hướng dẫn của người đại diện, xác nhận sử dụng, rồi ghi từng lần lấy thuốc cho người cao tuổi; viện
 * không cấp thuốc nên không phát sự kiện tính phí.
 */
@Import(FakeM07Config.class)
@RecordApplicationEvents
class Q_461_FamilyGuidancePrnFlowIT extends M07IntegrationTestBase {

    @Autowired
    PrescriptionService prescriptionService;

    @Autowired
    PrescriptionRepository prescriptionRepository;

    @Autowired
    MedicationRepository medicationRepository;

    @Autowired
    FamilyMedicationService familyMedication;

    @Autowired
    PrnMedicationService prnService;

    @Autowired
    FakeShiftNursePort shiftNurses;

    @Autowired
    ApplicationEvents events;

    @Autowired
    org.springframework.jdbc.core.JdbcTemplate jdbc;

    private final long residentId = TestUsers.nextId();
    private Long otcMedicationId;
    private long nurseAccountId;

    @BeforeEach
    void setUp() {
        jdbc.update(
                "INSERT INTO resident_module_state (resident_id, module, data, version, updated_at)"
                        + " VALUES (?, 'M07', JSON_OBJECT(), 0, UTC_TIMESTAMP(6)) ON DUPLICATE KEY UPDATE version = version",
                residentId);
        Medication otc = new Medication(
                "Paracetamol " + TestUsers.nextId(), "500mg", "Viên nén", "Uống", "viên", 30, 30, false, Set.of(301L));
        otc.setAllowInternalPrescribe(true); // cờ "thuốc không kê đơn" (Q-461)
        otcMedicationId = medicationRepository.save(otc).getId();
        user.set(nurse.user());
        nurseAccountId = nurse.user().accountId();
        assignNurse(nurse, residentId);
        shiftNurses.assignNurse(residentId, nurse.staffId());
    }

    private FamilyMedicationBatchResponse receive() {
        ReceiveBatchBody body = new ReceiveBatchBody();
        body.setMedicationId(otcMedicationId);
        body.setInitialQuantity(new BigDecimal("20"));
        body.setUnit("viên");
        body.setExpiryDate(LocalDate.now().plusYears(1));
        body.setPackagingCondition("Nguyên vỉ");
        body.setHasPrescription(false);
        body.setDelivererType("FAMILY_MEMBER");
        body.setDelivererName("Chị Lan");
        body.setRelationship("Con gái");
        body.setLabelOk(true);
        body.setExpiryOk(true);
        body.setPackagingOk(true);
        body.setNameOk(true);
        return familyMedication.receiveBatch(residentId, body, nurseAccountId);
    }

    private CreatePrescriptionBody guidance(String prescriberType, String source, Long medicationId) {
        CreatePrescriptionBody body = new CreatePrescriptionBody();
        body.setMedicationId(medicationId);
        body.setDosage(new BigDecimal("1"));
        body.setRoute("Uống");
        body.setPrescriptionType("PRN");
        body.setMinIntervalMinutes(360);
        body.setMaxDosesPer24h(2);
        body.setMedicationSource(source);
        body.setStartedAt(Instant.now().minus(1, ChronoUnit.MINUTES));
        body.setEndedAt(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(7));
        body.setIndication("Sốt, đau đầu");
        PrescriberBody prescriber = new PrescriberBody();
        prescriber.setType(prescriberType);
        prescriber.setPrescriberName("Chị Lan");
        prescriber.setPrescribedAt(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")));
        body.setPrescriber(prescriber);
        return body;
    }

    @Test
    void nurseReceivesBatch_entersGuidance_confirmsUse_andRecordsEachTake_withNoFeeEvent() {
        var batch = receive();
        assertThat(String.valueOf(batch.getStatus())).isEqualTo("PENDING_RECONCILIATION");

        PrescriptionResponse created = prescriptionService.create(
                PrescriptionService.target(residentId),
                residentId,
                guidance("FAMILY", "FAMILY_SENT", otcMedicationId),
                nurseAccountId,
                false);
        var saved = prescriptionRepository.findById(created.id()).orElseThrow();
        assertThat(saved.getPrescriberType()).isEqualTo(PrescriberType.FAMILY);
        assertThat(saved.getMedicationSource()).isEqualTo(MedicationSource.FAMILY_SENT);

        ConfirmBatchUseBody use = new ConfirmBatchUseBody();
        use.setPrescriptionIds(List.of(created.id()));
        use.setPackagingRecognizable(true);
        assertThat(String.valueOf(familyMedication
                        .confirmUse(batch.getId(), use, nurseAccountId)
                        .getStatus()))
                .isEqualTo("IN_USE");

        RecordPrnBody take = new RecordPrnBody();
        take.setDosage(new BigDecimal("1"));
        take.setReason("Sốt 38,6 °C");
        take.setAdministeredAt(Instant.now().minus(30, ChronoUnit.SECONDS));
        assertThat(prnService.recordPrn(created.id(), take, nurseAccountId)).isNotNull();
        // Ghi lần dùng thì trừ số lượng lô gia đình gửi (D yêu cầu 2026-12-22): 20 viên, dùng 1 viên còn 19
        assertThat(jdbc.queryForObject(
                        "SELECT remaining_quantity FROM family_medication_batch WHERE id = ?",
                        java.math.BigDecimal.class,
                        batch.getId()))
                .isEqualByComparingTo("19");

        // dùng lại ngay: chưa đủ khoảng cách tối thiểu (BR-M07-04)
        RecordPrnBody again = new RecordPrnBody();
        again.setDosage(new BigDecimal("1"));
        again.setReason("Vẫn sốt");
        again.setAdministeredAt(Instant.now().minus(10, ChronoUnit.SECONDS));
        assertThatThrownBy(() -> prnService.recordPrn(created.id(), again, nurseAccountId))
                .isInstanceOf(BusinessException.class);

        // viện không cấp thuốc: lần dùng không là sự kiện tính phí (BR-M07-14 chỉ áp cho nguồn viện cũ)
        assertThat(events.stream(MedicationBilledEvent.class)
                        .filter(e -> e.residentId() == residentId)
                        .count())
                .isZero();
    }

    @Test
    void guidanceIsRejected_forFacilitySource_andForInternalType_unmarkedMedicationAllowed() {
        // Q-514: thuốc chưa đánh dấu "không kê đơn" trong danh mục vẫn lập được đơn theo hướng dẫn gia đình
        Medication unmarked = new Medication(
                "Amlodipin " + TestUsers.nextId(), "5mg", "Viên nén", "Uống", "viên", 30, 30, false, Set.of(302L));
        unmarked.setAllowInternalPrescribe(false);
        Long unmarkedId = medicationRepository.save(unmarked).getId();
        assertThat(prescriptionService.create(
                        PrescriptionService.target(residentId),
                        residentId,
                        guidance("FAMILY", "FAMILY_SENT", unmarkedId),
                        nurseAccountId,
                        false))
                .isNotNull();

        assertThatThrownBy(() -> prescriptionService.create(
                        PrescriptionService.target(residentId),
                        residentId,
                        guidance("FAMILY", "FACILITY", otcMedicationId),
                        nurseAccountId,
                        false))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("FACILITY_SUPPLY_DISABLED"));

        assertThatThrownBy(() -> prescriptionService.create(
                        PrescriptionService.target(residentId),
                        residentId,
                        guidance("INTERNAL", "FAMILY_SENT", otcMedicationId),
                        nurseAccountId,
                        false))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo("INTERNAL_PRESCRIBING_DISABLED"));
    }

    @Test
    void FR_042_recordPrnSucceeds_whenClosedBatchExistsWithBindings() {
        FamilyMedicationBatchResponse closedBatch = receive();
        PrescriptionResponse rx1 = prescriptionService.create(
                PrescriptionService.target(residentId),
                residentId,
                guidance("FAMILY", "FAMILY_SENT", otcMedicationId),
                nurseAccountId,
                false);
        ConfirmBatchUseBody confirm1 = new ConfirmBatchUseBody();
        confirm1.setPrescriptionIds(List.of(rx1.id()));
        confirm1.setPackagingRecognizable(true);
        familyMedication.confirmUse(closedBatch.getId(), confirm1, nurseAccountId);
        familyMedication.markDepleted(closedBatch.getId(), nurseAccountId);

        FamilyMedicationBatchResponse activeBatch = receive();
        ConfirmBatchUseBody confirm2 = new ConfirmBatchUseBody();
        confirm2.setPrescriptionIds(List.of(rx1.id()));
        confirm2.setPackagingRecognizable(true);
        familyMedication.confirmUse(activeBatch.getId(), confirm2, nurseAccountId);

        RecordPrnBody prn = new RecordPrnBody();
        prn.setDosage(BigDecimal.ONE);
        prn.setReason("Sốt nhẹ");
        assertThat(prnService.recordPrn(rx1.id(), prn, nurseAccountId)).isNotNull();
    }
}
