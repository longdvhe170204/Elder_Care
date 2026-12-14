package com.eldercare.backend.admission.internal.change.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent;
import com.eldercare.backend.resident.api.dto.CareLevel;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Q-530 (FR-042, D chốt 2026-12-14 theo kiểm thử BF-08): phụ lục đổi loại lưu trú thay dòng phí cố định trong cùng lần áp
 * dụng: nội trú sang bán trú bỏ phí lưu trú, thêm phí buổi bán trú theo kỳ; bán trú sang nội trú bỏ phí buổi, thêm phí lưu
 * trú của loại phòng giường mới. Dịch vụ chăm sóc giữ nguyên.
 */
class Q_530_AddendumFixedFeeTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Map<Long, String> TYPES = Map.of(
            10L, "CARE", 31L, "RESIDENCY_FEE", 32L, "RESIDENCY_FEE", 39L, "DAY_CARE_SESSION", 41L, "DAY_CARE_SESSION");

    /** Phòng 20 giá tháng là 31, phòng 30 giá tháng là 32; bán trú giá tháng 39, giá buổi 41; giường 7 thuộc phòng 30. */
    private static final AddendumContent.Pricing PRICING = new AddendumContent.Pricing() {
        @Override
        public Optional<Long> careServiceOf(CareLevel level) {
            return Optional.of(10L);
        }

        @Override
        public Optional<BigDecimal> unitPrice(long serviceId) {
            return Optional.of(BigDecimal.valueOf(serviceId * 1000));
        }

        @Override
        public boolean isCareService(long serviceId) {
            return serviceId == 10;
        }

        @Override
        public Optional<Long> roomTypeOfBed(long bedId) {
            return bedId == 7 ? Optional.of(30L) : Optional.empty();
        }

        @Override
        public Optional<String> serviceType(long serviceId) {
            return Optional.ofNullable(TYPES.get(serviceId));
        }

        @Override
        public Optional<Long> fixedFeeServiceOf(String residenceType, Long roomTypeId, String billingPeriod) {
            if ("DAY_CARE".equals(residenceType)) {
                return Optional.of("SESSION".equals(billingPeriod) ? 41L : 39L);
            }
            if (roomTypeId == null) return Optional.empty();
            return Optional.of(roomTypeId == 30 ? 32L : 31L);
        }
    };

    private static ResidencyChangeContent change(String json) {
        return ResidencyChangeContent.parse(JSON.readTree(json));
    }

    private static List<Long> ids(JsonNode services) {
        List<Long> ids = new ArrayList<>();
        services.forEach(s -> ids.add(s.get("serviceId").asLong()));
        return ids;
    }

    @Test
    void residentialToDayCare_dropsResidencyFee_addsMonthlyDayCareFee_keepsCare() {
        JsonNode base = JSON.readTree("""
                {"residenceType": "LONG_TERM_RESIDENTIAL", "roomTypeId": 20, "bedId": 5,
                 "residencyFeeBillingPeriod": "MONTH", "arrivalSchedule": [],
                 "services": [{"serviceId": 10, "inPackage": true, "quantity": 1, "recordedUnitPrice": 3000000},
                              {"serviceId": 31, "inPackage": true, "quantity": 1, "recordedUnitPrice": 4000000}]}""");
        var built = AddendumContent.build(base, change("""
                        {"contractId": 1, "changeTypes": ["RESIDENCE_TYPE"],
                         "newValue": {"residenceType": "DAY_CARE",
                          "arrivalSchedule": [{"dayOfWeek": 1, "arrivalTime": "07:30", "departureTime": "16:30"}]}}"""), PRICING);

        assertThat(ids(built.content().get("services"))).containsExactly(10L, 39L);
        assertThat(built.content().get("roomTypeId").isNull()).isTrue();
        assertThat(ids(built.before().get("services"))).containsExactly(31L);
        assertThat(ids(built.after().get("services"))).containsExactly(39L);
        JsonNode added = built.content().get("services").get(1);
        assertThat(added.get("inPackage").asBoolean()).isFalse();
        assertThat(added.get("recordedUnitPrice").asLong()).isEqualTo(39000);
    }

    @Test
    void dayCareToResidential_dropsDayCareFee_addsResidencyFeeOfTheNewBedRoomType() {
        JsonNode base = JSON.readTree("""
                {"residenceType": "DAY_CARE", "roomTypeId": null, "bedId": null, "residencyFeeBillingPeriod": "MONTH",
                 "arrivalSchedule": [{"dayOfWeek": 1, "arrivalTime": "07:30", "departureTime": "16:30"}],
                 "services": [{"serviceId": 10, "inPackage": false, "quantity": 1},
                              {"serviceId": 39, "inPackage": false, "quantity": 1}]}""");
        var built = AddendumContent.build(base, change("""
                        {"contractId": 1, "changeTypes": ["RESIDENCE_TYPE"],
                         "newValue": {"residenceType": "LONG_TERM_RESIDENTIAL", "newBedId": 7}}"""), PRICING);

        assertThat(ids(built.content().get("services"))).containsExactly(10L, 32L);
        assertThat(built.content().get("roomTypeId").asLong()).isEqualTo(30);
        assertThat(ids(built.before().get("services"))).containsExactly(39L);
        assertThat(ids(built.after().get("services"))).containsExactly(32L);
    }

    @Test
    void sameFixedFeeAlready_noServiceChange() {
        JsonNode base = JSON.readTree("""
                {"residenceType": "LONG_TERM_RESIDENTIAL", "roomTypeId": 20, "bedId": 5,
                 "residencyFeeBillingPeriod": "MONTH", "arrivalSchedule": [],
                 "services": [{"serviceId": 31, "inPackage": false, "quantity": 1}]}""");
        var built = AddendumContent.build(base, change("""
                        {"contractId": 1, "changeTypes": ["RESIDENCE_TYPE"],
                         "newValue": {"residenceType": "SHORT_TERM_RESIDENTIAL", "endDate": "2027-03-31"}}"""), PRICING);

        assertThat(ids(built.content().get("services"))).containsExactly(31L);
        assertThat(built.before().has("services")).isFalse();
    }
}
