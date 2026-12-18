package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.api.dto.MedicationSource;
import com.eldercare.backend.medication.internal.catalog.domain.Medication;
import com.eldercare.backend.medication.internal.catalog.domain.MedicationStatus;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.catalog.service.MedicationAutoResolver;
import com.eldercare.backend.medication.internal.dose.persistence.MedicationDoseRepository;
import com.eldercare.backend.medication.internal.family.domain.DelivererType;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatch;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationBatchStatus;
import com.eldercare.backend.medication.internal.family.domain.FamilyMedicationPrescription;
import com.eldercare.backend.medication.internal.family.domain.ReceiveBatchBody;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationBatchRepository;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationPrescriptionRepository;
import com.eldercare.backend.medication.internal.family.service.FamilyMedicationService;
import com.eldercare.backend.medication.internal.family.service.PeriodicIntakeReconciliationPort;
import com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.FrequencyBody;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberBody;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberType;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionCheckResult;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionIssueType;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionResponse;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionBasisRepository;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionIssueRepository;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.prescription.service.HealthAllergyPort;
import com.eldercare.backend.medication.internal.prescription.service.PrescribingAuthority;
import com.eldercare.backend.medication.internal.prescription.service.PrescriptionService;
import com.eldercare.backend.medication.internal.prescription.service.PrescriptionValidator;
import com.eldercare.backend.medication.internal.reconciliation.domain.MedicationReconciliation;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationDecision;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationItem;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationItemSource;
import com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationReason;
import com.eldercare.backend.medication.internal.reconciliation.persistence.MedicationReconciliationRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ReconciliationItemRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ResidentMedicationLock;
import com.eldercare.backend.medication.internal.reconciliation.service.MedicationReconciliationService;
import com.eldercare.backend.medication.internal.reconciliation.service.ReconciliationDeadlines;
import com.eldercare.backend.resident.api.AllergenApi;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.AllergenGroup;
import com.eldercare.backend.resident.api.dto.AllergenView;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

class MedicationFlowRedesignTest {

    private static final Instant NOW = Instant.parse("2026-12-06T03:00:00Z");
    private static final BusinessTime TIME = new BusinessTime(Clock.fixed(NOW, ZoneOffset.UTC));

    private static void setField(Object target, String name, Object value) {
        try {
            Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void REDESIGN_01_autoResolver_createsMedicationAndMatchesAllergenAndReusesNormalizedConc() {
        MedicationRepository medRepo = mock(MedicationRepository.class);
        AllergenApi allergenApi = mock(AllergenApi.class);
        MedicationAutoResolver resolver = new MedicationAutoResolver(medRepo, allergenApi);

        Medication existing =
                new Medication("Paracetamol", "500 mg", "Viên nén", "Uống", "viên", 30, 30, false, Set.of(9101L));
        setField(existing, "id", 50L);

        when(allergenApi.activeAllergens(null))
                .thenReturn(List.of(new AllergenView(9102L, "Acid ascorbic", AllergenGroup.ACTIVE_INGREDIENT)));
        when(medRepo.search(null, MedicationStatus.ACTIVE)).thenReturn(List.of(existing));
        when(medRepo.save(any(Medication.class))).thenAnswer(inv -> {
            Medication m = inv.getArgument(0);
            setField(m, "id", 51L);
            return m;
        });

        // Khớp tên + hàm lượng không phân biệt khoảng trắng ("500mg" == "500 mg") -> tái sử dụng mã 50
        Medication reused = resolver.resolveOrCreate(null, "paracetamol", "500mg", "viên", "Uống", "viên", null, null);
        assertThat(reused.getId()).isEqualTo(50L);

        // Chưa có -> tự sinh thuốc mới & ghép mã dị nguyên từ hoạt chất
        Medication created = resolver.resolveOrCreate(
                null, "Vitamin C", "250 mg", "Viên nén", "Uống", "viên", "Acid ascorbic", null);
        assertThat(created.getId()).isEqualTo(51L);
        assertThat(created.getAllergenIds()).containsExactly(9102L);
        assertThat(created.getActiveIngredientText()).isEqualTo("Acid ascorbic");
        // Thuốc tự sinh không mặc định là thuốc không kê đơn (BR-M07-33): Bác sĩ hoặc Quản lý viện đánh dấu ở danh mục
        assertThat(created.isAllowInternalPrescribe()).isFalse();

        // Không ghi hàm lượng thì không tự khớp thuốc có hàm lượng (tránh gắn sai hàm lượng): tạo bản ghi riêng
        Medication noConc = resolver.resolveOrCreate(null, "Paracetamol", "", "viên", "Uống", "viên", null, null);
        assertThat(noConc.getId()).isNotEqualTo(50L);
    }

    @Test
    void REDESIGN_02_validator_catchesDuplicateIngredientByFreeTextAndFallbackName() {
        PrescriptionValidator validator = new PrescriptionValidator();
        Prescription rx = new Prescription(
                9L,
                51L,
                BigDecimal.ONE,
                "viên",
                "Uống",
                PrescriptionType.PERIODIC,
                null,
                "[\"08:00\"]",
                null,
                null,
                null,
                null,
                null,
                NOW,
                LocalDate.of(2026, 12, 20),
                MedicationSource.FAMILY_SENT,
                PrescriberType.EXTERNAL,
                "BV Bạch Mai",
                "BS An",
                1L,
                LocalDate.of(2026, 12, 5),
                null,
                null,
                PrescriptionStatus.ACTIVE,
                false,
                null,
                null,
                1L,
                NOW,
                Set.of(),
                NOW);
        setField(rx, "id", 77L);

        PrescriptionCheckResult res = validator.validate(
                Set.of(),
                Map.of("acid ascorbic", "Acid ascorbic"),
                Map.of(77L, Set.of("acid ascorbic")),
                List.of(rx),
                List.of(),
                null);

        assertThat(res.issues()).hasSize(1);
        assertThat(res.issues().get(0).issueType()).isEqualTo(PrescriptionIssueType.DUPLICATE_ACTIVE_INGREDIENT);
        assertThat(res.issues().get(0).duplicatePrescriptionId()).isEqualTo(77L);
        assertThat(res.issues().get(0).activeIngredient()).isEqualTo("Acid ascorbic");
    }

    @Test
    void REDESIGN_03_flowA_prnIntakeAutoBindsExistingOrder_andPeriodicIntakeSendsReconciliation() {
        FamilyMedicationBatchRepository batchRepo = mock(FamilyMedicationBatchRepository.class);
        FamilyMedicationPrescriptionRepository linkRepo = mock(FamilyMedicationPrescriptionRepository.class);
        PrescriptionRepository rxRepo = mock(PrescriptionRepository.class);
        MedicationRepository medRepo = mock(MedicationRepository.class);
        ResidentMedicationLock lock = mock(ResidentMedicationLock.class);
        ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
        MedicationAutoResolver resolver = mock(MedicationAutoResolver.class);
        PeriodicIntakeReconciliationPort reconPort = mock(PeriodicIntakeReconciliationPort.class);

        FamilyMedicationService svc = new FamilyMedicationService(
                batchRepo, linkRepo, rxRepo, medRepo, lock, events, TIME, resolver, reconPort);

        Medication med = new Medication("Paracetamol", "500 mg", "viên", "Uống", "viên", 30, 30, false, Set.of());
        setField(med, "id", 10L);
        when(resolver.resolveOrCreate(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(med);
        when(medRepo.findById(10L)).thenReturn(Optional.of(med));
        when(batchRepo.save(any(FamilyMedicationBatch.class))).thenAnswer(inv -> {
            FamilyMedicationBatch b = inv.getArgument(0);
            if (b.getId() == null) setField(b, "id", 88L);
            return b;
        });

        Prescription activePrn = new Prescription(
                9L,
                10L,
                BigDecimal.ONE,
                "viên",
                "Uống",
                PrescriptionType.PRN,
                null,
                null,
                null,
                null,
                null,
                240,
                3,
                NOW,
                LocalDate.of(2026, 12, 20),
                MedicationSource.FAMILY_SENT,
                PrescriberType.INTERNAL,
                null,
                null,
                5L,
                null,
                null,
                null,
                PrescriptionStatus.ACTIVE,
                false,
                null,
                null,
                5L,
                NOW,
                Set.of(),
                NOW);
        setField(activePrn, "id", 201L);
        when(rxRepo.findByResidentIdAndStatusIn(
                        9L, List.of(PrescriptionStatus.ACTIVE, PrescriptionStatus.PENDING_EFFECTIVE)))
                .thenReturn(List.of(activePrn));

        ReceiveBatchBody prnReq = new ReceiveBatchBody();
        prnReq.setCustomName("Paracetamol");
        prnReq.setCustomConcentration("500mg");
        prnReq.setInitialQuantity(new BigDecimal("10"));
        prnReq.setUnit("viên");
        prnReq.setExpiryDate(LocalDate.of(2027, 12, 1));
        prnReq.setHasPrescription(false);
        prnReq.setDelivererType("FAMILY_MEMBER");
        prnReq.setDelivererName("Con gái");
        prnReq.setLabelOk(true);
        prnReq.setExpiryOk(true);
        prnReq.setPackagingOk(true);
        prnReq.setNameOk(true);

        var prnRes = svc.receiveBatch(9L, prnReq, 3L);
        assertThat(prnRes.getStatus()).isEqualTo("IN_USE");
        assertThat(prnRes.getBoundPrescriptionIds()).containsExactly(201L);

        // Hướng 1 Luồng B: thuốc định kỳ kèm thông tin toa gửi thẳng port đối chiếu
        ReceiveBatchBody periodicReq = new ReceiveBatchBody();
        periodicReq.setCustomName("Amlodipin");
        periodicReq.setCustomConcentration("5 mg");
        periodicReq.setInitialQuantity(new BigDecimal("30"));
        periodicReq.setUnit("viên");
        periodicReq.setExpiryDate(LocalDate.of(2027, 12, 1));
        periodicReq.setHasPrescription(true);
        periodicReq.setDelivererType("FAMILY_MEMBER");
        periodicReq.setDelivererName("Con gái");
        periodicReq.setLabelOk(true);
        periodicReq.setExpiryOk(true);
        periodicReq.setPackagingOk(true);
        periodicReq.setNameOk(true);
        var order = new ReceiveBatchBody.ReconciliationOrderBody();
        order.setFacilityName("BV Bạch Mai");
        periodicReq.setReconciliationOrder(order);

        svc.receiveBatch(9L, periodicReq, 3L);
        verify(reconPort)
                .attachReceivedBatchToReconciliation(
                        org.mockito.ArgumentMatchers.eq(9L),
                        any(),
                        org.mockito.ArgumentMatchers.eq(order),
                        org.mockito.ArgumentMatchers.eq(3L));
        verify(reconPort, never())
                .attachReceivedBatchToReconciliation(
                        org.mockito.ArgumentMatchers.eq(9L),
                        any(),
                        org.mockito.ArgumentMatchers.isNull(),
                        any(Long.class));
    }

    // Gửi thêm thuốc đang dùng (Q-513): chỉ gắn ngay khi lô khớp hết thuốc của đơn; khác hoạt chất, dạng thuốc, đường
    // dùng,
    // đơn vị thì báo 409, không lưu lô (lô Paracetamol hoạt chất "yyy" từng gắn vào đơn Paracetamol)
    @Test
    void Q513_loKhacHoatChatDangThuocDuongDungDonVi_khongGanVaoDonDangDung() {
        FamilyMedicationBatchRepository batchRepo = mock(FamilyMedicationBatchRepository.class);
        FamilyMedicationPrescriptionRepository linkRepo = mock(FamilyMedicationPrescriptionRepository.class);
        PrescriptionRepository rxRepo = mock(PrescriptionRepository.class);
        MedicationRepository medRepo = mock(MedicationRepository.class);
        MedicationAutoResolver resolver = mock(MedicationAutoResolver.class);
        FamilyMedicationService svc = new FamilyMedicationService(
                batchRepo,
                linkRepo,
                rxRepo,
                medRepo,
                mock(ResidentMedicationLock.class),
                mock(ApplicationEventPublisher.class),
                TIME,
                resolver,
                mock(PeriodicIntakeReconciliationPort.class));

        Medication med = new Medication("Paracetamol", "500 mg", "Viên nén", "Uống", "viên", 30, 30, false, Set.of());
        setField(med, "id", 10L);
        med.setActiveIngredientText("Paracetamol");
        when(resolver.resolveOrCreate(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(med);
        when(medRepo.findById(10L)).thenReturn(Optional.of(med));
        when(batchRepo.save(any(FamilyMedicationBatch.class))).thenAnswer(inv -> {
            FamilyMedicationBatch b = inv.getArgument(0);
            if (b.getId() == null) setField(b, "id", 88L);
            return b;
        });
        Prescription periodic = new Prescription(
                9L,
                10L,
                BigDecimal.ONE,
                "viên",
                "Uống",
                PrescriptionType.PERIODIC,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                NOW,
                null,
                MedicationSource.FAMILY_SENT,
                PrescriberType.EXTERNAL,
                null,
                null,
                5L,
                null,
                null,
                null,
                PrescriptionStatus.ACTIVE,
                false,
                null,
                null,
                5L,
                NOW,
                Set.of(),
                NOW);
        setField(periodic, "id", 2L);
        when(rxRepo.findByResidentIdAndStatusIn(
                        9L, List.of(PrescriptionStatus.ACTIVE, PrescriptionStatus.PENDING_EFFECTIVE)))
                .thenReturn(List.of(periodic));

        java.util.function.Supplier<ReceiveBatchBody> base = () -> {
            ReceiveBatchBody b = new ReceiveBatchBody();
            b.setCustomName("Paracetamol");
            b.setCustomConcentration("500mg");
            b.setCustomActiveIngredient("paracetamol");
            b.setDosageForm("viên nén");
            b.setRoute("uống");
            b.setInitialQuantity(new BigDecimal("30"));
            b.setUnit("Viên");
            b.setExpiryDate(LocalDate.of(2027, 12, 1));
            b.setHasPrescription(true);
            b.setDelivererType("FAMILY_MEMBER");
            b.setDelivererName("Con gái");
            return b;
        };
        java.util.List<java.util.function.Consumer<ReceiveBatchBody>> wrong = List.of(
                b -> b.setCustomActiveIngredient("yyy"),
                b -> b.setDosageForm("Siro"),
                b -> b.setRoute("Ngậm"),
                b -> b.setUnit("ml"));
        for (var change : wrong) {
            ReceiveBatchBody req = base.get();
            change.accept(req);
            assertThatThrownBy(() -> svc.receiveBatch(9L, req, 3L))
                    .isInstanceOf(BusinessException.class)
                    .satisfies(e -> {
                        assertThat(((BusinessException) e).status()).isEqualTo(HttpStatus.CONFLICT);
                        assertThat(((BusinessException) e).errorCode()).isEqualTo("BATCH_DIFFERS_FROM_ORDER");
                        assertThat(e.getMessage()).contains("thuốc 2 Paracetamol");
                    });
        }
        verify(batchRepo, never()).save(any(FamilyMedicationBatch.class));

        // Khớp hết (khác hoa thường, khoảng trắng) thì vẫn gắn ngay như cũ
        var res = svc.receiveBatch(9L, base.get(), 3L);
        assertThat(res.getBoundPrescriptionIds()).containsExactly(2L);
    }

    @Test
    void REDESIGN_04_Q512_noInternalPrn_familyGuidancePrnByDoctorOrNurseAutoBindsWaitingBatch() {
        PrescriptionRepository rxRepo = mock(PrescriptionRepository.class);
        PrescriptionIssueRepository issueRepo = mock(PrescriptionIssueRepository.class);
        PrescriptionBasisRepository basisRepo = mock(PrescriptionBasisRepository.class);
        MedicationRepository medRepo = mock(MedicationRepository.class);
        MedicationDoseRepository doseRepo = mock(MedicationDoseRepository.class);
        ResidentMedicationLock lock = mock(ResidentMedicationLock.class);
        HealthAllergyPort allergyPort = mock(HealthAllergyPort.class);
        ParameterApi params = mock(ParameterApi.class);
        PrescribingAuthority authority = mock(PrescribingAuthority.class);
        MedicationAutoResolver resolver = mock(MedicationAutoResolver.class);
        FamilyMedicationBatchRepository batchRepo = mock(FamilyMedicationBatchRepository.class);
        FamilyMedicationPrescriptionRepository linkRepo = mock(FamilyMedicationPrescriptionRepository.class);

        PrescriptionService svc = new PrescriptionService(
                rxRepo,
                issueRepo,
                basisRepo,
                medRepo,
                doseRepo,
                lock,
                new PrescriptionValidator(),
                allergyPort,
                id -> true, // Kể cả đang có phiếu đối chiếu dở vẫn lập được đơn dùng khi cần theo hướng dẫn gia đình
                TIME,
                params,
                authority,
                resolver,
                batchRepo,
                linkRepo);

        Medication med = new Medication("Vitamin C", "250 mg", "Viên", "Uống", "viên", 30, 30, false, Set.of());
        setField(med, "id", 60L);
        med.setAllowInternalPrescribe(true); // thuốc không kê đơn trong danh mục
        when(medRepo.findById(60L)).thenReturn(Optional.of(med));
        when(resolver.resolveOrCreate(null, "Vitamin C", "250 mg", null, "Uống", "viên", "Acid ascorbic", null))
                .thenReturn(med);
        when(resolver.ingredientDisplayMap(med, Set.of())).thenReturn(Map.of("acid ascorbic", "Acid ascorbic"));
        when(rxRepo.save(any(Prescription.class))).thenAnswer(inv -> {
            Prescription p = inv.getArgument(0);
            setField(p, "id", 305L);
            return p;
        });

        FamilyMedicationBatch cabinetBatch = new FamilyMedicationBatch(
                9L,
                60L,
                "Vitamin C",
                "Acid ascorbic",
                "250 mg",
                BigDecimal.TEN,
                "viên",
                LocalDate.of(2027, 6, 1),
                "Nguyên vẹn",
                false,
                null,
                DelivererType.FAMILY_MEMBER,
                null,
                "Con",
                "Con",
                null,
                3L,
                NOW,
                FamilyMedicationBatchStatus.PENDING_RECONCILIATION,
                null,
                NOW);
        setField(cabinetBatch, "id", 91L);
        cabinetBatch.recordIntakeChecks(true, true, true, true);
        // Lô dùng khi cần đang dùng cho đơn khác cùng thuốc (web cho chọn ở "Tủ thuốc khi cần"): gắn thêm vào đơn mới
        FamilyMedicationBatch inUseBatch = new FamilyMedicationBatch(
                9L,
                60L,
                "Vitamin C",
                "Acid ascorbic",
                "250 mg",
                BigDecimal.TEN,
                "viên",
                LocalDate.of(2027, 6, 1),
                "Nguyên vẹn",
                false,
                null,
                DelivererType.FAMILY_MEMBER,
                null,
                "Con",
                "Con",
                null,
                3L,
                NOW,
                FamilyMedicationBatchStatus.IN_USE,
                null,
                NOW);
        setField(inUseBatch, "id", 92L);
        inUseBatch.recordIntakeChecks(true, true, true, true);
        when(batchRepo.findByResidentIdAndStatusIn(
                        9L,
                        List.of(
                                FamilyMedicationBatchStatus.PENDING_RECONCILIATION,
                                FamilyMedicationBatchStatus.HOLD_ONLY,
                                FamilyMedicationBatchStatus.IN_USE)))
                .thenReturn(List.of(cabinetBatch, inUseBatch));

        CreatePrescriptionBody body = new CreatePrescriptionBody();
        body.setCustomMedicationName("Vitamin C");
        body.setCustomConcentration("250 mg");
        body.setCustomUsageUnit("viên");
        body.setCustomActiveIngredient("Acid ascorbic");
        body.setDosage(BigDecimal.ONE);
        body.setRoute("Uống");
        body.setPrescriptionType("PRN");
        body.setMinIntervalMinutes(240);
        body.setMaxDosesPer24h(2);
        body.setStartedAt(NOW);
        body.setEndedAt(LocalDate.of(2026, 12, 15));
        body.setMedicationSource("FAMILY_SENT");
        body.setIndication("Sốt mệt, cần tăng đề kháng");
        PrescriberBody pb = new PrescriberBody();
        pb.setType("INTERNAL");
        body.setPrescriber(pb);

        // Viện không kê đơn (Q-461, Q-512): cả Bác sĩ lẫn Điều dưỡng đều không tạo được đơn nội bộ
        assertThatThrownBy(() -> svc.create(PrescriptionService.target(9L), 9L, body, 4L, false))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", "INTERNAL_PRESCRIBING_DISABLED");
        assertThatThrownBy(() -> svc.create(PrescriptionService.target(9L), 9L, body, 5L, true))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", "INTERNAL_PRESCRIBING_DISABLED");

        // Đơn dùng khi cần theo hướng dẫn gia đình (Bác sĩ hoặc Điều dưỡng ghi) gắn ngay lô đang chờ
        pb.setType("FAMILY");
        pb.setPrescriberName("Con gái");
        pb.setPrescribedAt(LocalDate.of(2026, 12, 6));
        PrescriptionResponse created = svc.create(PrescriptionService.target(9L), 9L, body, 5L, true);
        assertThat(created.id()).isEqualTo(305L);
        assertThat(cabinetBatch.getStatus()).isEqualTo(FamilyMedicationBatchStatus.IN_USE);
        assertThat(inUseBatch.getStatus()).isEqualTo(FamilyMedicationBatchStatus.IN_USE);
        verify(linkRepo, org.mockito.Mockito.times(2)).save(any(FamilyMedicationPrescription.class));
    }

    @Test
    void REDESIGN_05_flowB2_doctorConfirmNewMedAutoCreatesBatchInUse() throws Exception {
        MedicationReconciliationRepository reconRepo = mock(MedicationReconciliationRepository.class);
        ReconciliationItemRepository itemRepo = mock(ReconciliationItemRepository.class);
        PrescriptionRepository rxRepo = mock(PrescriptionRepository.class);
        MedicationDoseRepository doseRepo = mock(MedicationDoseRepository.class);
        PrescriptionService rxSvc = mock(PrescriptionService.class);
        ResidentMedicationLock lock = mock(ResidentMedicationLock.class);
        ReconciliationDeadlines deadlines = mock(ReconciliationDeadlines.class);
        PrescribingAuthority authority = mock(PrescribingAuthority.class);
        ResidentApi residents = mock(ResidentApi.class);
        FamilyMedicationBatchRepository batchRepo = mock(FamilyMedicationBatchRepository.class);
        FamilyMedicationPrescriptionRepository linkRepo = mock(FamilyMedicationPrescriptionRepository.class);
        MedicationRepository medRepo = mock(MedicationRepository.class);

        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
        MedicationReconciliationService svc = new MedicationReconciliationService(
                reconRepo, itemRepo, rxRepo, doseRepo, rxSvc, lock, mapper, TIME, deadlines, authority, residents,
                batchRepo, linkRepo, medRepo);

        MedicationReconciliation ticket =
                new MedicationReconciliation(9L, ReconciliationReason.HOSPITAL_RETURN, null, null, 5L, NOW, NOW);
        setField(ticket, "id", 12L);
        ticket.saveAsDraft();

        CreatePrescriptionBody np = new CreatePrescriptionBody();
        np.setCustomMedicationName("Vitamin C");
        np.setDosage(new BigDecimal("2"));
        np.setRoute("Uống");
        np.setPrescriptionType("PERIODIC");
        FrequencyBody freq = new FrequencyBody();
        freq.setType("TIMED_SLOTS");
        freq.setTimedSlots(List.of("08:00"));
        np.setFrequency(freq);
        np.setStartedAt(NOW);
        np.setEndedAt(LocalDate.of(2026, 12, 31));
        np.setMedicationSource("FAMILY_SENT");
        PrescriberBody pb = new PrescriberBody();
        pb.setType("EXTERNAL");
        pb.setFacilityName("BV Bạch Mai");
        pb.setPrescriberName("BS Hùng");
        pb.setPrescribedAt(LocalDate.of(2026, 12, 5));
        np.setPrescriber(pb);

        ReconciliationItem item = new ReconciliationItem(
                12L,
                1,
                ReconciliationItemSource.DISCHARGE_PRESCRIPTION,
                null,
                null,
                "Vitamin C",
                ReconciliationDecision.ADD_NEW,
                null,
                mapper.writeValueAsString(np),
                5L,
                NOW,
                NOW);
        item.setReceivedQuantity(new BigDecimal("20"));
        item.setReceivedUnit("viên");
        item.setExpiryDate(LocalDate.of(2027, 12, 31));
        item.recordIntakeChecks(true, true, true, true);

        when(reconRepo.findById(12L)).thenReturn(Optional.of(ticket));
        when(reconRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(itemRepo.findByReconciliationIdOrderByItemOrderAsc(12L)).thenReturn(List.of(item));

        PrescriptionResponse createdRx = new PrescriptionResponse(
                401L,
                9L,
                null,
                77L,
                new BigDecimal("2"),
                "viên",
                "Uống",
                "PERIODIC",
                null,
                null,
                null,
                NOW,
                LocalDate.of(2026, 12, 31),
                null,
                "FAMILY_SENT",
                null,
                null,
                "ACTIVE",
                null,
                false,
                null,
                null,
                false,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                0,
                "NORMAL",
                List.of(),
                List.of(),
                false,
                null,
                null,
                null,
                false);
        when(rxSvc.createFromReconciliation(
                        any(), org.mockito.ArgumentMatchers.eq(9L), any(), org.mockito.ArgumentMatchers.eq(5L)))
                .thenReturn(createdRx);

        Medication med = new Medication("Vitamin C", "250 mg", "Viên", "Uống", "viên", 30, 30, false, Set.of());
        setField(med, "id", 77L);
        med.setActiveIngredientText("Acid ascorbic");
        when(medRepo.findById(77L)).thenReturn(Optional.of(med));
        when(batchRepo.save(any(FamilyMedicationBatch.class))).thenAnswer(inv -> {
            FamilyMedicationBatch b = inv.getArgument(0);
            setField(b, "id", 901L);
            return b;
        });

        var res = svc.confirm(12L, 5L, true);
        assertThat(res.getItems().get(0).getCreatedPrescriptionId()).isEqualTo(401L);
        assertThat(res.getItems().get(0).getCreatedBatchId()).isEqualTo(901L);
        verify(linkRepo).save(any(FamilyMedicationPrescription.class));
    }

    @Test
    void REDESIGN_06_duplicateIngredientIssueResolvesHumanNameFromAllergen() {
        MedicationRepository medRepo = mock(MedicationRepository.class);
        AllergenApi allergenApi = mock(AllergenApi.class);
        MedicationAutoResolver resolver = new MedicationAutoResolver(medRepo, allergenApi);

        when(allergenApi.activeAllergens(null))
                .thenReturn(List.of(new AllergenView(9101L, "Amlodipin", AllergenGroup.ACTIVE_INGREDIENT)));

        assertThat(resolver.allergenNamesById()).containsEntry(9101L, "Amlodipin");
    }

    @Test
    void REDESIGN_07_confirmDiscontinuesBeforeCreatingAndEnrichesIssueLineNumber() throws Exception {
        MedicationReconciliationRepository reconRepo = mock(MedicationReconciliationRepository.class);
        ReconciliationItemRepository itemRepo = mock(ReconciliationItemRepository.class);
        PrescriptionRepository rxRepo = mock(PrescriptionRepository.class);
        MedicationDoseRepository doseRepo = mock(MedicationDoseRepository.class);
        PrescriptionService rxSvc = mock(PrescriptionService.class);
        ResidentMedicationLock lock = mock(ResidentMedicationLock.class);
        ReconciliationDeadlines deadlines = mock(ReconciliationDeadlines.class);
        PrescribingAuthority authority = mock(PrescribingAuthority.class);
        ResidentApi residents = mock(ResidentApi.class);
        FamilyMedicationBatchRepository batchRepo = mock(FamilyMedicationBatchRepository.class);
        FamilyMedicationPrescriptionRepository linkRepo = mock(FamilyMedicationPrescriptionRepository.class);
        MedicationRepository medRepo = mock(MedicationRepository.class);
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

        MedicationReconciliationService svc = new MedicationReconciliationService(
                reconRepo, itemRepo, rxRepo, doseRepo, rxSvc, lock, mapper, TIME, deadlines, authority, residents,
                batchRepo, linkRepo, medRepo);

        MedicationReconciliation ticket =
                new MedicationReconciliation(9L, ReconciliationReason.HOSPITAL_RETURN, null, null, 5L, NOW, NOW);
        setField(ticket, "id", 15L);
        ticket.saveAsDraft();

        CreatePrescriptionBody np = new CreatePrescriptionBody();
        np.setCustomMedicationName("Amlodipin");
        np.setDosage(new BigDecimal("1"));
        np.setRoute("Uống");
        np.setPrescriptionType("PERIODIC");
        FrequencyBody freq = new FrequencyBody();
        freq.setType("TIMED_SLOTS");
        freq.setTimedSlots(List.of("08:00"));
        np.setFrequency(freq);
        np.setStartedAt(NOW);
        np.setMedicationSource("FAMILY_SENT");

        // Dòng 1 là ADD_NEW, Dòng 2 là DISCONTINUE -> Pass 1 phải ngừng Dòng 2 trước khi tạo Dòng 1!
        ReconciliationItem addItem = new ReconciliationItem(
                15L,
                1,
                ReconciliationItemSource.DISCHARGE_PRESCRIPTION,
                null,
                null,
                "Amlodipin",
                ReconciliationDecision.ADD_NEW,
                null,
                mapper.writeValueAsString(np),
                5L,
                NOW,
                NOW);
        addItem.recordIntakeChecks(true, true, true, true);
        ReconciliationItem stopItem = new ReconciliationItem(
                15L,
                2,
                ReconciliationItemSource.CURRENT_PRESCRIPTION,
                7L,
                null,
                "Amlodipin cũ",
                ReconciliationDecision.DISCONTINUE,
                "Ngừng đơn cũ",
                null,
                5L,
                NOW,
                NOW);

        Prescription oldRx = mock(Prescription.class);
        when(oldRx.getStatus()).thenReturn(PrescriptionStatus.ACTIVE);

        when(reconRepo.findById(15L)).thenReturn(Optional.of(ticket));
        when(itemRepo.findByReconciliationIdOrderByItemOrderAsc(15L)).thenReturn(List.of(addItem, stopItem));
        when(rxRepo.findById(7L)).thenReturn(Optional.of(oldRx));
        when(doseRepo.findByPrescriptionIdAndStatusIn(any(), any())).thenReturn(List.of());
        when(rxSvc.createFromReconciliation(
                        any(), org.mockito.ArgumentMatchers.eq(9L), any(), org.mockito.ArgumentMatchers.eq(5L)))
                .thenThrow(
                        new BusinessException(
                                org.springframework.http.HttpStatus.CONFLICT,
                                "ISSUES_REQUIRE_CONFIRMATION",
                                "Còn vấn đề",
                                Map.of(
                                        "issues",
                                        List.of(new com.eldercare.backend.medication.internal.prescription.domain
                                                .PrescriptionIssueResponse(
                                                "BR-M07-06",
                                                "DUPLICATE_ACTIVE_INGREDIENT",
                                                "Amlodipin",
                                                9L,
                                                null,
                                                null,
                                                false,
                                                null)))));

        var inOrder = org.mockito.Mockito.inOrder(rxRepo, rxSvc);
        assertThatThrownBy(() -> svc.confirm(15L, 5L, true))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    @SuppressWarnings("unchecked")
                    List<com.eldercare.backend.medication.internal.prescription.domain.PrescriptionIssueResponse>
                            issues = (List<
                                            com.eldercare.backend.medication.internal.prescription.domain
                                                    .PrescriptionIssueResponse>)
                                    be.properties().get("issues");
                    assertThat(issues).hasSize(1);
                    assertThat(issues.get(0).lineNumber()).isEqualTo(1);
                    assertThat(issues.get(0).activeIngredient()).isEqualTo("Amlodipin");
                });
        inOrder.verify(rxRepo).save(oldRx);
        inOrder.verify(rxSvc)
                .createFromReconciliation(
                        any(), org.mockito.ArgumentMatchers.eq(9L), any(), org.mockito.ArgumentMatchers.eq(5L));
    }

    @Test
    void REDESIGN_08_getMedicationRoundIncludesUnmaterializedSlotsInShiftWindow() {
        PrescriptionRepository rxRepo = mock(PrescriptionRepository.class);
        MedicationRepository medRepo = mock(MedicationRepository.class);
        MedicationDoseRepository doseRepo = mock(MedicationDoseRepository.class);
        var doseResultRepo =
                mock(com.eldercare.backend.medication.internal.dose.persistence.DoseResultRepository.class);
        ParameterApi params = mock(ParameterApi.class);
        var windowVal = mock(com.eldercare.backend.administration.parameter.api.dto.ParameterValue.class);
        when(windowVal.asDuration()).thenReturn(java.time.Duration.ofMinutes(30));
        when(params.read(com.eldercare.backend.administration.parameter.api.dto.ParameterCode.CFG_M07_01))
                .thenReturn(windowVal);
        var calculator =
                new com.eldercare.backend.medication.internal.schedule.service.MedicationScheduleCalculator(params);
        var assigneeResolver = mock(com.eldercare.backend.medication.internal.dose.service.DoseAssigneeResolver.class);
        when(assigneeResolver.resolve(any(), any(), any(), any()))
                .thenReturn(
                        new com.eldercare.backend.medication.internal.dose.service.DoseAssigneeResolver.DoseAssignee(
                                11L,
                                false,
                                com.eldercare.backend.medication.internal.dose.domain.DoseAuthorityBasis.ASSIGNED,
                                List.of(11L)));
        var absenceContexts =
                mock(com.eldercare.backend.medication.internal.schedule.service.AbsenceScheduleContexts.class);
        when(absenceContexts.of(any()))
                .thenReturn(com.eldercare.backend.medication.internal.schedule.service.ScheduleContext.empty(9108L));

        var service = new com.eldercare.backend.medication.internal.schedule.service.MedicationScheduleService(
                rxRepo, medRepo, doseRepo, doseResultRepo, calculator, assigneeResolver, absenceContexts);

        // Ca trực 07:00 - 18:00 giờ VN ngày 2026-12-07 (00:00Z - 11:00Z), hiện tại 16:53 VN (09:53Z)
        Instant from = Instant.parse("2026-12-07T00:00:00Z");
        Instant to = Instant.parse("2026-12-07T11:00:00Z");
        Instant current = Instant.parse("2026-12-07T09:53:00Z");

        Prescription activeRx = mock(Prescription.class);
        when(activeRx.getId()).thenReturn(12L);
        when(activeRx.getResidentId()).thenReturn(9108L);
        when(activeRx.getMedicationId()).thenReturn(77L);
        when(activeRx.getDosage()).thenReturn(new BigDecimal("2"));
        when(activeRx.getDosageUnit()).thenReturn("viên");
        when(activeRx.getRoute()).thenReturn("Uống");
        when(activeRx.getMedicationSource()).thenReturn(MedicationSource.FAMILY_SENT);
        when(activeRx.getPrescriptionType()).thenReturn(PrescriptionType.PERIODIC);
        when(activeRx.getFrequencyType())
                .thenReturn(com.eldercare.backend.medication.internal.prescription.domain.FrequencyType.TIMED_SLOTS);
        when(activeRx.getTimedSlots()).thenReturn("[\"08:00\",\"16:30\",\"20:00\"]");
        when(activeRx.getStatus()).thenReturn(PrescriptionStatus.ACTIVE);
        when(activeRx.getStartedAt()).thenReturn(Instant.parse("2026-12-06T17:00:00Z"));

        Medication med = new Medication("Vitamin C", "250 mg", "Viên", "Uống", "viên", 30, 30, false, Set.of());
        setField(med, "id", 77L);
        when(medRepo.findById(77L)).thenReturn(Optional.of(med));
        when(rxRepo.findByStatus(PrescriptionStatus.ACTIVE)).thenReturn(List.of(activeRx));
        when(doseRepo.findByScheduledTimeBetween(from, to)).thenReturn(List.of());

        var round = service.getMedicationRound(null, from, to, current);
        // 08:00 (LATE) và 16:30 (DUE) nằm trong ca 07:00-18:00 dù chưa vật hóa DB; 20:00 ngoài ca nên không có
        assertThat(round).hasSize(2);
        assertThat(round.get(0).status())
                .isEqualTo(com.eldercare.backend.medication.internal.dose.domain.DoseStatus.LATE);
        assertThat(round.get(1).status())
                .isEqualTo(com.eldercare.backend.medication.internal.dose.domain.DoseStatus.DUE);
    }

    @Test
    void REDESIGN_09_flowB2_doctorConfirmNewMedWithoutQuantityStillAutoCreatesBatchInUse() throws Exception {
        NewMedConfirm r = confirmNewMedication(ReconciliationDecision.ADD_NEW, true, true, true, true);
        assertThat(r.response().getItems().get(0).getCreatedBatchId()).isEqualTo(902L);
        assertThat(r.batch()[0].getStatus()).isEqualTo(FamilyMedicationBatchStatus.IN_USE);
        verify(r.linkRepo()).save(any(FamilyMedicationPrescription.class));
    }

    @Test
    void Q_519_donLapKhiXacNhanPhieu_khongBatDauTruocLucXacNhan() throws Exception {
        NewMedConfirm r = confirmNewMedication(ReconciliationDecision.ADD_NEW, true, true, true, true);
        assertThat(r.sentBody()[0].getStartedAt()).isEqualTo(NOW);
    }

    @Test
    void REDESIGN_10_confirmNewFamilyMedWithoutIntakeChecksIsBlocked() {
        assertThatThrownBy(() -> confirmNewMedication(ReconciliationDecision.ADD_NEW, null, null, null, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).errorCode())
                .isEqualTo("INTAKE_CHECKS_REQUIRED");
    }

    @Test
    void REDESIGN_11_confirmNewMedWithFailedIntakeCheckCreatesHoldOnlyBatchNotBound() throws Exception {
        NewMedConfirm r = confirmNewMedication(ReconciliationDecision.ADD_NEW, true, false, true, true);
        assertThat(r.response().getItems().get(0).getCreatedBatchId()).isEqualTo(902L);
        assertThat(r.batch()[0].getStatus()).isEqualTo(FamilyMedicationBatchStatus.HOLD_ONLY);
        assertThat(r.batch()[0].intakeChecksFailed()).isTrue();
        verify(r.linkRepo(), never()).save(any(FamilyMedicationPrescription.class));
    }

    @Test
    void REDESIGN_12_changeDoseRebindsInUseBatchOfOldPrescriptionWithoutNewBatch() throws Exception {
        NewMedConfirm r = confirmNewMedication(ReconciliationDecision.CHANGE_DOSE, null, null, null, null);
        assertThat(r.batch()[0]).isNull();
        org.mockito.ArgumentCaptor<FamilyMedicationPrescription> link =
                org.mockito.ArgumentCaptor.forClass(FamilyMedicationPrescription.class);
        verify(r.linkRepo()).save(link.capture());
        assertThat(link.getValue().getBatchId()).isEqualTo(50L);
        assertThat(link.getValue().getPrescriptionId()).isEqualTo(402L);
    }

    @Test
    void REDESIGN_13_changeDoseInReconciliationLinksReplacementToOldPrescription() throws Exception {
        NewMedConfirm r = confirmNewMedication(ReconciliationDecision.CHANGE_DOSE, null, null, null, null);
        // Đơn cũ ngừng với lý do thay thế, đơn mới nối về đơn cũ: lịch sử liền mạch, PRN đếm số lần theo cả chuỗi
        assertThat(r.oldRx().getStatus()).isEqualTo(PrescriptionStatus.DISCONTINUED);
        assertThat(r.oldRx().getTerminationReason())
                .isEqualTo(com.eldercare.backend.medication.internal.prescription.domain.TerminationReason.REPLACED);
        assertThat(r.sentBody()[0].getReplacesId()).isEqualTo(7L);
    }

    @Test
    void REDESIGN_14_roundSkipsSlotsWhoseWindowClosedBeforePrescriptionExisted() {
        // Đơn tạo lúc 16:00 VN (09:00Z), ngày bắt đầu từ 00:00: liều 08:00 không thành liều Trễ ảo
        var round = roundFor(Instant.parse("2026-12-07T09:00:00Z"));
        assertThat(round).hasSize(1);
        assertThat(round.get(0).status())
                .isEqualTo(com.eldercare.backend.medication.internal.dose.domain.DoseStatus.DUE);
    }

    @Test
    void REDESIGN_15_attachBatchToTicketBeingEditedDoesNotSubmitIt_newTicketIsSubmitted() {
        MedicationReconciliation editing =
                new MedicationReconciliation(9L, ReconciliationReason.HOSPITAL_RETURN, null, null, 5L, NOW, NOW);
        setField(editing, "id", 30L);
        assertThat(attachIntakeBatch(editing).getStatus())
                .isEqualTo(com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationStatus.OPEN);

        assertThat(attachIntakeBatch(null).getStatus())
                .isEqualTo(
                        com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationStatus
                                .PENDING_CONFIRMATION);
    }

    @Test
    void REDESIGN_16_Q513_refillOfActivePeriodicOrderBindsWithoutReconciliation() {
        FamilyMedicationBatchRepository batchRepo = mock(FamilyMedicationBatchRepository.class);
        FamilyMedicationPrescriptionRepository linkRepo = mock(FamilyMedicationPrescriptionRepository.class);
        PrescriptionRepository rxRepo = mock(PrescriptionRepository.class);
        MedicationRepository medRepo = mock(MedicationRepository.class);
        MedicationAutoResolver resolver = mock(MedicationAutoResolver.class);
        PeriodicIntakeReconciliationPort reconPort = mock(PeriodicIntakeReconciliationPort.class);
        FamilyMedicationService svc = new FamilyMedicationService(
                batchRepo,
                linkRepo,
                rxRepo,
                medRepo,
                mock(ResidentMedicationLock.class),
                mock(ApplicationEventPublisher.class),
                TIME,
                resolver,
                reconPort);
        Medication med = new Medication("Amlodipin", "5 mg", "viên", "Uống", "viên", 30, 30, false, Set.of());
        setField(med, "id", 78L);
        when(resolver.resolveOrCreate(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(med);
        when(medRepo.findById(78L)).thenReturn(Optional.of(med));
        when(batchRepo.save(any(FamilyMedicationBatch.class))).thenAnswer(inv -> {
            FamilyMedicationBatch b = inv.getArgument(0);
            if (b.getId() == null) setField(b, "id", 89L);
            return b;
        });
        when(rxRepo.findByResidentIdAndStatusIn(
                        9L, List.of(PrescriptionStatus.ACTIVE, PrescriptionStatus.PENDING_EFFECTIVE)))
                .thenReturn(List.of(periodicRx(301L, PrescriptionStatus.ACTIVE)));

        ReceiveBatchBody refill = new ReceiveBatchBody();
        refill.setCustomName("Amlodipin");
        refill.setCustomConcentration("5 mg");
        refill.setInitialQuantity(new BigDecimal("30"));
        refill.setUnit("viên");
        refill.setExpiryDate(LocalDate.of(2027, 12, 1));
        refill.setHasPrescription(true);
        refill.setDelivererType("FAMILY_MEMBER");
        refill.setDelivererName("Con gái");
        refill.setLabelOk(true);
        refill.setExpiryOk(true);
        refill.setPackagingOk(true);
        refill.setNameOk(true);
        var res = svc.receiveBatch(9L, refill, 3L);
        assertThat(res.getStatus()).isEqualTo("IN_USE");
        assertThat(res.getBoundPrescriptionIds()).containsExactly(301L);
        verify(reconPort, never()).attachReceivedBatchToReconciliation(any(Long.class), any(), any(), any(Long.class));
    }

    @Test
    void REDESIGN_17_Q512_intakeWithPrnOrderCreatesFamilyGuidanceOrderAndBindsBatch() {
        FamilyMedicationBatchRepository batchRepo = mock(FamilyMedicationBatchRepository.class);
        FamilyMedicationPrescriptionRepository linkRepo = mock(FamilyMedicationPrescriptionRepository.class);
        PrescriptionRepository rxRepo = mock(PrescriptionRepository.class);
        MedicationRepository medRepo = mock(MedicationRepository.class);
        MedicationAutoResolver resolver = mock(MedicationAutoResolver.class);
        var prnPort = mock(com.eldercare.backend.medication.internal.family.service.PrnGuidanceOrderPort.class);
        FamilyMedicationService svc = new FamilyMedicationService(
                batchRepo,
                linkRepo,
                rxRepo,
                medRepo,
                mock(ResidentMedicationLock.class),
                mock(ApplicationEventPublisher.class),
                TIME,
                resolver,
                null);
        svc.setPrnGuidanceOrderPort(prnPort);
        Medication med = new Medication("Paracetamol", "500 mg", "viên", "Uống", "viên", 30, 30, false, Set.of());
        setField(med, "id", 10L);
        when(resolver.resolveOrCreate(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(med);
        when(medRepo.findById(10L)).thenReturn(Optional.of(med));
        when(batchRepo.save(any(FamilyMedicationBatch.class))).thenAnswer(inv -> {
            FamilyMedicationBatch b = inv.getArgument(0);
            if (b.getId() == null) setField(b, "id", 90L);
            return b;
        });
        when(rxRepo.findByResidentIdAndStatusIn(any(Long.class), any())).thenReturn(List.of());
        when(prnPort.createFamilyGuidancePrn(org.mockito.ArgumentMatchers.eq(9L), any(), any(Long.class)))
                .thenReturn(501L);

        ReceiveBatchBody req = new ReceiveBatchBody();
        req.setCustomName("Paracetamol");
        req.setCustomConcentration("500 mg");
        req.setInitialQuantity(new BigDecimal("10"));
        req.setUnit("viên");
        req.setExpiryDate(LocalDate.of(2027, 12, 1));
        req.setHasPrescription(false);
        req.setDelivererType("FAMILY_MEMBER");
        req.setDelivererName("Con gái");
        req.setLabelOk(true);
        req.setExpiryOk(true);
        req.setPackagingOk(true);
        req.setNameOk(true);
        CreatePrescriptionBody order = new CreatePrescriptionBody();
        order.setDosage(BigDecimal.ONE);
        order.setMinIntervalMinutes(240);
        order.setMaxDosesPer24h(3);
        order.setIndication("Sốt từ 38.5°C");
        req.setPrnOrder(order);

        var res = svc.receiveBatch(9L, req, 3L);
        org.mockito.ArgumentCaptor<CreatePrescriptionBody> sent =
                org.mockito.ArgumentCaptor.forClass(CreatePrescriptionBody.class);
        verify(prnPort)
                .createFamilyGuidancePrn(
                        org.mockito.ArgumentMatchers.eq(9L), sent.capture(), org.mockito.ArgumentMatchers.eq(3L));
        // Thuốc lấy theo lô; đơn PRN, gia đình gửi, căn cứ là hướng dẫn của người giao (mặc định hôm nay)
        assertThat(sent.getValue().getMedicationId()).isEqualTo(10L);
        assertThat(sent.getValue().getPrescriptionType()).isEqualTo("PRN");
        assertThat(sent.getValue().getMedicationSource()).isEqualTo("FAMILY_SENT");
        assertThat(sent.getValue().getPrescriber().getType()).isEqualTo("FAMILY");
        assertThat(sent.getValue().getPrescriber().getPrescriberName()).isEqualTo("Con gái");
        assertThat(sent.getValue().getPrescriber().getPrescribedAt()).isEqualTo(TIME.today());
        assertThat(res.getStatus()).isEqualTo("IN_USE");
        assertThat(res.getBoundPrescriptionIds()).containsExactly(501L);
    }

    /** Thêm một lô thuốc theo toa vừa tiếp nhận vào phiếu (có sẵn hoặc tạo mới), trả phiếu sau lệnh. */
    private MedicationReconciliation attachIntakeBatch(MedicationReconciliation existing) {
        MedicationReconciliationRepository reconRepo = mock(MedicationReconciliationRepository.class);
        ReconciliationItemRepository itemRepo = mock(ReconciliationItemRepository.class);
        PrescriptionRepository rxRepo = mock(PrescriptionRepository.class);
        ReconciliationDeadlines deadlines = mock(ReconciliationDeadlines.class);
        ResidentApi residents = mock(ResidentApi.class);
        MedicationReconciliationService svc = new MedicationReconciliationService(
                reconRepo,
                itemRepo,
                rxRepo,
                mock(MedicationDoseRepository.class),
                mock(PrescriptionService.class),
                mock(ResidentMedicationLock.class),
                new ObjectMapper().findAndRegisterModules(),
                TIME,
                deadlines,
                mock(PrescribingAuthority.class),
                residents,
                mock(FamilyMedicationBatchRepository.class),
                mock(FamilyMedicationPrescriptionRepository.class),
                mock(MedicationRepository.class));
        MedicationReconciliation[] current = {existing};
        when(reconRepo.findOpenOrPendingByResidentId(9L)).thenReturn(Optional.ofNullable(existing));
        when(reconRepo.save(any())).thenAnswer(inv -> {
            MedicationReconciliation t = inv.getArgument(0);
            if (t.getId() == null) {
                setField(t, "id", 31L);
            }
            current[0] = t;
            return t;
        });
        when(reconRepo.findById(any())).thenAnswer(inv -> Optional.ofNullable(current[0]));
        when(itemRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(rxRepo.findByResidentIdAndStatusIn(any(Long.class), any())).thenReturn(List.of());
        when(deadlines.currentDeadline(9L)).thenReturn(Optional.empty());

        FamilyMedicationBatch batch = mock(FamilyMedicationBatch.class);
        when(batch.getId()).thenReturn(60L);
        when(batch.getCustomName()).thenReturn("Amlodipin");
        ReceiveBatchBody.ReconciliationOrderBody order = new ReceiveBatchBody.ReconciliationOrderBody();
        order.setReason("PROFESSIONAL_REQUEST");
        order.setFacilityName("BV Bạch Mai");
        order.setPrescriberName("BS An");
        order.setPrescribedAt(LocalDate.of(2026, 12, 5));
        svc.attachReceivedBatchToReconciliation(9L, batch, order, 5L);
        return current[0];
    }

    private List<com.eldercare.backend.medication.internal.dose.domain.DoseDetailView> roundFor(Instant createdAt) {
        PrescriptionRepository rxRepo = mock(PrescriptionRepository.class);
        MedicationRepository medRepo = mock(MedicationRepository.class);
        MedicationDoseRepository doseRepo = mock(MedicationDoseRepository.class);
        ParameterApi params = mock(ParameterApi.class);
        var windowVal = mock(com.eldercare.backend.administration.parameter.api.dto.ParameterValue.class);
        when(windowVal.asDuration()).thenReturn(java.time.Duration.ofMinutes(30));
        when(params.read(com.eldercare.backend.administration.parameter.api.dto.ParameterCode.CFG_M07_01))
                .thenReturn(windowVal);
        var assigneeResolver = mock(com.eldercare.backend.medication.internal.dose.service.DoseAssigneeResolver.class);
        when(assigneeResolver.resolve(any(), any(), any(), any()))
                .thenReturn(
                        new com.eldercare.backend.medication.internal.dose.service.DoseAssigneeResolver.DoseAssignee(
                                11L,
                                false,
                                com.eldercare.backend.medication.internal.dose.domain.DoseAuthorityBasis.ASSIGNED,
                                List.of(11L)));
        var absenceContexts =
                mock(com.eldercare.backend.medication.internal.schedule.service.AbsenceScheduleContexts.class);
        when(absenceContexts.of(any()))
                .thenReturn(com.eldercare.backend.medication.internal.schedule.service.ScheduleContext.empty(9108L));
        var service = new com.eldercare.backend.medication.internal.schedule.service.MedicationScheduleService(
                rxRepo,
                medRepo,
                doseRepo,
                mock(com.eldercare.backend.medication.internal.dose.persistence.DoseResultRepository.class),
                new com.eldercare.backend.medication.internal.schedule.service.MedicationScheduleCalculator(params),
                assigneeResolver,
                absenceContexts);
        Instant from = Instant.parse("2026-12-07T00:00:00Z");
        Instant to = Instant.parse("2026-12-07T11:00:00Z");
        Prescription activeRx = mock(Prescription.class);
        when(activeRx.getId()).thenReturn(12L);
        when(activeRx.getResidentId()).thenReturn(9108L);
        when(activeRx.getMedicationId()).thenReturn(77L);
        when(activeRx.getDosage()).thenReturn(new BigDecimal("2"));
        when(activeRx.getDosageUnit()).thenReturn("viên");
        when(activeRx.getRoute()).thenReturn("Uống");
        when(activeRx.getMedicationSource()).thenReturn(MedicationSource.FAMILY_SENT);
        when(activeRx.getPrescriptionType()).thenReturn(PrescriptionType.PERIODIC);
        when(activeRx.getFrequencyType())
                .thenReturn(com.eldercare.backend.medication.internal.prescription.domain.FrequencyType.TIMED_SLOTS);
        when(activeRx.getTimedSlots()).thenReturn("[\"08:00\",\"16:30\",\"20:00\"]");
        when(activeRx.getStatus()).thenReturn(PrescriptionStatus.ACTIVE);
        when(activeRx.getStartedAt()).thenReturn(Instant.parse("2026-12-06T17:00:00Z"));
        when(activeRx.getCreatedAt()).thenReturn(createdAt);
        Medication med = new Medication("Vitamin C", "250 mg", "Viên", "Uống", "viên", 30, 30, false, Set.of());
        setField(med, "id", 77L);
        when(medRepo.findById(77L)).thenReturn(Optional.of(med));
        when(rxRepo.findByStatus(PrescriptionStatus.ACTIVE)).thenReturn(List.of(activeRx));
        when(doseRepo.findByScheduledTimeBetween(from, to)).thenReturn(List.of());
        return service.getMedicationRound(null, from, to, Instant.parse("2026-12-07T09:53:00Z"));
    }

    private static Prescription periodicRx(long id, PrescriptionStatus status) {
        Prescription rx = new Prescription(
                9L,
                78L,
                BigDecimal.ONE,
                "viên",
                "Uống",
                PrescriptionType.PERIODIC,
                null,
                "[\"08:00\"]",
                null,
                null,
                null,
                null,
                null,
                NOW,
                null,
                MedicationSource.FAMILY_SENT,
                PrescriberType.EXTERNAL,
                "BV Bạch Mai",
                "BS An",
                null,
                LocalDate.of(2026, 12, 5),
                null,
                null,
                status,
                false,
                null,
                null,
                1L,
                NOW,
                Set.of(),
                NOW);
        setField(rx, "id", id);
        return rx;
    }

    private record NewMedConfirm(
            com.eldercare.backend.medication.internal.reconciliation.domain.ReconciliationResponse response,
            FamilyMedicationBatch[] batch,
            FamilyMedicationPrescriptionRepository linkRepo,
            Prescription oldRx,
            CreatePrescriptionBody[] sentBody) {}

    /**
     * Bác sĩ xác nhận phiếu có một dòng tạo đơn BACALONA (thuốc gia đình gửi, không nhập số lượng). Thay đổi liều: dòng
     * của đơn cũ #7 đang gắn lô #50 Được sử dụng.
     */
    private NewMedConfirm confirmNewMedication(
            ReconciliationDecision decision, Boolean labelOk, Boolean expiryOk, Boolean packagingOk, Boolean nameOk)
            throws Exception {
        MedicationReconciliationRepository reconRepo = mock(MedicationReconciliationRepository.class);
        ReconciliationItemRepository itemRepo = mock(ReconciliationItemRepository.class);
        PrescriptionRepository rxRepo = mock(PrescriptionRepository.class);
        MedicationDoseRepository doseRepo = mock(MedicationDoseRepository.class);
        PrescriptionService rxSvc = mock(PrescriptionService.class);
        ResidentMedicationLock lock = mock(ResidentMedicationLock.class);
        ReconciliationDeadlines deadlines = mock(ReconciliationDeadlines.class);
        PrescribingAuthority authority = mock(PrescribingAuthority.class);
        ResidentApi residents = mock(ResidentApi.class);
        FamilyMedicationBatchRepository batchRepo = mock(FamilyMedicationBatchRepository.class);
        FamilyMedicationPrescriptionRepository linkRepo = mock(FamilyMedicationPrescriptionRepository.class);
        MedicationRepository medRepo = mock(MedicationRepository.class);

        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
        MedicationReconciliationService svc = new MedicationReconciliationService(
                reconRepo, itemRepo, rxRepo, doseRepo, rxSvc, lock, mapper, TIME, deadlines, authority, residents,
                batchRepo, linkRepo, medRepo);

        MedicationReconciliation ticket =
                new MedicationReconciliation(9L, ReconciliationReason.HOSPITAL_RETURN, null, null, 5L, NOW, NOW);
        setField(ticket, "id", 16L);
        ticket.saveAsDraft();

        CreatePrescriptionBody np = new CreatePrescriptionBody();
        np.setCustomMedicationName("BACALONA");
        np.setDosage(new BigDecimal("1"));
        np.setRoute("Uống");
        np.setPrescriptionType("PERIODIC");
        FrequencyBody freq = new FrequencyBody();
        freq.setType("TIMED_SLOTS");
        freq.setTimedSlots(List.of("08:00", "20:00"));
        np.setFrequency(freq);
        np.setStartedAt(NOW.minus(java.time.Duration.ofDays(1)));
        np.setMedicationSource("FAMILY_SENT");

        // Không nhập receivedQuantity / expiryDate trên dòng đối chiếu
        ReconciliationItem item = new ReconciliationItem(
                16L,
                1,
                decision == ReconciliationDecision.CHANGE_DOSE
                        ? ReconciliationItemSource.CURRENT_PRESCRIPTION
                        : ReconciliationItemSource.DISCHARGE_PRESCRIPTION,
                decision == ReconciliationDecision.CHANGE_DOSE ? 7L : null,
                null,
                "BACALONA",
                decision,
                null,
                mapper.writeValueAsString(np),
                5L,
                NOW,
                NOW);
        item.recordIntakeChecks(labelOk, expiryOk, packagingOk, nameOk);
        FamilyMedicationBatch oldBatch = mock(FamilyMedicationBatch.class);
        when(oldBatch.getId()).thenReturn(50L);
        when(oldBatch.getStatus()).thenReturn(FamilyMedicationBatchStatus.IN_USE);
        when(batchRepo.findById(50L)).thenReturn(Optional.of(oldBatch));
        when(linkRepo.findByPrescriptionIdAndBoundToIsNull(7L))
                .thenReturn(List.of(new FamilyMedicationPrescription(50L, 7L, NOW)));
        CreatePrescriptionBody[] sentBody = new CreatePrescriptionBody[1];
        Prescription oldRx = periodicRx(7L, PrescriptionStatus.ACTIVE);
        Prescription newRx = periodicRx(402L, PrescriptionStatus.ACTIVE);
        when(rxRepo.findById(7L)).thenReturn(Optional.of(oldRx));
        when(rxRepo.findById(402L)).thenReturn(Optional.of(newRx));
        when(doseRepo.findByPrescriptionIdAndStatusIn(any(), any())).thenReturn(List.of());

        when(reconRepo.findById(16L)).thenReturn(Optional.of(ticket));
        when(reconRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(itemRepo.findByReconciliationIdOrderByItemOrderAsc(16L)).thenReturn(List.of(item));

        PrescriptionResponse createdRx = new PrescriptionResponse(
                402L,
                9L,
                null,
                78L,
                new BigDecimal("1"),
                "viên",
                "Uống",
                "PERIODIC",
                null,
                null,
                null,
                NOW,
                null,
                null,
                "FAMILY_SENT",
                null,
                null,
                "ACTIVE",
                null,
                false,
                null,
                null,
                false,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                0,
                "NORMAL",
                List.of(),
                List.of(),
                false,
                null,
                null,
                null,
                false);
        when(rxSvc.createFromReconciliation(
                        any(), org.mockito.ArgumentMatchers.eq(9L), any(), org.mockito.ArgumentMatchers.eq(5L)))
                .thenAnswer(inv -> {
                    sentBody[0] = inv.getArgument(2);
                    return createdRx;
                });

        Medication med = new Medication("BACALONA", "5 mg", "Viên", "Uống", "viên", 30, 30, false, Set.of());
        setField(med, "id", 78L);
        when(medRepo.findById(78L)).thenReturn(Optional.of(med));
        FamilyMedicationBatch[] saved = new FamilyMedicationBatch[1];
        when(batchRepo.save(any(FamilyMedicationBatch.class))).thenAnswer(inv -> {
            FamilyMedicationBatch b = inv.getArgument(0);
            setField(b, "id", 902L);
            saved[0] = b;
            return b;
        });

        return new NewMedConfirm(svc.confirm(16L, 5L, true), saved, linkRepo, oldRx, sentBody);
    }
}
