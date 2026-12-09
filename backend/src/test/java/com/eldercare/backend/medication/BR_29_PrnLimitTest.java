package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.api.dto.MedicationSource;
import com.eldercare.backend.medication.internal.dose.domain.PrnAdministration;
import com.eldercare.backend.medication.internal.dose.domain.RecordPrnBody;
import com.eldercare.backend.medication.internal.dose.persistence.PrnAdministrationRepository;
import com.eldercare.backend.medication.internal.dose.service.DoseAssigneeResolver;
import com.eldercare.backend.medication.internal.dose.service.PrnMedicationService;
import com.eldercare.backend.medication.internal.family.service.FamilyMedicationService;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberType;
import com.eldercare.backend.medication.internal.prescription.domain.Prescription;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionStatus;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriptionType;
import com.eldercare.backend.medication.internal.prescription.persistence.PrescriptionRepository;
import com.eldercare.backend.medication.internal.reconciliation.persistence.ResidentMedicationLock;
import com.eldercare.backend.roombedallocation.api.ResidentLocationApi;
import com.eldercare.backend.roombedallocation.api.dto.LocationView;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

/**
 * T044: Test đơn vị cho User Story 6 (Phase 8):
 * Thuốc khi cần (PRN) có giới hạn khoảng cách và số lần trong 24 giờ trượt.
 * (FR-024, FR-025, FR-025a, BR-M07-04)
 */
class BR_29_PrnLimitTest {

    private PrnAdministrationRepository prnRepo;
    private PrescriptionRepository prescriptionRepo;
    private ResidentMedicationLock residentMedicationLock;

    private PrnMedicationService prnService;

    @BeforeEach
    void setUp() {
        prnRepo = mock(PrnAdministrationRepository.class);
        prescriptionRepo = mock(PrescriptionRepository.class);
        residentMedicationLock = mock(ResidentMedicationLock.class);

        prnService = new PrnMedicationService(
                prnRepo,
                prescriptionRepo,
                residentMedicationLock,
                new BusinessTime(Clock.systemUTC()),
                mock(FamilyMedicationService.class),
                mock(ApplicationEventPublisher.class),
                mock(ResidentLocationApi.class));
    }

    private void setId(Object entity, Long id) {
        try {
            Field idField = entity.getClass().getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(entity, id);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private Prescription createPrnPrescription(
            Long id, Long residentId, Integer minIntervalMinutes, Integer maxDosesPer24h) {
        Prescription p = new Prescription(
                residentId,
                50L,
                new BigDecimal("500.0"), // 500mg
                "mg",
                "Oral",
                PrescriptionType.PRN,
                null,
                null,
                null,
                null,
                null,
                minIntervalMinutes, // ví dụ: 240 phút (4 giờ)
                maxDosesPer24h, // ví dụ: 4 lần/24h
                Instant.parse("2026-10-20T00:00:00Z"),
                LocalDate.of(2026, 11, 20),
                MedicationSource.FACILITY,
                PrescriberType.INTERNAL,
                null,
                null,
                101L,
                null,
                null,
                "Uống khi đau đầu hoặc sốt >= 38.5 độ C",
                PrescriptionStatus.ACTIVE,
                false,
                null,
                null,
                1L,
                Instant.parse("2026-10-20T00:00:00Z"),
                Set.of(101L),
                Instant.now());
        setId(p, id);
        return p;
    }

    private PrnAdministration createAdminRecord(Long id, Long prescriptionId, Instant time, BigDecimal dosage) {
        PrnAdministration a = new PrnAdministration(
                prescriptionId,
                100L,
                time,
                dosage,
                "mg",
                "Sốt cao 38.8 độ C",
                1L,
                null,
                false,
                null,
                null,
                null,
                false,
                Instant.now());
        setId(a, id);
        return a;
    }

    @Test
    @DisplayName("T044: Ghi PRN thiếu lý do -> 422 INVALID_VALUE (FR-024)")
    void testRecordPrn_MissingReason_Throws422() {
        Prescription p = createPrnPrescription(301L, 100L, 240, 4);
        when(prescriptionRepo.findById(301L)).thenReturn(Optional.of(p));

        RecordPrnBody body = new RecordPrnBody();
        body.setDosage(new BigDecimal("500.0"));
        body.setReason(""); // Rỗng

        assertThatThrownBy(() -> prnService.recordPrn(301L, body, 1L))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> {
                    BusinessException be = (BusinessException) e;
                    assertThat(be.status()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
                    assertThat(be.errorCode()).isEqualTo("INVALID_VALUE");
                });
    }

    @Test
    @DisplayName("T044: Ghi PRN vượt quá liều tối đa một lần trong đơn -> 422 VUOT_LIEU_DON (FR-024)")
    void testRecordPrn_DosageExceedsSingleDoseLimit_Throws422() {
        Prescription p = createPrnPrescription(301L, 100L, 240, 4); // Liều đơn là 500mg
        when(prescriptionRepo.findById(301L)).thenReturn(Optional.of(p));

        RecordPrnBody body = new RecordPrnBody();
        body.setDosage(new BigDecimal("1000.0")); // Dùng 1000mg
        body.setReason("Đau đầu nhiều");

        assertThatThrownBy(() -> prnService.recordPrn(301L, body, 1L))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> {
                    BusinessException be = (BusinessException) e;
                    assertThat(be.status()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
                    assertThat(be.errorCode()).isEqualTo("EXCEEDS_PRESCRIBED_DOSE");
                });
    }

    @Test
    void BR_M07_04_recordPrn_requiresAssignedNurse_alsoWhenOfflineOrReported() {
        Prescription p = createPrnPrescription(301L, 100L, 240, 4);
        when(prescriptionRepo.findById(301L)).thenReturn(Optional.of(p));
        ResidentLocationApi locations = mock(ResidentLocationApi.class);
        when(locations.at(eq(100L), any()))
                .thenReturn(Optional.of(new LocationView(null, null, 9L, "Tầng 9", 19L, "Phòng 19", 29L, "G29")));
        DoseAssigneeResolver resolver = mock(DoseAssigneeResolver.class);
        Instant now = Instant.parse("2026-10-29T02:00:00Z");
        PrnMedicationService guarded = new PrnMedicationService(
                prnRepo,
                prescriptionRepo,
                residentMedicationLock,
                new BusinessTime(Clock.fixed(now, java.time.ZoneOffset.UTC)),
                mock(FamilyMedicationService.class),
                mock(ApplicationEventPublisher.class),
                locations,
                resolver);
        when(prnRepo.save(any(PrnAdministration.class))).thenAnswer(inv -> {
            PrnAdministration saved = inv.getArgument(0);
            setId(saved, 81L);
            return saved;
        });
        doThrow(new BusinessException(HttpStatus.FORBIDDEN, "NURSE_NOT_ASSIGNED", "Chưa được phân công"))
                .when(resolver)
                .requireAuthorizedNurse(100L, 9L, 88L, now);

        RecordPrnBody online = new RecordPrnBody();
        online.setDosage(new BigDecimal("500.0"));
        online.setReason("Sốt 38.6");
        online.setAdministeredAt(now);

        assertThatThrownBy(() -> guarded.recordPrn(301L, online, 88L))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> {
                    BusinessException be = (BusinessException) e;
                    assertThat(be.status()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(be.errorCode()).isEqualTo("NURSE_NOT_ASSIGNED");
                });

        // BF-07 B1: bản ghi sau mất kết nối và bản ghi theo báo lại cũng phải do Điều dưỡng được phân công (kiểm theo
        // giờ dùng)
        RecordPrnBody offline = new RecordPrnBody();
        offline.setDosage(new BigDecimal("500.0"));
        offline.setReason("Sốt 38.6");
        offline.setAdministeredAt(now);
        offline.setRecordedAfterDisconnect(true);
        assertThatThrownBy(() -> guarded.recordPrn(301L, offline, 88L))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).errorCode()).isEqualTo("NURSE_NOT_ASSIGNED"));

        RecordPrnBody reported = new RecordPrnBody();
        reported.setDosage(new BigDecimal("500.0"));
        reported.setReason("Đau");
        reported.setAdministeredAt(now);
        reported.setReportedBy("Bác sĩ ngoài");
        assertThatThrownBy(() -> guarded.recordPrn(301L, reported, 88L))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).errorCode()).isEqualTo("NURSE_NOT_ASSIGNED"));

        verify(resolver, times(3)).requireAuthorizedNurse(100L, 9L, 88L, now);
    }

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
    void Q514_prnMeasurementsOptional_savesGivenOnesAndAlertsOnAdverseReaction() {
        Prescription p = createPrnPrescription(301L, 100L, 240, 4);
        p.changePreDoseMeasurements("[\"NHIET_DO\"]");
        when(prescriptionRepo.findById(301L)).thenReturn(Optional.of(p));
        when(prnRepo.findInWindow(any(), any())).thenReturn(java.util.List.of());
        when(prnRepo.save(any(PrnAdministration.class))).thenAnswer(inv -> {
            PrnAdministration a = inv.getArgument(0);
            setId(a, 9001L);
            return a;
        });
        ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
        PrnMedicationService svc = new PrnMedicationService(
                prnRepo,
                prescriptionRepo,
                residentMedicationLock,
                new BusinessTime(Clock.systemUTC()),
                mock(FamilyMedicationService.class),
                events,
                mock(ResidentLocationApi.class));

        RecordPrnBody body = new RecordPrnBody();
        body.setDosage(new BigDecimal("500.0"));
        body.setReason("Sốt");
        // Q-514: không đo chỉ số đơn ghi vẫn lưu được lần dùng
        assertThat(svc.recordPrn(301L, body, 1L).getMeasurements()).isEmpty();

        body.setMeasurements(java.util.List.of(
                new com.eldercare.backend.medication.api.dto.DoseMeasurement("NHIET_DO", new BigDecimal("38.9"))));
        body.setAdverseReaction("Nổi mẩn");
        var res = svc.recordPrn(301L, body, 1L);
        assertThat(res.getMeasurements()).extracting(m -> m.code()).containsExactly("NHIET_DO");
        org.mockito.ArgumentCaptor<Object> evt = org.mockito.ArgumentCaptor.forClass(Object.class);
        verify(events, org.mockito.Mockito.atLeastOnce()).publishEvent(evt.capture());
        assertThat(evt.getAllValues())
                .anySatisfy(e -> assertThat(e)
                        .isInstanceOf(com.eldercare.backend.medication.api.events.MedicationAlertRequestedEvent.class));
    }

    @Test
    void Q512_historyTellsWhenNoUsableFamilyBatch() {
        Prescription p = createPrnPrescription(301L, 100L, 240, 4);
        setField(p, "medicationSource", MedicationSource.FAMILY_SENT);
        when(prescriptionRepo.findById(301L)).thenReturn(Optional.of(p));
        when(prnRepo.findByPrescriptionIdInOrderByAdministeredAtDesc(any())).thenReturn(java.util.List.of());
        FamilyMedicationService family = mock(FamilyMedicationService.class);
        when(family.hasUsableBatch(100L, 301L)).thenReturn(false);
        PrnMedicationService svc = new PrnMedicationService(
                prnRepo,
                prescriptionRepo,
                residentMedicationLock,
                new BusinessTime(Clock.systemUTC()),
                family,
                mock(ApplicationEventPublisher.class),
                mock(ResidentLocationApi.class));
        assertThat(svc.getPrnHistory(301L).isMedicationAvailable()).isFalse();
    }

    @Test
    void Q514_outsideGuidanceWithoutDoctorIsSavedAndAlertsOnDutyDoctor_withDoctorNotifiesThatDoctor() {
        Prescription p = createPrnPrescription(301L, 100L, 240, 4);
        p.changePreDoseMeasurements("[\"BODY_TEMPERATURE\"]");
        p.assignClinicalMetadata(false, "[{\"metric\":\"BODY_TEMPERATURE\",\"minValue\":38.5}]", null);
        when(prescriptionRepo.findById(301L)).thenReturn(Optional.of(p));
        when(prnRepo.findInWindow(any(), any())).thenReturn(java.util.List.of());
        when(prnRepo.save(any(PrnAdministration.class))).thenAnswer(inv -> {
            PrnAdministration a = inv.getArgument(0);
            setId(a, 9002L);
            return a;
        });
        ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
        var accounts = mock(com.eldercare.backend.administration.account.api.AccountApi.class);
        when(accounts.hasRole(77L, com.eldercare.backend.common.Role.DOCTOR)).thenReturn(true);
        when(accounts.byId(77L))
                .thenReturn(Optional.of(new com.eldercare.backend.administration.account.api.dto.AccountView(
                        77L, null, null, Set.of(com.eldercare.backend.common.Role.DOCTOR), 707L)));
        PrnMedicationService svc = new PrnMedicationService(
                prnRepo,
                prescriptionRepo,
                residentMedicationLock,
                new BusinessTime(Clock.systemUTC()),
                mock(FamilyMedicationService.class),
                events,
                mock(ResidentLocationApi.class));
        svc.setAccounts(accounts);

        RecordPrnBody body = new RecordPrnBody();
        body.setDosage(new BigDecimal("500.0"));
        body.setReason("Đau đầu");
        // 37.8 dưới ngưỡng 38.5 của đơn, chưa ghi Bác sĩ đồng ý: vẫn lưu, báo Bác sĩ trực xem lại (Q-514)
        body.setMeasurements(java.util.List.of(new com.eldercare.backend.medication.api.dto.DoseMeasurement(
                "BODY_TEMPERATURE", new BigDecimal("37.8"))));
        var withoutDoctor = svc.recordPrn(301L, body, 1L);
        assertThat(withoutDoctor.getAgreedDoctorId()).isNull();
        assertThat(withoutDoctor.getDoctorAgreementReason()).isEqualTo("CONDITION_NOT_MET");
        org.mockito.ArgumentCaptor<Object> first = org.mockito.ArgumentCaptor.forClass(Object.class);
        verify(events, org.mockito.Mockito.atLeastOnce()).publishEvent(first.capture());
        assertThat(first.getAllValues())
                .anySatisfy(e -> assertThat(e)
                        .isInstanceOf(com.eldercare.backend.medication.api.events.PrnOutsideGuidance.class));
        org.mockito.Mockito.clearInvocations(events);

        body.setAgreedDoctorId(77L);
        var res = svc.recordPrn(301L, body, 1L);
        assertThat(res.getAgreedDoctorId()).isEqualTo(77L);
        assertThat(res.getDoctorAgreementReason()).isEqualTo("CONDITION_NOT_MET");
        org.mockito.ArgumentCaptor<Object> evt = org.mockito.ArgumentCaptor.forClass(Object.class);
        verify(events, org.mockito.Mockito.atLeastOnce()).publishEvent(evt.capture());
        assertThat(evt.getAllValues())
                .anySatisfy(e -> assertThat(e)
                        .isInstanceOf(com.eldercare.backend.medication.api.events.PrnDoctorAgreementRecorded.class))
                .anySatisfy(e -> assertThat(e)
                        .isInstanceOf(com.eldercare.backend.medication.api.events.PrnAdministeredForFamily.class))
                .noneSatisfy(e -> assertThat(e)
                        .isInstanceOf(com.eldercare.backend.medication.api.events.PrnOutsideGuidance.class));

        // Đơn có dấu Cần Bác sĩ đồng ý: người được chọn phải là Bác sĩ
        p.changeRequiresDoctorAgreement(true);
        body.setMeasurements(java.util.List.of(new com.eldercare.backend.medication.api.dto.DoseMeasurement(
                "BODY_TEMPERATURE", new BigDecimal("39.0"))));
        body.setAgreedDoctorId(55L);
        assertThatThrownBy(() -> svc.recordPrn(301L, body, 1L)).isInstanceOf(BusinessException.class);
    }
}
