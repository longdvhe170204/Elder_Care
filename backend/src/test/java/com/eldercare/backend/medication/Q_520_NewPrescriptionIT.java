package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.medication.api.dto.MedicationSource;
import com.eldercare.backend.medication.internal.catalog.domain.Medication;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.family.domain.DelivererType;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatch;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatchStatus;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationPrescription;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationBatchRepository;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationPrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.FrequencyBody;
import com.eldercare.backend.medication.internal.prescription.domain.FrequencyType;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberBody;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberType;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionResponse;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.domain.TimeCriticality;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.reconciliation.service.NewPrescriptionService;
import com.eldercare.backend.medication.internal.reconciliation.service.NewPrescriptionService.Line;
import com.eldercare.backend.medication.internal.reconciliation.service.NewPrescriptionService.PrnDecision;
import com.eldercare.backend.support.RealCareFixture;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.fake.medication.FakeM07Config;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

/**
 * Q-520: nhập đơn thuốc mới thay phiếu đối chiếu. Y lệnh theo đơn cũ ngừng, y lệnh dùng khi cần giữ hoặc ngừng theo ý
 * kiến bác sĩ khám, y lệnh mới dùng ngay, lô cũ cùng thuốc chuyển sang y lệnh mới, lô kèm đơn nhận Đang sử dụng.
 */
@Import(FakeM07Config.class)
class Q_520_NewPrescriptionIT extends M07IntegrationTestBase {

    @Autowired
    NewPrescriptionService newPrescriptions;

    @Autowired
    PrescriptionRepository prescriptions;

    @Autowired
    MedicationRepository medications;

    @Autowired
    FamilyMedicationBatchRepository batches;

    @Autowired
    FamilyMedicationPrescriptionRepository links;

    @Autowired
    com.eldercare.backend.support.fake.medication.FakeShiftNursePort shiftNurses;

    private long residentId;
    private Instant now;
    private Medication amlodipin;
    private Medication smecta;
    private Medication atorvastatin;

    @BeforeEach
    void setUp() {
        now = time.now();
        residentId = new RealCareFixture(jdbc, time).resident("IN_RESIDENCE", "LONG_TERM_RESIDENTIAL", now);
        jdbc.update(
                "INSERT INTO resident_module_state (resident_id, module, data, version, updated_at)"
                        + " VALUES (?, 'M07', JSON_OBJECT(), 0, UTC_TIMESTAMP(6)) ON DUPLICATE KEY UPDATE version = version",
                residentId);
        amlodipin = medications.save(new Medication(
                "Amlodipin Q520-" + TestUsers.nextId(), "5 mg", "Uống", "Viên", "viên", 30, 30, false, Set.of()));
        smecta = medications.save(new Medication(
                "Smecta Q520-" + TestUsers.nextId(), "3 g", "Uống", "Gói", "gói", 30, 30, false, Set.of()));
        atorvastatin = medications.save(new Medication(
                "Atorvastatin Q520-" + TestUsers.nextId(), "10 mg", "Uống", "Viên", "viên", 30, 30, false, Set.of()));
        shiftNurses.assignNurse(residentId, nurse.staffId());
        user.set(nurse.user());
    }

    @Test
    void Q520_newPrescription_stopsOldOrders_keepsPrnByDecision_movesLots_andReceivesNewLots() {
        Prescription oldAmlodipin = order(amlodipin, PrescriptionType.PERIODIC);
        Prescription prn = order(smecta, PrescriptionType.PRN);
        FamilyMedicationBatch oldLot = lotFor(oldAmlodipin, amlodipin);

        List<PrescriptionResponse> created = newPrescriptions.apply(
                residentId,
                List.of(
                        new Line(
                                line(amlodipin, "2"),
                                new BigDecimal("60"),
                                "viên",
                                LocalDate.now().plusYears(1)),
                        new Line(
                                line(atorvastatin, "1"),
                                new BigDecimal("30"),
                                "viên",
                                LocalDate.now().plusYears(1))),
                List.of(new PrnDecision(prn.getId(), true)),
                nurse.user().accountId());

        assertThat(created).hasSize(2);
        assertThat(created).allSatisfy(c -> assertThat(c.status()).isEqualTo("ACTIVE"));
        assertThat(prescriptions.findById(oldAmlodipin.getId()).orElseThrow().getStatus())
                .isEqualTo(PrescriptionStatus.DISCONTINUED);
        assertThat(prescriptions.findById(prn.getId()).orElseThrow().getStatus())
                .isEqualTo(PrescriptionStatus.ACTIVE);

        long newAmlodipinId = created.stream()
                .filter(c -> c.medicationId().equals(amlodipin.getId()))
                .findFirst()
                .orElseThrow()
                .id();
        assertThat(links.findByBatchIdAndBoundToIsNull(oldLot.getId()))
                .extracting(FamilyMedicationPrescription::getPrescriptionId)
                .contains(newAmlodipinId);
        for (PrescriptionResponse c : created) {
            assertThat(links.findByPrescriptionIdAndBoundToIsNull(c.id())).isNotEmpty();
        }
    }

    @Test
    void Q520_prnStoppedByDecision_andItsLotHeld() {
        order(amlodipin, PrescriptionType.PERIODIC);
        Prescription prn = order(smecta, PrescriptionType.PRN);
        FamilyMedicationBatch prnLot = lotFor(prn, smecta);

        newPrescriptions.apply(
                residentId,
                List.of(new Line(line(amlodipin, "1"), null, null, null)),
                List.of(new PrnDecision(prn.getId(), false)),
                nurse.user().accountId());

        assertThat(prescriptions.findById(prn.getId()).orElseThrow().getStatus())
                .isEqualTo(PrescriptionStatus.DISCONTINUED);
        assertThat(batches.findById(prnLot.getId()).orElseThrow().getStatus())
                .isEqualTo(FamilyMedicationBatchStatus.HOLD_ONLY);
    }

    @Test
    void Q520_missingPrnDecision_isRejected() {
        order(smecta, PrescriptionType.PRN);

        BusinessException ex = catchThrowableOfType(
                BusinessException.class,
                () -> newPrescriptions.apply(
                        residentId,
                        List.of(new Line(line(amlodipin, "1"), null, null, null)),
                        List.of(),
                        nurse.user().accountId()));

        assertThat(ex.errorCode()).isEqualTo("PRN_DECISION_REQUIRED");
    }

    private CreatePrescriptionBody line(Medication med, String dosage) {
        CreatePrescriptionBody b = new CreatePrescriptionBody();
        b.setMedicationId(med.getId());
        b.setDosage(new BigDecimal(dosage));
        b.setRoute("Uống");
        b.setPrescriptionType("PERIODIC");
        FrequencyBody f = new FrequencyBody();
        f.setType("TIMED_SLOTS");
        f.setTimedSlots(List.of("08:00"));
        b.setFrequency(f);
        b.setMedicationSource("FAMILY_SENT");
        PrescriberBody p = new PrescriberBody();
        p.setType("EXTERNAL");
        p.setFacilityName("BV Bạch Mai");
        p.setPrescriberName("BS. Trần Thị B");
        p.setPrescribedAt(LocalDate.now());
        b.setPrescriber(p);
        return b;
    }

    private Prescription order(Medication med, PrescriptionType type) {
        boolean prn = type == PrescriptionType.PRN;
        Prescription p = new Prescription(
                residentId,
                med.getId(),
                BigDecimal.ONE,
                med.getUsageUnit(),
                "Uống",
                type,
                prn ? null : FrequencyType.TIMED_SLOTS,
                prn ? null : "[\"08:00\"]",
                null,
                null,
                null,
                prn ? 240 : null,
                prn ? 3 : null,
                now.minus(10, ChronoUnit.DAYS),
                null,
                MedicationSource.FAMILY_SENT,
                prn ? PrescriberType.FAMILY : PrescriberType.EXTERNAL,
                prn ? null : "PK Nội",
                prn ? "Người nhà" : "BS. Cũ",
                10L,
                LocalDate.now().minusDays(10),
                null,
                null,
                PrescriptionStatus.ACTIVE,
                false,
                null,
                null,
                10L,
                now.minus(10, ChronoUnit.DAYS),
                Set.of(),
                now);
        p.applyBf07(TimeCriticality.NORMAL, null, prn ? "Khi đi ngoài phân lỏng" : null);
        return prescriptions.save(p);
    }

    private FamilyMedicationBatch lotFor(Prescription order, Medication med) {
        FamilyMedicationBatch b = batches.save(new FamilyMedicationBatch(
                residentId,
                med.getId(),
                med.getName(),
                null,
                med.getConcentration(),
                new BigDecimal("30"),
                med.getUsageUnit(),
                LocalDate.now().plusYears(1),
                "Nguyên vẹn",
                !PrescriptionType.PRN.equals(order.getPrescriptionType()),
                null,
                DelivererType.FAMILY_MEMBER,
                null,
                "Người nhà",
                null,
                null,
                10L,
                now,
                FamilyMedicationBatchStatus.IN_USE,
                null,
                now));
        links.save(new FamilyMedicationPrescription(b.getId(), order.getId(), now));
        return b;
    }
}
