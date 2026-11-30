package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.medication.internal.catalog.domain.Medication;
import com.eldercare.backend.medication.internal.catalog.persistence.MedicationRepository;
import com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody;
import com.eldercare.backend.medication.internal.prescription.domain.FrequencyBody;
import com.eldercare.backend.medication.internal.prescription.domain.PrescriberBody;
import com.eldercare.backend.medication.internal.prescription.service.AllergyItemView;
import com.eldercare.backend.medication.internal.prescription.service.HealthAllergyPort;
import com.eldercare.backend.medication.internal.prescription.service.PrescriptionService;
import com.eldercare.backend.medication.internal.reconciliation.service.ReconciliationCheckPort;
import com.eldercare.backend.support.TestUsers;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Kiểm thử tích hợp BR-M07-05: Quyền kê đơn và điều kiện tính hợp lệ của đơn thuốc.
 */
class BR_25_PrescriberAuthorityIT extends M07IntegrationTestBase {

    @Autowired
    private PrescriptionService prescriptionService;

    @Autowired
    private MedicationRepository medicationRepository;

    private Long residentId = TestUsers.nextId();
    private Long medId;

    @BeforeEach
    void setUp() {
        jdbc.update(
                "INSERT INTO resident_module_state (resident_id, module, data, version, updated_at)"
                        + " VALUES (?, 'M07', JSON_OBJECT(), 0, UTC_TIMESTAMP(6))"
                        + " ON DUPLICATE KEY UPDATE version = version",
                residentId);

        // Mỗi test một thuốc mới có hoạt chất 101 (Penicillin của bản giả dị ứng)
        Medication med = new Medication(
                "Amoxicillin 500mg " + TestUsers.nextId(),
                "500mg",
                "Capsule",
                "Uống",
                "Viên",
                30,
                30,
                false,
                Set.of(101L));
        medId = medicationRepository.save(med).getId();
    }

    @TestConfiguration
    static class FakePortConfig {
        @Bean
        @Primary
        HealthAllergyPort healthAllergyPort() {
            return new HealthAllergyPort() {
                @Override
                public List<AllergyItemView> getActiveAllergies(long residentId) {
                    // Dị ứng chọn từ danh mục: kiểm tự động, chặn khi chưa xác nhận (FR-007)
                    return List.of(AllergyItemView.fromCatalog(101L, 101L, "Penicillin", "NANG"));
                }

                @Override
                public void markAllergyChecked(long allergyId, String module) {}
            };
        }

        @Bean
        @Primary
        ReconciliationCheckPort reconciliationCheckPort() {
            return resId -> false;
        }
    }

    @Test
    @DisplayName("FR-005, Q-461: viện không kê đơn nội bộ, kể cả Bác sĩ (409 INTERNAL_PRESCRIBING_DISABLED)")
    void internal_prescribing_is_disabled() {
        user.set(new TestUsers(jdbc, time)
                .staff(com.eldercare.backend.common.Role.DOCTOR)
                .user());
        CreatePrescriptionBody body = new CreatePrescriptionBody();
        body.setMedicationId(medId);
        body.setDosage(new BigDecimal("1.0"));
        body.setRoute("Uống");
        body.setPrescriptionType("REGULAR");
        body.setMedicationSource("FAMILY_SENT");
        body.setStartedAt(Instant.now());
        body.setEndedAt(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(7));
        body.setIndication("Nhiễm khuẩn");
        FrequencyBody freq = new FrequencyBody();
        freq.setType("TIMED_SLOTS");
        freq.setTimedSlots(List.of("08:00"));
        body.setFrequency(freq);
        PrescriberBody prescriber = new PrescriberBody();
        prescriber.setType("INTERNAL");
        body.setPrescriber(prescriber);

        assertThatThrownBy(() ->
                        prescriptionService.create(PrescriptionService.target(residentId), residentId, body, 1L, true))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex ->
                        assertThat(((BusinessException) ex).errorCode()).isEqualTo("INTERNAL_PRESCRIBING_DISABLED"));
    }

    @Test
    @DisplayName("FR-005, Q-461: viện không cấp thuốc, nguồn viện cung cấp bị chặn (409 FACILITY_SUPPLY_DISABLED)")
    void facility_supply_is_disabled() {
        CreatePrescriptionBody body = new CreatePrescriptionBody();
        body.setMedicationId(medId);
        body.setDosage(new BigDecimal("1.0"));
        body.setRoute("Uống");
        body.setPrescriptionType("REGULAR");
        body.setMedicationSource("FACILITY");
        body.setStartedAt(Instant.now());
        body.setEndedAt(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(7));
        FrequencyBody freq = new FrequencyBody();
        freq.setType("TIMED_SLOTS");
        freq.setTimedSlots(List.of("08:00"));
        body.setFrequency(freq);
        PrescriberBody prescriber = new PrescriberBody();
        prescriber.setType("EXTERNAL");
        prescriber.setFacilityName("Bệnh viện A");
        prescriber.setPrescriberName("BS. B");
        prescriber.setPrescribedAt(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")));
        body.setPrescriber(prescriber);

        assertThatThrownBy(() ->
                        prescriptionService.create(PrescriptionService.target(residentId), residentId, body, 1L, false))
                .isInstanceOf(BusinessException.class)
                .satisfies(
                        ex -> assertThat(((BusinessException) ex).errorCode()).isEqualTo("FACILITY_SUPPLY_DISABLED"));
    }

    @Test
    @DisplayName("BF-07 bước 1, Q-461: toa bên ngoài ngoài phiếu đối chiếu bị chặn 409 EXTERNAL_VIA_RECONCILIATION")
    void external_prescription_outside_ticket_is_blocked() {
        CreatePrescriptionBody body = new CreatePrescriptionBody();
        body.setMedicationId(medId);
        body.setDosage(new BigDecimal("1.0"));
        body.setRoute("Uống");
        body.setPrescriptionType("REGULAR");
        body.setMedicationSource("FAMILY_SENT");
        body.setStartedAt(Instant.now());
        body.setEndedAt(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(7));
        FrequencyBody freq = new FrequencyBody();
        freq.setType("TIMED_SLOTS");
        freq.setTimedSlots(List.of("08:00"));
        body.setFrequency(freq);
        PrescriberBody prescriber = new PrescriberBody();
        prescriber.setType("EXTERNAL");
        prescriber.setFacilityName("Bệnh viện A");
        prescriber.setPrescriberName("BS. B");
        prescriber.setPrescribedAt(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")));
        body.setPrescriber(prescriber);

        assertThatThrownBy(() ->
                        prescriptionService.create(PrescriptionService.target(residentId), residentId, body, 1L, true))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.status()).isEqualTo(org.springframework.http.HttpStatus.CONFLICT);
                    assertThat(be.errorCode()).isEqualTo("EXTERNAL_VIA_RECONCILIATION");
                });
    }

    @Test
    @DisplayName("FR-006, Q-461: hướng dẫn của gia đình chỉ áp cho thuốc dùng khi cần (PRN)")
    void family_guidance_requires_prn() {
        CreatePrescriptionBody body = new CreatePrescriptionBody();
        body.setMedicationId(medId);
        body.setDosage(new BigDecimal("1.0"));
        body.setRoute("Uống");
        body.setPrescriptionType("REGULAR");
        body.setMedicationSource("FAMILY_SENT");
        body.setStartedAt(Instant.now());
        body.setEndedAt(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(7));
        body.setIndication("Sốt");
        PrescriberBody prescriber = new PrescriberBody();
        prescriber.setType("FAMILY");
        prescriber.setPrescriberName("Người nhà A");
        prescriber.setPrescribedAt(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")));
        body.setPrescriber(prescriber);

        assertThatThrownBy(() ->
                        prescriptionService.create(PrescriptionService.target(residentId), residentId, body, 1L, false))
                .isInstanceOf(com.eldercare.backend.common.error.ConditionNotMetException.class);
    }

    @Test
    @DisplayName(
            "FR-007, BR-M07-06: Phát hiện xung đột dị ứng mà chưa xác nhận lý do thì bị chặn với 409 CAN_XAC_NHAN_VAN_DE")
    void allergy_conflict_without_confirmation_throws_409() {
        CreatePrescriptionBody body = new CreatePrescriptionBody();
        body.setMedicationId(medId); // chứa hoạt chất 101L Penicillin, xung đột với dị ứng
        body.setDosage(new BigDecimal("1.0"));
        body.setRoute("Uống");
        body.setPrescriptionType("REGULAR");
        body.setMedicationSource("FAMILY_SENT");
        body.setStartedAt(Instant.now());
        body.setEndedAt(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(7));
        body.setIndication("Nhiễm khuẩn");

        FrequencyBody freq = new FrequencyBody();
        freq.setType("TIMED_SLOTS");
        freq.setTimedSlots(List.of("08:00"));
        body.setFrequency(freq);

        PrescriberBody prescriber = new PrescriberBody();
        prescriber.setType("EXTERNAL");
        prescriber.setFacilityName("Bệnh viện A");
        prescriber.setPrescriberName("BS. B");
        prescriber.setPrescribedAt(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")));
        prescriber.setPrescriberId(1L);
        body.setPrescriber(prescriber);

        assertThatThrownBy(() -> prescriptionService.createFromReconciliation(
                        PrescriptionService.target(residentId), residentId, body, 1L))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.errorCode()).isEqualTo("ISSUES_REQUIRE_CONFIRMATION");
                    assertThat(be.properties()).containsKey("issues");
                });
    }
}
