package com.eldercare.backend.admission.internal.change.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.admission.api.UnitPriceApi;
import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.api.dto.ContractStatus;
import com.eldercare.backend.admission.api.dto.ServiceView;
import com.eldercare.backend.admission.api.dto.UnitPriceView;
import com.eldercare.backend.admission.internal.change.domain.ChangeType;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent.ArrivalChange;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent.ServiceChange;
import com.eldercare.backend.admission.internal.change.persistence.AddendumStore;
import com.eldercare.backend.admission.internal.contract.domain.Contract;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent;
import com.eldercare.backend.admission.internal.contract.domain.ServiceKind;
import com.eldercare.backend.admission.internal.contract.persistence.ContractStore;
import com.eldercare.backend.admission.internal.contract.service.DayCareCapacityCheck;
import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import com.eldercare.backend.roombedallocation.api.BedAllocationCommandApi;
import com.eldercare.backend.roombedallocation.api.LocationStructureApi;
import com.eldercare.backend.roombedallocation.api.dto.RoomTypeRef;
import com.eldercare.backend.roombedallocation.api.spi.ResidencyType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Nhánh của {@link ResidencyChangeRules}: điều kiện từng loại thay đổi, giá trị trước và ảnh hưởng chi phí. */
class ResidencyChangeRulesBranchTest {

    private static final LocalDate EFFECTIVE = LocalDate.of(2026, 12, 10);
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private ContractStore contracts;
    private AddendumStore addenda;
    private UnitPriceApi prices;
    private ResidentApi residents;
    private DayCareCapacityCheck capacity;
    private BedAllocationCommandApi beds;
    private LocationStructureApi structure;
    private ResidencyChangeRules rules;

    @BeforeEach
    void setUp() {
        contracts = mock(ContractStore.class);
        addenda = mock(AddendumStore.class);
        prices = mock(UnitPriceApi.class);
        residents = mock(ResidentApi.class);
        capacity = mock(DayCareCapacityCheck.class);
        beds = mock(BedAllocationCommandApi.class);
        structure = mock(LocationStructureApi.class);
        rules = new ResidencyChangeRules(
                contracts, addenda, prices, residents, capacity, provider(beds), provider(structure));
    }

    private static JsonNode json(String text) {
        return JSON.readTree(text);
    }

    private static JsonNode base() {
        return json("{\"residenceType\":\"LONG_TERM_RESIDENTIAL\",\"careLevel\":\"BASIC\",\"roomTypeId\":3,"
                + "\"residencyFeeBillingPeriod\":\"MONTH\",\"services\":["
                + "{\"serviceId\":5,\"inPackage\":false,\"recordedUnitPrice\":1000},"
                + "{\"serviceId\":6,\"inPackage\":true,\"recordedUnitPrice\":500},"
                + "{\"serviceId\":7,\"inPackage\":false,\"recordedUnitPrice\":2000}]}");
    }

    private static JsonNode dayCareBase() {
        return json("{\"residenceType\":\"DAY_CARE\",\"careLevel\":\"BASIC\",\"services\":[]}");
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

    private static ResidencyChangeContent change(
            Set<ChangeType> types,
            ResidenceType residence,
            CareLevel care,
            List<ServiceChange> services,
            LocalDate end,
            Long bed,
            List<ArrivalChange> arrival) {
        return new ResidencyChangeContent(
                1, types, residence, null, care, services, end, bed, arrival, null, null, null);
    }

    private static Set<ChangeType> types(ChangeType... t) {
        return EnumSet.copyOf(List.of(t));
    }

    private List<UnmetCondition> check(JsonNode base, ResidencyChangeContent change, Long requestId) {
        return rules.check(contract(ContractStatus.ACTIVE), base, change, EFFECTIVE, requestId);
    }

    private static List<String> codes(List<UnmetCondition> unmet) {
        return unmet.stream().map(UnmetCondition::code).toList();
    }

    @Test
    void FR_043_dayCareRequiresBasicAfterChanges() {
        var upgrade = change(types(ChangeType.CARE_LEVEL), null, CareLevel.SPECIAL, List.of(), null, null, List.of());
        assertThat(codes(check(dayCareBase(), upgrade, null))).contains("DAY_CARE_BASIC_ONLY");
        var switchType = change(
                types(ChangeType.RESIDENCE_TYPE), ResidenceType.DAY_CARE, null, List.of(), null, null, List.of());
        var regular = json(base().toString().replace("BASIC", "REGULAR"));
        assertThat(codes(check(regular, switchType, null))).contains("DAY_CARE_BASIC_ONLY");
        assertThat(codes(check(base(), switchType, null))).doesNotContain("DAY_CARE_BASIC_ONLY");
    }

    private static ServiceView service(long id) {
        return new ServiceView(id, null, "dv", "lần", BillingPeriod.MONTH, true, null);
    }

    private void price(long serviceId, String value) {
        when(prices.unitPriceAt(anyLong(), any(), anyBoolean())).thenAnswer(i -> {
            long id = i.getArgument(0);
            return id == serviceId
                    ? Optional.of(new UnitPriceView(id, 1, new BigDecimal(value), EFFECTIVE, null))
                    : Optional.empty();
        });
    }

    // --- điều kiện chung --------------------------------------------------------------------------------------

    @Test
    void check_inactiveContractShortCircuits() {
        List<UnmetCondition> unmet = rules.check(
                contract(ContractStatus.ENDED),
                base(),
                change(types(ChangeType.CARE_LEVEL), null, CareLevel.SPECIAL, List.of(), null, null, List.of()),
                EFFECTIVE,
                null);
        assertThat(codes(unmet)).containsExactly("CONTRACT_NOT_ACTIVE");
    }

    @Test
    void check_finalStatusAndEarlyEffectiveDateAreReported() {
        when(residents.isFinalStatus(20L)).thenReturn(true);
        ResidencyChangeContent c =
                change(types(ChangeType.ARRIVAL_SCHEDULE), null, null, List.of(), null, null, List.of());
        List<UnmetCondition> unmet =
                rules.check(contract(ContractStatus.ACTIVE), base(), c, LocalDate.of(2025, 1, 1), null);
        assertThat(codes(unmet)).contains("RESIDENT_IN_FINAL_STATUS", "EFFECTIVE_DATE_BEFORE_CONTRACT_START");
    }

    @Test
    void check_pendingConflictsAreOnlyCheckedWhenARequestIsGiven() {
        when(addenda.pendingConflicts(20L, types(ChangeType.DURATION), 9L)).thenReturn(Set.of(ChangeType.DURATION));
        ResidencyChangeContent c =
                change(types(ChangeType.DURATION), null, null, List.of(), LocalDate.of(2027, 1, 1), null, List.of());
        assertThat(codes(check(base(), c, 9L))).contains("DUPLICATE_PENDING_ATTRIBUTE");
        assertThat(codes(check(base(), c, null))).doesNotContain("DUPLICATE_PENDING_ATTRIBUTE");
    }

    // --- loại lưu trú -----------------------------------------------------------------------------------------

    @Test
    void residenceType_unchangedIsReported() {
        ResidencyChangeContent c = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.LONG_TERM_RESIDENTIAL,
                null,
                List.of(),
                null,
                null,
                List.of());
        assertThat(codes(check(base(), c, 1L))).containsExactly("RESIDENCE_TYPE_UNCHANGED");
    }

    @Test
    void residenceType_shortTermNeedsAnEndDateAndChecksTheDuration() {
        ResidencyChangeContent noEnd = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.SHORT_TERM_RESIDENTIAL,
                null,
                List.of(),
                null,
                null,
                List.of());
        assertThat(codes(check(base(), noEnd, 1L))).containsExactly("END_DATE_REQUIRED");

        ResidencyChangeContent withEnd = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.SHORT_TERM_RESIDENTIAL,
                null,
                List.of(),
                LocalDate.of(2026, 12, 20),
                null,
                List.of());
        assertThat(check(base(), withEnd, 1L)).isEmpty();
        when(contracts.overlapsActive(anyLong(), anyLong(), any(), any())).thenReturn(true);
        assertThat(codes(check(base(), withEnd, 1L))).containsExactly("CONTRACT_OVERLAP");

        ResidencyChangeContent earlyEnd = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.SHORT_TERM_RESIDENTIAL,
                null,
                List.of(),
                LocalDate.of(2026, 12, 1),
                null,
                List.of());
        assertThat(codes(check(base(), earlyEnd, 1L))).containsExactly("END_DATE_BEFORE_EFFECTIVE");
    }

    @Test
    void residenceType_toDayCareNeedsAScheduleAndChecksCapacity() {
        ResidencyChangeContent noSchedule = change(
                types(ChangeType.RESIDENCE_TYPE), ResidenceType.DAY_CARE, null, List.of(), null, null, List.of());
        when(capacity.violations(any(), any(), any())).thenReturn(List.of(new UnmetCondition("FULL", "đầy")));
        assertThat(codes(check(base(), noSchedule, 1L))).containsExactly("ARRIVAL_SCHEDULE_REQUIRED", "FULL");
    }

    @Test
    void residenceType_fromDayCareNeedsABedAndChecksTheFirstAllocation() {
        ResidencyChangeContent noBed = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.LONG_TERM_RESIDENTIAL,
                null,
                List.of(),
                null,
                null,
                List.of());
        assertThat(codes(check(dayCareBase(), noBed, 1L))).containsExactly("BED_REQUIRED");

        ResidencyChangeContent withBed = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.SHORT_TERM_RESIDENTIAL,
                null,
                List.of(),
                LocalDate.of(2026, 12, 20),
                4L,
                List.of());
        when(beds.checkFirstAllocationReservation(anyLong(), anyLong(), any(), any(), any()))
                .thenReturn(List.of(new UnmetCondition("BED_TAKEN", "x")));
        assertThat(codes(check(dayCareBase(), withBed, 1L))).containsExactly("BED_TAKEN");
        verify(beds)
                .checkFirstAllocationReservation(
                        20L,
                        4L,
                        EFFECTIVE,
                        LocalDate.of(2026, 12, 21)
                                .atStartOfDay(com.eldercare.backend.common.time.BusinessTime.ZONE)
                                .toInstant(),
                        ResidencyType.SHORT_TERM);
    }

    @Test
    void residenceType_applyingUsesTheScheduledTransferCheck() {
        ResidencyChangeContent withBed = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.LONG_TERM_RESIDENTIAL,
                null,
                List.of(),
                null,
                4L,
                List.of());
        when(beds.checkScheduledTransfer(77L)).thenReturn(List.of(new UnmetCondition("SCHEDULE", "x")));
        List<UnmetCondition> unmet =
                rules.checkApply(contract(ContractStatus.ACTIVE), dayCareBase(), withBed, EFFECTIVE, 77L);
        assertThat(codes(unmet)).containsExactly("SCHEDULE");
    }

    // --- mức chăm sóc -----------------------------------------------------------------------------------------

    @Test
    void careLevel_unchangedMissingServiceAndMissingPrice() {
        ResidencyChangeContent same =
                change(types(ChangeType.CARE_LEVEL), null, CareLevel.BASIC, List.of(), null, null, List.of());
        assertThat(codes(check(base(), same, 1L))).containsExactly("CARE_LEVEL_UNCHANGED");

        ResidencyChangeContent special =
                change(types(ChangeType.CARE_LEVEL), null, CareLevel.SPECIAL, List.of(), null, null, List.of());
        assertThat(codes(check(base(), special, 1L))).containsExactly("CARE_SERVICE_MISSING");

        when(prices.careServiceOf(CareLevel.SPECIAL)).thenReturn(Optional.of(service(50)));
        assertThat(codes(check(base(), special, 1L))).containsExactly("SERVICE_PRICE_MISSING");

        price(50, "3000");
        assertThat(check(base(), special, 1L)).isEmpty();
    }

    // --- dịch vụ ----------------------------------------------------------------------------------------------

    private static ServiceChange add(long id, Long custom) {
        return new ServiceChange(id, ServiceChange.Action.ADD, false, 1, custom);
    }

    private static ServiceChange remove(long id) {
        return new ServiceChange(id, ServiceChange.Action.REMOVE, false, 1, null);
    }

    private List<UnmetCondition> services(ServiceChange... lines) {
        return check(base(), change(types(ChangeType.SERVICE), null, null, List.of(lines), null, null, List.of()), 1L);
    }

    @Test
    void services_removeRules() {
        assertThat(codes(services(remove(99)))).containsExactly("SERVICE_NOT_IN_CONTRACT");
        when(contracts.serviceKind(5L)).thenReturn(Optional.of(new ServiceKind("CARE", null, null, null, true)));
        assertThat(codes(services(remove(5)))).containsExactly("CARE_SERVICE_NOT_ALLOWED");
        when(contracts.serviceKind(5L))
                .thenReturn(Optional.of(new ServiceKind("RESIDENCY_FEE", null, null, null, true)));
        assertThat(codes(services(remove(5)))).containsExactly("RESIDENCY_FEE_NOT_ALLOWED");
        // Q-566: phí bán trú cũng không bớt được
        when(contracts.serviceKind(5L))
                .thenReturn(Optional.of(new ServiceKind("DAY_CARE_SESSION", null, null, null, true)));
        assertThat(codes(services(remove(5)))).containsExactly("DAY_CARE_FEE_NOT_ALLOWED");
        when(contracts.serviceKind(5L)).thenReturn(Optional.of(new ServiceKind("EXTRA", null, null, null, true)));
        assertThat(services(remove(5))).isEmpty();
        when(contracts.serviceKind(5L)).thenReturn(Optional.empty());
        assertThat(services(remove(5))).isEmpty();
    }

    @Test
    void services_addRules() {
        assertThat(codes(services(add(40, null)))).containsExactly("SERVICE_NOT_FOUND", "SERVICE_PRICE_MISSING");
        when(contracts.serviceKind(40L)).thenReturn(Optional.of(new ServiceKind("EXTRA", null, null, null, false)));
        assertThat(codes(services(add(40, 100L)))).containsExactly("SERVICE_NOT_EFFECTIVE");
        when(contracts.serviceKind(5L)).thenReturn(Optional.of(new ServiceKind("EXTRA", null, null, null, true)));
        assertThat(codes(services(add(5, 100L)))).containsExactly("SERVICE_ALREADY_IN_CONTRACT");
        when(contracts.serviceKind(41L)).thenReturn(Optional.of(new ServiceKind("EXTRA", null, null, null, true)));
        price(41, "10");
        assertThat(services(add(41, null))).isEmpty();
        assertThat(services(add(41, 5L))).isEmpty();
    }

    // --- thời hạn, giường, lịch đến ---------------------------------------------------------------------------

    @Test
    void duration_endBeforeEffectiveOrContractStart() {
        ResidencyChangeContent early =
                change(types(ChangeType.DURATION), null, null, List.of(), LocalDate.of(2026, 12, 1), null, List.of());
        assertThat(codes(check(base(), early, 1L))).containsExactly("END_DATE_BEFORE_EFFECTIVE");
        ResidencyChangeContent beforeStart =
                change(types(ChangeType.DURATION), null, null, List.of(), LocalDate.of(2025, 12, 1), null, List.of());
        assertThat(codes(check(base(), beforeStart, 1L))).contains("END_DATE_BEFORE_EFFECTIVE");
        ResidencyChangeContent fine =
                change(types(ChangeType.DURATION), null, null, List.of(), LocalDate.of(2027, 1, 1), null, List.of());
        assertThat(check(base(), fine, 1L)).isEmpty();
        // Kiểm thử BF-08 2026-12-20: trùng ngày kết thúc hiện hành
        JsonNode withEnd = json("{\"residenceType\":\"LONG_TERM_RESIDENTIAL\",\"careLevel\":\"BASIC\","
                + "\"endDate\":\"2027-01-01\",\"services\":[]}");
        assertThat(codes(check(withEnd, fine, 1L))).containsExactly("END_DATE_UNCHANGED");
    }

    @Test
    void bed_dayCareHasNoBedAndMissingBedIsUnavailable() {
        ResidencyChangeContent noBed = change(types(ChangeType.BED), null, null, List.of(), null, null, List.of());
        assertThat(codes(check(base(), noBed, 1L))).containsExactly("BED_ALLOCATION_CHECK_UNAVAILABLE");
        assertThat(codes(check(dayCareBase(), noBed, 1L))).contains("NOT_INPATIENT");
    }

    @Test
    void bed_scheduledReservationAndApplyChecks() {
        ResidencyChangeContent withBed = change(types(ChangeType.BED), null, null, List.of(), null, 4L, List.of());
        when(beds.checkScheduledReservation(20L, 4L, EFFECTIVE, null))
                .thenReturn(List.of(new UnmetCondition("TAKEN", "x")));
        assertThat(codes(check(base(), withBed, 1L))).containsExactly("TAKEN");
        when(beds.checkScheduledTransfer(77L)).thenReturn(List.of());
        assertThat(rules.checkApply(contract(ContractStatus.ACTIVE), base(), withBed, EFFECTIVE, 77L))
                .isEmpty();
        // áp dụng nhưng chưa có giường mới thì vẫn kiểm theo lịch
        ResidencyChangeContent noBed = change(types(ChangeType.BED), null, null, List.of(), null, null, List.of());
        assertThat(codes(rules.checkApply(contract(ContractStatus.ACTIVE), base(), noBed, EFFECTIVE, 77L)))
                .containsExactly("BED_ALLOCATION_CHECK_UNAVAILABLE");
    }

    @Test
    void bed_afterUrgentTransferAndFirstBedAreNotRechecked() {
        JsonNode reference = json("{\"type\":\"BED_TRANSFER_ORDER\",\"id\":8}");
        ResidencyChangeContent urgent = new ResidencyChangeContent(
                1, types(ChangeType.BED), null, null, null, List.of(), null, 4L, List.of(), null, null, reference);
        assertThat(check(base(), urgent, 1L)).isEmpty();

        ResidencyChangeContent first = change(
                types(ChangeType.RESIDENCE_TYPE, ChangeType.BED),
                ResidenceType.LONG_TERM_RESIDENTIAL,
                null,
                List.of(),
                null,
                4L,
                List.of());
        assertThat(check(dayCareBase(), first, 1L)).isEmpty();
    }

    @Test
    void arrivalSchedule_onlyForDayCare() {
        ResidencyChangeContent c = change(
                types(ChangeType.ARRIVAL_SCHEDULE),
                null,
                null,
                List.of(),
                null,
                null,
                List.of(new ArrivalChange(1, null, LocalTime.of(8, 0), LocalTime.of(16, 0))));
        assertThat(codes(check(base(), c, 1L))).containsExactly("NOT_DAY_CARE");
        when(capacity.violations(any(), any(), any())).thenReturn(List.of(new UnmetCondition("FULL", "đầy")));
        assertThat(codes(check(dayCareBase(), c, 1L))).containsExactly("FULL");
    }

    // --- giá trị trước ----------------------------------------------------------------------------------------

    @Test
    void previousValue_copiesOnlyTheAttributesBeingChanged() {
        JsonNode full = json(
                "{\"residenceType\":\"DAY_CARE\",\"endDate\":null,\"bedId\":1,\"arrivalSchedule\":[],"
                        + "\"careLevel\":\"BASIC\",\"services\":[],\"roomTypeId\":3,\"noDepositRequired\":true,\"depositAmount\":0}");
        ResidencyChangeContent all = new ResidencyChangeContent(
                1,
                EnumSet.allOf(ChangeType.class),
                ResidenceType.DAY_CARE,
                null,
                CareLevel.BASIC,
                List.of(),
                null,
                null,
                List.of(),
                true,
                5L,
                null);
        assertThat(rules.previousValue(full, all).propertyNames())
                .contains("residenceType", "careLevel", "services", "bedId", "roomTypeId", "noDepositRequired");
        ResidencyChangeContent careOnly =
                change(types(ChangeType.CARE_LEVEL), null, CareLevel.SPECIAL, List.of(), null, null, List.of());
        assertThat(rules.previousValue(full, careOnly).propertyNames()).containsExactly("careLevel");
        ResidencyChangeContent duration =
                change(types(ChangeType.DURATION), null, null, List.of(), LocalDate.of(2027, 1, 1), null, List.of());
        assertThat(rules.previousValue(base(), duration).size()).isZero();
    }

    // --- ảnh hưởng chi phí ------------------------------------------------------------------------------------

    @Test
    void costImpact_careLevelUsesTheCurrentCareLinePriceAndTheNewServicePrice() {
        when(contracts.serviceKind(5L)).thenReturn(Optional.of(new ServiceKind("CARE", null, null, null, true)));
        when(prices.careServiceOf(CareLevel.SPECIAL)).thenReturn(Optional.of(service(50)));
        price(50, "3000");
        ResidencyChangeContent c =
                change(types(ChangeType.CARE_LEVEL), null, CareLevel.SPECIAL, List.of(), null, null, List.of());
        JsonNode item = rules.costImpact(base(), c, EFFECTIVE).get(0);
        assertThat(item.get("item").asString()).isEqualTo("CARE_SERVICE");
        assertThat(item.get("previousUnitPrice").asInt()).isEqualTo(1000);
        assertThat(item.get("newUnitPrice").asInt()).isEqualTo(3000);

        when(prices.careServiceOf(CareLevel.SPECIAL)).thenReturn(Optional.empty());
        JsonNode none = rules.costImpact(base(), c, EFFECTIVE).get(0);
        assertThat(none.get("newUnitPrice").asInt()).isZero();
    }

    @Test
    void costImpact_serviceLines() {
        price(41, "10.5");
        ResidencyChangeContent c = change(
                types(ChangeType.SERVICE),
                null,
                null,
                List.of(add(6, null), add(8, 700L), add(41, null), add(42, null), remove(5), remove(6)),
                null,
                null,
                List.of());
        JsonNode items = rules.costImpact(base(), c, EFFECTIVE);
        assertThat(items).hasSize(6);
        assertThat(items.get(0).get("newUnitPrice").asInt()).isZero();
        assertThat(items.get(1).get("newUnitPrice").asInt()).isEqualTo(700);
        assertThat(items.get(2).get("newUnitPrice").decimalValue()).isEqualByComparingTo("10.5");
        assertThat(items.get(3).get("newUnitPrice").asInt()).isZero();
        assertThat(items.get(4).get("previousUnitPrice").asInt()).isEqualTo(1000);
        assertThat(items.get(5).get("previousUnitPrice").asInt()).isZero();
    }

    @Test
    void costImpact_removingAFixedFeeKeepsItsPriceEvenWhenMarkedInPackage() {
        // Q-464 (8): phí lưu trú, buổi bán trú, phí chăm sóc, phụ phí chăm sóc luôn thu; dấu thuộc gói không làm bằng 0
        when(contracts.serviceKind(6L))
                .thenReturn(Optional.of(new ServiceKind("RESIDENCY_FEE", null, null, null, true)));
        ResidencyChangeContent c =
                change(types(ChangeType.SERVICE), null, null, List.of(remove(6)), null, null, List.of());
        JsonNode item = rules.costImpact(base(), c, EFFECTIVE).get(0);
        assertThat(item.get("previousUnitPrice").asInt()).isEqualTo(500);
        assertThat(item.get("newUnitPrice").asInt()).isZero();
    }

    @Test
    void costImpact_bedUsesTheResidencyFeeOfTheRoomType() {
        when(structure.roomTypeOfBed(4L)).thenReturn(Optional.of(new RoomTypeRef(8, "Đôi")));
        when(prices.residencyFeeServiceOf(8L, BillingPeriod.MONTH)).thenReturn(Optional.of(service(60)));
        when(prices.residencyFeeServiceOf(3L, BillingPeriod.MONTH)).thenReturn(Optional.empty());
        price(60, "9000");
        ResidencyChangeContent c = change(types(ChangeType.BED), null, null, List.of(), null, 4L, List.of());
        JsonNode item = rules.costImpact(base(), c, EFFECTIVE).get(0);
        assertThat(item.get("item").asString()).isEqualTo("RESIDENCY_FEE");
        assertThat(item.get("previousUnitPrice").asInt()).isZero();
        assertThat(item.get("newUnitPrice").asInt()).isEqualTo(9000);

        // đổi kỳ tính phí, hợp đồng cũ chưa có loại phòng, giường không có loại phòng
        ResidencyChangeContent period = new ResidencyChangeContent(
                1,
                types(ChangeType.BED),
                null,
                BillingPeriod.DAY,
                null,
                List.of(),
                null,
                4L,
                List.of(),
                null,
                null,
                null);
        JsonNode noRoomType = json("{\"residenceType\":\"DAY_CARE\",\"services\":[]}");
        when(structure.roomTypeOfBed(4L)).thenReturn(Optional.empty());
        JsonNode item2 = rules.costImpact(noRoomType, period, EFFECTIVE).get(0);
        assertThat(item2.get("previousUnitPrice").asInt()).isZero();
        assertThat(item2.get("newUnitPrice").asInt()).isZero();
    }

    @Test
    void costImpact_noChangeTypesGiveNoItems() {
        ResidencyChangeContent c =
                change(types(ChangeType.DURATION), null, null, List.of(), LocalDate.of(2027, 1, 1), null, List.of());
        assertThat(rules.costImpact(base(), c, EFFECTIVE)).isEmpty();
    }

    // --- hàm tĩnh ---------------------------------------------------------------------------------------------

    @Test
    void firstBedExpectedEnd_onlyForShortTermWithAnEndDate() {
        ResidencyChangeContent shortTerm = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.SHORT_TERM_RESIDENTIAL,
                null,
                List.of(),
                LocalDate.of(2026, 12, 20),
                null,
                List.of());
        assertThat(ResidencyChangeRules.firstBedExpectedEnd(shortTerm)).isNotNull();
        ResidencyChangeContent noEnd = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.SHORT_TERM_RESIDENTIAL,
                null,
                List.of(),
                null,
                null,
                List.of());
        assertThat(ResidencyChangeRules.firstBedExpectedEnd(noEnd)).isNull();
        ResidencyChangeContent longTerm = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.LONG_TERM_RESIDENTIAL,
                null,
                List.of(),
                LocalDate.of(2026, 12, 20),
                null,
                List.of());
        assertThat(ResidencyChangeRules.firstBedExpectedEnd(longTerm)).isNull();
    }

    @Test
    void residencyType_mapsShortAndLongTerm() {
        assertThat(ResidencyChangeRules.residencyType(ResidenceType.SHORT_TERM_RESIDENTIAL))
                .isEqualTo(ResidencyType.SHORT_TERM);
        assertThat(ResidencyChangeRules.residencyType(ResidenceType.LONG_TERM_RESIDENTIAL))
                .isEqualTo(ResidencyType.LONG_TERM);
        assertThat(ResidencyChangeRules.residencyType(ResidenceType.DAY_CARE)).isEqualTo(ResidencyType.LONG_TERM);
    }

    private static <T> ObjectProvider<T> provider(T value) {
        return new ObjectProvider<>() {
            @Override
            public T getObject(Object... args) {
                return value;
            }

            @Override
            public T getObject() {
                return value;
            }

            @Override
            public T getIfAvailable() {
                return value;
            }

            @Override
            public T getIfUnique() {
                return value;
            }
        };
    }
}
