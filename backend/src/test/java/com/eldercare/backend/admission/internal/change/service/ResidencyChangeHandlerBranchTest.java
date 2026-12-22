package com.eldercare.backend.admission.internal.change.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountStatus;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.AccountView;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.approval.api.ApprovalRequestApi;
import com.eldercare.backend.administration.approval.api.dto.ApprovalRequestView;
import com.eldercare.backend.administration.approval.api.dto.ApprovalStatus;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.admission.api.UnitPriceApi;
import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.api.dto.ServiceType;
import com.eldercare.backend.admission.api.dto.ServiceView;
import com.eldercare.backend.admission.api.dto.UnitPriceView;
import com.eldercare.backend.admission.api.spi.RepresentativePort;
import com.eldercare.backend.admission.internal.change.domain.Addendum;
import com.eldercare.backend.admission.internal.change.domain.ChangeType;
import com.eldercare.backend.admission.internal.change.domain.RegistrableServiceTypes;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent.ArrivalChange;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent.ServiceChange;
import com.eldercare.backend.admission.internal.change.domain.ResidentOpinion;
import com.eldercare.backend.admission.internal.change.domain.RoomTypeOption;
import com.eldercare.backend.admission.internal.change.domain.ServiceOption;
import com.eldercare.backend.admission.internal.change.persistence.AddendumStore;
import com.eldercare.backend.admission.internal.contract.domain.Contract;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent;
import com.eldercare.backend.admission.internal.contract.domain.ContractVersion;
import com.eldercare.backend.admission.internal.contract.domain.ServiceKind;
import com.eldercare.backend.admission.internal.contract.persistence.ContractStore;
import com.eldercare.backend.admission.internal.domain.ResidencyFeeBillingPeriods;
import com.eldercare.backend.admission.internal.transition.service.ResidencyLock;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.UnmetCondition;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.AssessmentApi;
import com.eldercare.backend.resident.api.CareLevelApi;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.AssessmentSummary;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import com.eldercare.backend.roombedallocation.api.BedAllocationCommandApi;
import com.eldercare.backend.roombedallocation.api.LocationStructureApi;
import com.eldercare.backend.roombedallocation.api.RoomPolicyApi;
import com.eldercare.backend.roombedallocation.api.dto.RoomTypeRef;
import com.eldercare.backend.roombedallocation.api.spi.CareLevelCode;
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
import org.springframework.context.ApplicationEventPublisher;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Nhánh của {@link ResidencyChangeHandler}: điều kiện nội dung, quyền lập, sửa, hủy, kiểm lúc gửi duyệt và duyệt,
 * cảnh báo ý kiến người cao tuổi, ngày hiệu lực và các hàm tiện ích.
 */
class ResidencyChangeHandlerBranchTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 6);

    private ContractStore contracts;
    private AddendumStore addenda;
    private ResidencyChangeRules rules;
    private CurrentUser user;
    private RepresentativePort representatives;
    private AccountApi accounts;
    private BedAllocationCommandApi beds;
    private LocationStructureApi structure;
    private RoomPolicyApi roomPolicy;
    private com.eldercare.backend.roombedallocation.api.RoomTypeAvailabilityApi roomTypes;
    private AssessmentApi assessments;
    private BusinessTime time;
    private ResidencyChangeHandler handler;
    private UnitPriceApi prices;

    @BeforeEach
    void setUp() {
        contracts = mock(ContractStore.class);
        addenda = mock(AddendumStore.class);
        rules = mock(ResidencyChangeRules.class);
        user = mock(CurrentUser.class);
        representatives = mock(RepresentativePort.class);
        accounts = mock(AccountApi.class);
        beds = mock(BedAllocationCommandApi.class);
        structure = mock(LocationStructureApi.class);
        roomPolicy = mock(RoomPolicyApi.class);
        roomTypes = mock(com.eldercare.backend.roombedallocation.api.RoomTypeAvailabilityApi.class);
        when(roomPolicy.currentRoomAllows(anyLong(), any())).thenReturn(true);
        assessments = mock(AssessmentApi.class);
        time = mock(BusinessTime.class);
        prices = mock(UnitPriceApi.class);
        when(time.today()).thenReturn(TODAY);
        when(time.now()).thenReturn(Instant.parse("2026-12-06T03:00:00Z"));
        when(user.roles()).thenReturn(Set.of(Role.OFFICE_STAFF));
        when(user.type()).thenReturn(AccountType.STAFF);
        when(user.accountId()).thenReturn(50L);
        handler = new ResidencyChangeHandler(
                provider(assessments),
                provider(beds),
                provider(structure),
                provider(mock(ApprovalRequestApi.class)),
                contracts,
                addenda,
                rules,
                mock(ResidencyLock.class),
                mock(AddendumClosing.class),
                mock(CareLevelApi.class),
                prices,
                mock(AuditLogApi.class),
                mock(ApplicationEventPublisher.class),
                time,
                provider(user),
                provider(representatives),
                provider(accounts),
                provider(mock(ResidentApi.class)),
                mock(ParameterApi.class),
                provider(roomPolicy),
                provider(roomTypes));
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

    private static Contract contract() {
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
                null,
                null,
                null,
                null,
                1,
                1,
                Instant.EPOCH);
    }

    private void baseVersion(String content) {
        when(contracts.find(1L)).thenReturn(Optional.of(contract()));
        when(contracts.latestVersion(1L))
                .thenReturn(Optional.of(new ContractVersion(1, 1, 0, LocalDate.of(2026, 1, 1), null, json(content))));
    }

    private void longTermBase() {
        baseVersion("{\"residenceType\":\"LONG_TERM_RESIDENTIAL\",\"careLevel\":\"BASIC\",\"roomTypeId\":3,"
                + "\"residencyFeeBillingPeriod\":\"MONTH\"}");
    }

    private void dayCareBase(String schedule) {
        baseVersion("{\"residenceType\":\"DAY_CARE\",\"careLevel\":\"BASIC\",\"residencyFeeBillingPeriod\":\"MONTH\","
                + "\"arrivalSchedule\":" + schedule + "}");
    }

    private static ResidencyChangeContent change(
            Set<ChangeType> types,
            ResidenceType residence,
            BillingPeriod period,
            CareLevel care,
            List<ServiceChange> services,
            Long bed,
            List<ArrivalChange> arrival,
            JsonNode reference) {
        return new ResidencyChangeContent(
                1, types, residence, period, care, services, null, bed, arrival, null, null, reference);
    }

    private static Set<ChangeType> types(ChangeType... t) {
        return EnumSet.copyOf(List.of(t));
    }

    private static ResidencyChangeContent simple(Set<ChangeType> types) {
        return change(types, null, null, null, List.of(), null, List.of(), null);
    }

    private static ArrivalChange weekly(int day, int fromHour, int toHour) {
        return new ArrivalChange(day, null, LocalTime.of(fromHour, 0), LocalTime.of(toHour, 0));
    }

    private static ApprovalRequestView request(String status, long requesterId, String content) {
        return new ApprovalRequestView(
                7,
                "REQ-7",
                ResidencyChangeHandler.TYPE,
                status,
                json(content),
                new Target("M02.CONTRACT", "1", 20L, null),
                requesterId,
                Instant.EPOCH,
                null,
                LocalDate.of(2026, 12, 20),
                null,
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
                1);
    }

    private static final String CARE_CONTENT =
            "{\"contractId\":1,\"changeTypes\":[\"CARE_LEVEL\"],\"newValue\":{\"careLevel\":\"SPECIAL\"}}";

    private static List<String> codes(List<UnmetCondition> unmet) {
        return unmet.stream().map(UnmetCondition::code).toList();
    }

    private void account(long id, AccountType type, Set<Role> roles) {
        when(accounts.byId(id)).thenReturn(Optional.of(new AccountView(id, type, AccountStatus.ACTIVE, roles, null)));
    }

    // --- lịch đến ----------------------------------------------------------------------------------------------

    @Test
    void arrivalSchedule_notAnArrivalChangeHasNoCondition() {
        assertThat(handler.arrivalScheduleConditions(simple(types(ChangeType.CARE_LEVEL))))
                .isEmpty();
    }

    @Test
    void arrivalSchedule_emptyScheduleHasNoCondition() {
        assertThat(handler.arrivalScheduleConditions(simple(types(ChangeType.ARRIVAL_SCHEDULE))))
                .isEmpty();
    }

    @Test
    void arrivalSchedule_duplicateWeekdayIsRejected() {
        ResidencyChangeContent c = change(
                types(ChangeType.ARRIVAL_SCHEDULE),
                null,
                null,
                null,
                List.of(),
                null,
                List.of(weekly(1, 8, 12), weekly(1, 13, 17)),
                null);
        assertThat(codes(handler.arrivalScheduleConditions(c)))
                .containsExactly(ResidencyChangeHandler.ARRIVAL_SCHEDULE_DUPLICATE_DAY);
    }

    @Test
    void arrivalSchedule_duplicateDateIsRejected() {
        LocalDate day = LocalDate.of(2026, 12, 30);
        ResidencyChangeContent c = change(
                types(ChangeType.ARRIVAL_SCHEDULE),
                null,
                null,
                null,
                List.of(),
                null,
                List.of(
                        new ArrivalChange(null, day, LocalTime.of(8, 0), LocalTime.of(12, 0)),
                        new ArrivalChange(null, day, LocalTime.of(13, 0), LocalTime.of(17, 0))),
                null);
        assertThat(codes(handler.arrivalScheduleConditions(c)))
                .containsExactly(ResidencyChangeHandler.ARRIVAL_SCHEDULE_DUPLICATE_DAY);
    }

    @Test
    void arrivalSchedule_weekdayAndDateWithSameNumberAreDifferentKeys() {
        dayCareBase("[]");
        ResidencyChangeContent c = change(
                types(ChangeType.ARRIVAL_SCHEDULE),
                null,
                null,
                null,
                List.of(),
                null,
                List.of(
                        weekly(1, 8, 12),
                        new ArrivalChange(null, LocalDate.of(2026, 12, 30), LocalTime.of(8, 0), LocalTime.of(12, 0))),
                null);
        assertThat(handler.arrivalScheduleConditions(c)).isEmpty();
    }

    @Test
    void arrivalSchedule_alsoChangingResidenceTypeSkipsTheSameAsCurrentCheck() {
        ResidencyChangeContent c = change(
                types(ChangeType.ARRIVAL_SCHEDULE, ChangeType.RESIDENCE_TYPE),
                ResidenceType.DAY_CARE,
                null,
                null,
                List.of(),
                null,
                List.of(weekly(1, 8, 12)),
                null);
        assertThat(handler.arrivalScheduleConditions(c)).isEmpty();
    }

    @Test
    void arrivalSchedule_noBaseVersionHasNoCondition() {
        when(contracts.latestVersion(1L)).thenReturn(Optional.empty());
        ResidencyChangeContent c = change(
                types(ChangeType.ARRIVAL_SCHEDULE), null, null, null, List.of(), null, List.of(weekly(1, 8, 12)), null);
        assertThat(handler.arrivalScheduleConditions(c)).isEmpty();
    }

    @Test
    void arrivalSchedule_residentialContractHasNoCondition() {
        longTermBase();
        ResidencyChangeContent c = change(
                types(ChangeType.ARRIVAL_SCHEDULE), null, null, null, List.of(), null, List.of(weekly(1, 8, 12)), null);
        assertThat(handler.arrivalScheduleConditions(c)).isEmpty();
    }

    @Test
    void arrivalSchedule_sameAsCurrentWeeklyScheduleIsRejected() {
        dayCareBase("[{\"dayOfWeek\":1,\"arrivalTime\":\"08:00\",\"departureTime\":\"12:00\"}]");
        ResidencyChangeContent c = change(
                types(ChangeType.ARRIVAL_SCHEDULE), null, null, null, List.of(), null, List.of(weekly(1, 8, 12)), null);
        assertThat(codes(handler.arrivalScheduleConditions(c)))
                .containsExactly(ResidencyChangeHandler.ARRIVAL_SCHEDULE_UNCHANGED);
    }

    @Test
    void arrivalSchedule_sameAsCurrentDatedScheduleIsRejected() {
        dayCareBase("[{\"date\":\"2026-12-30\",\"arrivalTime\":\"08:00\",\"departureTime\":\"12:00\"}]");
        ResidencyChangeContent c = change(
                types(ChangeType.ARRIVAL_SCHEDULE),
                null,
                null,
                null,
                List.of(),
                null,
                List.of(new ArrivalChange(null, LocalDate.of(2026, 12, 30), LocalTime.of(8, 0), LocalTime.of(12, 0))),
                null);
        assertThat(codes(handler.arrivalScheduleConditions(c)))
                .containsExactly(ResidencyChangeHandler.ARRIVAL_SCHEDULE_UNCHANGED);
    }

    @Test
    void arrivalSchedule_differentTimesAreAccepted() {
        dayCareBase("[{\"dayOfWeek\":1,\"arrivalTime\":\"08:00\",\"departureTime\":\"12:00\"}]");
        ResidencyChangeContent c = change(
                types(ChangeType.ARRIVAL_SCHEDULE), null, null, null, List.of(), null, List.of(weekly(1, 9, 12)), null);
        assertThat(handler.arrivalScheduleConditions(c)).isEmpty();
    }

    @Test
    void arrivalSchedule_emptyCurrentScheduleNeverCountsAsUnchanged() {
        dayCareBase("[]");
        ResidencyChangeContent c = change(
                types(ChangeType.ARRIVAL_SCHEDULE), null, null, null, List.of(), null, List.of(weekly(1, 8, 12)), null);
        assertThat(handler.arrivalScheduleConditions(c)).isEmpty();
    }

    // --- loại lưu trú ------------------------------------------------------------------------------------------

    @Test
    void residenceType_notChangedHasNoCondition() {
        assertThat(handler.residenceTypeConditions(simple(types(ChangeType.CARE_LEVEL))))
                .isEmpty();
    }

    @Test
    void residenceType_withoutNewTypeHasNoCondition() {
        assertThat(handler.residenceTypeConditions(simple(types(ChangeType.RESIDENCE_TYPE))))
                .isEmpty();
    }

    @Test
    void residenceType_noBaseVersionHasNoCondition() {
        when(contracts.latestVersion(1L)).thenReturn(Optional.empty());
        ResidencyChangeContent c = change(
                types(ChangeType.RESIDENCE_TYPE), ResidenceType.DAY_CARE, null, null, List.of(), null, List.of(), null);
        assertThat(handler.residenceTypeConditions(c)).isEmpty();
    }

    @Test
    void residenceTypeCompleteness_checkedOnSubmit_bedForResidential_scheduleForDayCare() {
        // Kiểm thử BF-08 2026-12-14: gửi duyệt bán trú sang nội trú thiếu giường bị chặn ngay, không đợi lúc duyệt
        dayCareBase("[]");
        ResidencyChangeContent noBed = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.LONG_TERM_RESIDENTIAL,
                null,
                null,
                List.of(),
                null,
                List.of(),
                null);
        assertThat(codes(handler.residenceTypeCompleteness(noBed))).containsExactly("BED_REQUIRED");
        ResidencyChangeContent withBed = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.LONG_TERM_RESIDENTIAL,
                null,
                null,
                List.of(),
                7L,
                List.of(),
                null);
        assertThat(handler.residenceTypeCompleteness(withBed)).isEmpty();

        longTermBase();
        ResidencyChangeContent noSchedule = change(
                types(ChangeType.RESIDENCE_TYPE), ResidenceType.DAY_CARE, null, null, List.of(), null, List.of(), null);
        assertThat(codes(handler.residenceTypeCompleteness(noSchedule))).containsExactly("ARRIVAL_SCHEDULE_REQUIRED");
    }

    @Test
    void residenceType_sameAsCurrentIsRejected() {
        longTermBase();
        ResidencyChangeContent c = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.LONG_TERM_RESIDENTIAL,
                null,
                null,
                List.of(),
                null,
                List.of(),
                null);
        assertThat(codes(handler.residenceTypeConditions(c)))
                .containsExactly(ResidencyChangeHandler.RESIDENCE_TYPE_UNCHANGED);
    }

    @Test
    void residenceType_differentFromCurrentIsAccepted() {
        longTermBase();
        ResidencyChangeContent c = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.SHORT_TERM_RESIDENTIAL,
                null,
                null,
                List.of(),
                null,
                List.of(),
                null);
        assertThat(handler.residenceTypeConditions(c)).isEmpty();
    }

    // --- kỳ tính phí -------------------------------------------------------------------------------------------

    @Test
    void billingPeriod_notChangingResidenceTypeHasNoCondition() {
        assertThat(handler.billingPeriodConditions(simple(types(ChangeType.CARE_LEVEL))))
                .isEmpty();
    }

    @Test
    void billingPeriod_noBaseVersionHasNoCondition() {
        when(contracts.latestVersion(1L)).thenReturn(Optional.empty());
        ResidencyChangeContent c = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.SHORT_TERM_RESIDENTIAL,
                null,
                null,
                List.of(),
                null,
                List.of(),
                null);
        assertThat(handler.billingPeriodConditions(c)).isEmpty();
    }

    @Test
    void billingPeriod_currentPeriodIsUsedWhenNoNewPeriodIsGiven() {
        longTermBase();
        ResidencyChangeContent c = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.SHORT_TERM_RESIDENTIAL,
                null,
                null,
                List.of(),
                null,
                List.of(),
                null);
        assertThat(handler.billingPeriodConditions(c)).isEmpty();
    }

    @Test
    void billingPeriod_newPeriodNotAllowedForTheNewTypeIsRejected() {
        longTermBase();
        ResidencyChangeContent c = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.LONG_TERM_RESIDENTIAL,
                BillingPeriod.DAY,
                null,
                List.of(),
                null,
                List.of(),
                null);
        List<UnmetCondition> unmet = handler.billingPeriodConditions(c);
        assertThat(codes(unmet)).containsExactly(ResidencyFeeBillingPeriods.NOT_ALLOWED);
        assertThat(unmet.getFirst().description()).endsWith("chọn kỳ tính phí mới (residencyFeeBillingPeriod).");
    }

    @Test
    void billingPeriod_allowedNewPeriodIsAccepted() {
        longTermBase();
        ResidencyChangeContent c = change(
                types(ChangeType.RESIDENCE_TYPE),
                ResidenceType.DAY_CARE,
                BillingPeriod.SESSION,
                null,
                List.of(),
                null,
                List.of(),
                null);
        assertThat(handler.billingPeriodConditions(c)).isEmpty();
    }

    // --- loại phòng --------------------------------------------------------------------------------------------

    private JsonNode urgentReference() {
        return json("{\"type\":\"BED_TRANSFER_ORDER\",\"id\":88}");
    }

    private ResidencyChangeContent bedChange(Long bed, JsonNode reference) {
        return change(types(ChangeType.BED), null, null, null, List.of(), bed, List.of(), reference);
    }

    @Test
    void roomType_notABedChangeHasNoCondition() {
        assertThat(handler.roomTypeConditions(simple(types(ChangeType.CARE_LEVEL))))
                .isEmpty();
    }

    @Test
    void roomType_withoutNewBedHasNoCondition() {
        assertThat(handler.roomTypeConditions(bedChange(null, null))).isEmpty();
    }

    @Test
    void roomType_afterUrgentTransferHasNoCondition() {
        assertThat(handler.roomTypeConditions(bedChange(5L, urgentReference()))).isEmpty();
    }

    @Test
    void roomType_noBaseVersionHasNoCondition() {
        when(contracts.latestVersion(1L)).thenReturn(Optional.empty());
        assertThat(handler.roomTypeConditions(bedChange(5L, null))).isEmpty();
    }

    @Test
    void roomType_firstBedOfADayCareContractHasNoCondition() {
        dayCareBase("[]");
        ResidencyChangeContent c = change(
                types(ChangeType.BED, ChangeType.RESIDENCE_TYPE),
                ResidenceType.LONG_TERM_RESIDENTIAL,
                null,
                null,
                List.of(),
                5L,
                List.of(),
                null);
        assertThat(handler.roomTypeConditions(c)).isEmpty();
    }

    @Test
    void roomType_contractWithoutRoomTypeHasNoCondition() {
        baseVersion("{\"residenceType\":\"LONG_TERM_RESIDENTIAL\"}");
        assertThat(handler.roomTypeConditions(bedChange(5L, null))).isEmpty();
    }

    @Test
    void roomType_contractWithNullRoomTypeHasNoCondition() {
        baseVersion("{\"residenceType\":\"LONG_TERM_RESIDENTIAL\",\"roomTypeId\":null}");
        assertThat(handler.roomTypeConditions(bedChange(5L, null))).isEmpty();
    }

    @Test
    void roomType_sameRoomTypeIsRejected() {
        longTermBase();
        when(structure.roomTypeOfBed(5L)).thenReturn(Optional.of(new RoomTypeRef(3L, "Phòng đôi")));
        assertThat(codes(handler.roomTypeConditions(bedChange(5L, null))))
                .containsExactly(ResidencyChangeHandler.SAME_ROOM_TYPE);
    }

    @Test
    void roomType_differentRoomTypeIsAccepted() {
        longTermBase();
        when(structure.roomTypeOfBed(5L)).thenReturn(Optional.of(new RoomTypeRef(4L, "Phòng đơn")));
        assertThat(handler.roomTypeConditions(bedChange(5L, null))).isEmpty();
    }

    @Test
    void roomType_unknownRoomTypeOfNewBedIsAccepted() {
        longTermBase();
        when(structure.roomTypeOfBed(5L)).thenReturn(Optional.empty());
        assertThat(handler.roomTypeConditions(bedChange(5L, null))).isEmpty();
    }

    @Test
    void roomType_sameRoomTypeAccepted_whenCareLevelChangeNeedsAnotherFloor() {
        longTermBase();
        when(structure.roomTypeOfBed(5L)).thenReturn(Optional.of(new RoomTypeRef(3L, "Phòng đôi")));
        when(roomPolicy.currentRoomAllows(20L, CareLevelCode.SPECIAL)).thenReturn(false);
        ResidencyChangeContent c = change(
                types(ChangeType.BED, ChangeType.CARE_LEVEL),
                null,
                null,
                CareLevel.SPECIAL,
                List.of(),
                5L,
                List.of(),
                null);
        assertThat(handler.roomTypeConditions(c)).isEmpty();
    }

    // --- phòng theo mức chăm sóc mới (Q-546) -----------------------------------------------------------------

    private static ResidencyChangeContent careLevelTo(CareLevel level, Long bed, ChangeType... more) {
        Set<ChangeType> set = EnumSet.of(ChangeType.CARE_LEVEL, more);
        return change(set, null, null, level, List.of(), bed, List.of(), null);
    }

    @Test
    void roomLevel_currentRoomAllowsNewLevel_noCondition() {
        longTermBase();
        assertThat(handler.roomLevelConditions(careLevelTo(CareLevel.SPECIAL, null)))
                .isEmpty();
    }

    @Test
    void roomLevel_currentRoomRejectsNewLevel_withoutRoomChange_isUnmet() {
        longTermBase();
        when(roomPolicy.currentRoomAllows(20L, CareLevelCode.SPECIAL)).thenReturn(false);
        assertThat(codes(handler.roomLevelConditions(careLevelTo(CareLevel.SPECIAL, null))))
                .containsExactly(ResidencyChangeHandler.CARE_LEVEL_NEEDS_ROOM_CHANGE);
    }

    @Test
    void roomLevel_regularMapsToFrequentRoomLevel() {
        longTermBase();
        when(roomPolicy.currentRoomAllows(20L, CareLevelCode.FREQUENT)).thenReturn(false);
        assertThat(codes(handler.roomLevelConditions(careLevelTo(CareLevel.REGULAR, null))))
                .containsExactly(ResidencyChangeHandler.CARE_LEVEL_NEEDS_ROOM_CHANGE);
    }

    @Test
    void roomLevel_withNewBed_noCondition() {
        longTermBase();
        when(roomPolicy.currentRoomAllows(20L, CareLevelCode.SPECIAL)).thenReturn(false);
        assertThat(handler.roomLevelConditions(careLevelTo(CareLevel.SPECIAL, 5L, ChangeType.BED)))
                .isEmpty();
    }

    @Test
    void roomLevel_toDayCare_noCondition() {
        longTermBase();
        when(roomPolicy.currentRoomAllows(20L, CareLevelCode.SPECIAL)).thenReturn(false);
        ResidencyChangeContent c = change(
                types(ChangeType.CARE_LEVEL, ChangeType.RESIDENCE_TYPE),
                ResidenceType.DAY_CARE,
                null,
                CareLevel.SPECIAL,
                List.of(),
                null,
                List.of(),
                null);
        assertThat(handler.roomLevelConditions(c)).isEmpty();
    }

    @Test
    void roomLevel_notACareLevelChange_noCondition() {
        longTermBase();
        when(roomPolicy.currentRoomAllows(anyLong(), any())).thenReturn(false);
        assertThat(handler.roomLevelConditions(simple(types(ChangeType.SERVICE))))
                .isEmpty();
    }

    // --- dịch vụ -----------------------------------------------------------------------------------------------

    private static ResidencyChangeContent services(ServiceChange... lines) {
        return change(types(ChangeType.SERVICE), null, null, null, List.of(lines), null, List.of(), null);
    }

    private static ServiceChange add(long id) {
        return new ServiceChange(id, ServiceChange.Action.ADD, false, 1, null);
    }

    private static ServiceChange remove(long id) {
        return new ServiceChange(id, ServiceChange.Action.REMOVE, false, 1, null);
    }

    private static ServiceKind kind(String type) {
        return new ServiceKind(type, null, null, null, true);
    }

    @Test
    void service_notAServiceChangeHasNoCondition() {
        assertThat(handler.serviceTypeConditions(simple(types(ChangeType.CARE_LEVEL))))
                .isEmpty();
    }

    @Test
    void service_removingACareServiceIsRejected() {
        when(contracts.serviceKind(5L)).thenReturn(Optional.of(kind("CARE")));
        assertThat(codes(handler.serviceTypeConditions(services(remove(5)))))
                .containsExactly("CARE_SERVICE_NOT_ALLOWED");
    }

    @Test
    void service_removingTheResidencyFeeIsRejected() {
        // Phí lưu trú luôn thu khi còn ở (Q-464 (8)); D chốt 2026-12-14 không bớt trong loại Dịch vụ
        when(contracts.serviceKind(5L)).thenReturn(Optional.of(kind("RESIDENCY_FEE")));
        assertThat(codes(handler.serviceTypeConditions(services(remove(5)))))
                .containsExactly("RESIDENCY_FEE_NOT_ALLOWED");
    }

    @Test
    void service_removingTheDayCareFeeIsRejected() {
        // Q-566: phí bán trú luôn thu khi còn bán trú; D chốt 2026-12-20 không bớt trong loại Dịch vụ
        when(contracts.serviceKind(5L)).thenReturn(Optional.of(kind("DAY_CARE_SESSION")));
        assertThat(codes(handler.serviceTypeConditions(services(remove(5)))))
                .containsExactly("DAY_CARE_FEE_NOT_ALLOWED");
    }

    @Test
    void service_removingANonCareServiceIsAccepted() {
        when(contracts.serviceKind(5L)).thenReturn(Optional.of(kind("REHABILITATION")));
        assertThat(handler.serviceTypeConditions(services(remove(5)))).isEmpty();
    }

    @Test
    void service_removingAnUnknownServiceIsAccepted() {
        when(contracts.serviceKind(5L)).thenReturn(Optional.empty());
        assertThat(handler.serviceTypeConditions(services(remove(5)))).isEmpty();
    }

    @Test
    void service_addingARegistrableServiceIsAccepted() {
        when(contracts.serviceKind(5L)).thenReturn(Optional.of(kind("ACTIVITY")));
        assertThat(handler.serviceTypeConditions(services(add(5)))).isEmpty();
    }

    @Test
    void service_addingAnUnregistrableServiceIsRejectedWithItsType() {
        when(contracts.serviceKind(5L)).thenReturn(Optional.of(kind("MEAL")));
        List<UnmetCondition> unmet = handler.serviceTypeConditions(services(add(5)));
        assertThat(codes(unmet)).containsExactly(RegistrableServiceTypes.CODE);
        assertThat(unmet.getFirst().description()).isEqualTo(RegistrableServiceTypes.description(5, "MEAL"));
    }

    @Test
    void service_addingAnUnknownServiceIsAccepted() {
        when(contracts.serviceKind(5L)).thenReturn(Optional.empty());
        assertThat(handler.serviceTypeConditions(services(add(5)))).isEmpty();
    }

    @Test
    void service_everyBadLineIsReported() {
        when(contracts.serviceKind(5L)).thenReturn(Optional.of(kind("MEAL")));
        when(contracts.serviceKind(6L)).thenReturn(Optional.of(kind("CARE")));
        when(contracts.serviceKind(7L)).thenReturn(Optional.of(kind("ACTIVITY")));
        assertThat(handler.serviceTypeConditions(services(add(5), remove(6), add(7))))
                .hasSize(2);
    }

    // --- mức chăm sóc ------------------------------------------------------------------------------------------

    private ResidencyChangeContent careChange(CareLevel level) {
        return change(types(ChangeType.CARE_LEVEL), null, null, level, List.of(), null, List.of(), null);
    }

    private static AssessmentSummary assessment(CareLevel level) {
        // Q-564: lần đánh giá xác nhận sau lúc lập yêu cầu (request(...) lập lúc EPOCH)
        return new AssessmentSummary(1, 20, level, Set.of(), Instant.EPOCH.plusSeconds(60));
    }

    @Test
    void careLevel_notACareLevelChangeHasNoCondition() {
        assertThat(handler.careLevelConditions(simple(types(ChangeType.SERVICE))))
                .isEmpty();
    }

    @Test
    void careLevel_unknownContractHasNoCondition() {
        when(contracts.find(1L)).thenReturn(Optional.empty());
        assertThat(handler.careLevelConditions(careChange(CareLevel.SPECIAL))).isEmpty();
    }

    @Test
    void careLevel_contractWithoutSignedContentHasNoCondition() {
        when(contracts.find(1L)).thenReturn(Optional.of(contract()));
        when(contracts.latestVersion(1L)).thenReturn(Optional.empty());
        assertThat(handler.careLevelConditions(careChange(CareLevel.SPECIAL))).isEmpty();
    }

    @Test
    void careLevel_levelEqualToTheContractLevelIsRejected() {
        longTermBase();
        List<UnmetCondition> unmet = handler.careLevelConditions(careChange(CareLevel.BASIC));
        assertThat(codes(unmet)).containsExactly(ResidencyChangeHandler.CARE_LEVEL_NOT_FROM_ASSESSMENT);
        assertThat(unmet.getFirst().description()).startsWith("Mức chăm sóc mới trùng mức của hợp đồng");
    }

    @Test
    void careLevel_Q564_raiseOrLowerIsSavedWithoutAnAssessmentFirst() {
        longTermBase();
        baseVersion("{\"residenceType\":\"LONG_TERM_RESIDENTIAL\",\"careLevel\":\"REGULAR\"}");
        when(assessments.latestConfirmed(20L)).thenReturn(Optional.empty());
        assertThat(handler.careLevelConditions(careChange(CareLevel.SPECIAL))).isEmpty();
        assertThat(handler.careLevelConditions(careChange(CareLevel.BASIC))).isEmpty();
    }

    private static final String BASIC_CONTENT =
            "{\"contractId\":1,\"changeTypes\":[\"CARE_LEVEL\"],\"newValue\":{\"careLevel\":\"BASIC\"}}";

    @Test
    void careLevelReview_Q564_awaitsAnAssessmentConfirmedAfterTheRequest() {
        when(assessments.latestConfirmed(20L)).thenReturn(Optional.empty());
        assertThat(handler.careLevelReview(request(ApprovalStatus.DRAFT, 50, CARE_CONTENT)))
                .contains(ResidencyChangeHandler.CareLevelReview.AWAITING_ASSESSMENT);
        // Lần đánh giá trước lúc lập yêu cầu không tính
        when(assessments.latestConfirmed(20L))
                .thenReturn(Optional.of(new AssessmentSummary(1, 20, CareLevel.SPECIAL, Set.of(), Instant.EPOCH)));
        assertThat(handler.awaitsReassessment(request(ApprovalStatus.DRAFT, 50, CARE_CONTENT)))
                .isTrue();
        assertThat(handler.careLevelReview(request(
                        ApprovalStatus.DRAFT,
                        50,
                        "{\"contractId\":1,\"changeTypes\":[\"DURATION\"],\"newValue\":{\"endDate\":\"2027-01-01\"}}")))
                .isEmpty();
    }

    @Test
    void careLevelReview_Q564_matchedDifferentAndContinued() {
        when(assessments.latestConfirmed(20L)).thenReturn(Optional.of(assessment(CareLevel.SPECIAL)));
        assertThat(handler.careLevelReview(request(ApprovalStatus.DRAFT, 50, CARE_CONTENT)))
                .contains(ResidencyChangeHandler.CareLevelReview.MATCHED);
        assertThat(handler.careLevelReview(request(ApprovalStatus.DRAFT, 50, BASIC_CONTENT)))
                .contains(ResidencyChangeHandler.CareLevelReview.AWAITING_FAMILY_DECISION);
        String continued = BASIC_CONTENT.replace("}}", "},\"continuedAfterAssessment\":{\"assessmentId\":1}}");
        assertThat(handler.careLevelReview(request(ApprovalStatus.DRAFT, 50, continued)))
                .contains(ResidencyChangeHandler.CareLevelReview.CONTINUED);
        // Tiếp tục theo lần đánh giá cũ không tính cho lần đánh giá mới
        String older = BASIC_CONTENT.replace("}}", "},\"continuedAfterAssessment\":{\"assessmentId\":99}}");
        assertThat(handler.careLevelReview(request(ApprovalStatus.DRAFT, 50, older)))
                .contains(ResidencyChangeHandler.CareLevelReview.AWAITING_FAMILY_DECISION);
    }

    @Test
    void checkOnSubmit_Q564_waitsForTheFamilyWhenTheDoctorAssessedDifferently() {
        longTermBase();
        when(assessments.latestConfirmed(20L)).thenReturn(Optional.of(assessment(CareLevel.REGULAR)));
        account(50, AccountType.STAFF, Set.of(Role.OFFICE_STAFF));
        List<UnmetCondition> unmet = handler.checkOnSubmit(request(ApprovalStatus.DRAFT, 50, CARE_CONTENT));
        assertThat(codes(unmet)).contains(ResidencyChangeHandler.CARE_LEVEL_AWAITING_FAMILY_DECISION);
        assertThat(unmet.stream().map(UnmetCondition::description)).anyMatch(d -> d.contains("Chăm sóc thường xuyên"));
    }

    @Test
    void assessedLevel_readsTheLatestConfirmedAssessment() {
        when(assessments.latestConfirmed(20L)).thenReturn(Optional.of(assessment(CareLevel.REGULAR)));
        assertThat(handler.assessedLevel(20L)).map(AssessmentSummary::careLevel).contains(CareLevel.REGULAR);
    }

    // --- validateContent ---------------------------------------------------------------------------------------

    @Test
    void validateContent_Q564_doctorMayNotRequestAnyChange() {
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        String content = "{\"contractId\":1,\"changeTypes\":[\"DURATION\"],\"newValue\":{\"endDate\":\"2027-01-01\"}}";
        assertThatThrownBy(() -> handler.validateContent(json(content)))
                .isInstanceOf(PermissionDeniedException.class)
                .hasMessageContaining("Bác sĩ không lập");
    }

    @Test
    void validateContent_doctorWithACombinedChangeIsRejected() {
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        String content = "{\"contractId\":1,\"changeTypes\":[\"CARE_LEVEL\",\"DURATION\"],"
                + "\"newValue\":{\"careLevel\":\"SPECIAL\",\"endDate\":\"2027-01-01\"}}";
        assertThatThrownBy(() -> handler.validateContent(json(content))).isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void validateContent_Q564_doctorMayNotRequestACareLevelChangeEither() {
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        longTermBase();
        assertThatThrownBy(() -> handler.validateContent(json(CARE_CONTENT)))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void validateContent_doctorWhoIsAlsoOfficeStaffIsNotRestricted() {
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR, Role.OFFICE_STAFF));
        longTermBase();
        String content = "{\"contractId\":1,\"changeTypes\":[\"DURATION\"],\"newValue\":{\"endDate\":\"2027-01-01\"}}";
        handler.validateContent(json(content));
    }

    @Test
    void validateContent_familyMemberWhoIsNotTheRepresentativeIsRejected() {
        when(user.type()).thenReturn(AccountType.FAMILY_MEMBER);
        when(user.familyMemberId()).thenReturn(Optional.of(300L));
        when(contracts.find(1L)).thenReturn(Optional.of(contract()));
        when(representatives.isActiveRepresentative(300L, 20L, TODAY)).thenReturn(false);
        assertThatThrownBy(() -> handler.validateContent(json(CARE_CONTENT)))
                .isInstanceOf(PermissionDeniedException.class)
                .hasMessageContaining("người đại diện hợp pháp");
    }

    @Test
    void validateContent_familyMemberWithoutAFamilyProfileIsRejected() {
        when(user.type()).thenReturn(AccountType.FAMILY_MEMBER);
        when(user.familyMemberId()).thenReturn(Optional.empty());
        when(contracts.find(1L)).thenReturn(Optional.of(contract()));
        assertThatThrownBy(() -> handler.validateContent(json(CARE_CONTENT)))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void validateContent_familyMemberWhenNoRepresentativePortIsAvailableIsRejected() {
        ResidencyChangeHandler noPort = new ResidencyChangeHandler(
                provider(assessments),
                provider(beds),
                provider(structure),
                provider(mock(ApprovalRequestApi.class)),
                contracts,
                addenda,
                rules,
                mock(ResidencyLock.class),
                mock(AddendumClosing.class),
                mock(CareLevelApi.class),
                mock(UnitPriceApi.class),
                mock(AuditLogApi.class),
                mock(ApplicationEventPublisher.class),
                time,
                provider(user),
                emptyProvider(),
                provider(accounts),
                provider(mock(ResidentApi.class)),
                mock(ParameterApi.class),
                provider(roomPolicy),
                provider(roomTypes));
        when(user.type()).thenReturn(AccountType.FAMILY_MEMBER);
        when(user.familyMemberId()).thenReturn(Optional.of(300L));
        when(contracts.find(1L)).thenReturn(Optional.of(contract()));
        assertThatThrownBy(() -> noPort.validateContent(json(CARE_CONTENT)))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> emptyProvider() {
        ObjectProvider<T> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(null);
        return provider;
    }

    @Test
    void validateContent_familyMemberForAnUnknownContractIsNotFound() {
        when(user.type()).thenReturn(AccountType.FAMILY_MEMBER);
        when(contracts.find(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> handler.validateContent(json(CARE_CONTENT)))
                .isInstanceOf(com.eldercare.backend.common.error.NotFoundException.class);
    }

    /** Q-550 (D chốt 2026-12-18): người đại diện chỉ đề nghị thêm dịch vụ qua cổng, bớt thì liên hệ Hành chính. */
    @Test
    void validateContent_representativeMayNotRemoveAService() {
        when(user.type()).thenReturn(AccountType.FAMILY_MEMBER);
        when(user.familyMemberId()).thenReturn(Optional.of(300L));
        when(contracts.find(1L)).thenReturn(Optional.of(contract()));
        when(representatives.isActiveRepresentative(300L, 20L, TODAY)).thenReturn(true);
        String content = "{\"contractId\":1,\"changeTypes\":[\"SERVICE\"],"
                + "\"newValue\":{\"services\":[{\"serviceId\":5,\"action\":\"ADD\"},"
                + "{\"serviceId\":6,\"action\":\"REMOVE\"}]}}";
        assertThatThrownBy(() -> handler.validateContent(json(content)))
                .isInstanceOf(PermissionDeniedException.class)
                .hasMessageContaining("Q-550");
    }

    @Test
    void validateContent_representativeMayAddAService() {
        when(user.type()).thenReturn(AccountType.FAMILY_MEMBER);
        when(user.familyMemberId()).thenReturn(Optional.of(300L));
        when(contracts.find(1L)).thenReturn(Optional.of(contract()));
        when(representatives.isActiveRepresentative(300L, 20L, TODAY)).thenReturn(true);
        String content = "{\"contractId\":1,\"changeTypes\":[\"SERVICE\"],"
                + "\"newValue\":{\"services\":[{\"serviceId\":5,\"action\":\"ADD\"}]}}";
        assertThatCode(() -> handler.validateContent(json(content))).doesNotThrowAnyException();
    }

    @Test
    void validateContent_representativeMayRequestACareLevelChange() {
        when(user.type()).thenReturn(AccountType.FAMILY_MEMBER);
        when(user.familyMemberId()).thenReturn(Optional.of(300L));
        when(representatives.isActiveRepresentative(300L, 20L, TODAY)).thenReturn(true);
        longTermBase();
        when(assessments.latestConfirmed(20L)).thenReturn(Optional.of(assessment(CareLevel.SPECIAL)));
        handler.validateContent(json(CARE_CONTENT));
    }

    @Test
    void validateContent_unregistrableServiceTypeIsReportedAs422() {
        when(contracts.serviceKind(5L)).thenReturn(Optional.of(kind("MEAL")));
        String content = "{\"contractId\":1,\"changeTypes\":[\"SERVICE\"],"
                + "\"newValue\":{\"services\":[{\"serviceId\":5,\"action\":\"ADD\"}]}}";
        assertThatThrownBy(() -> handler.validateContent(json(content)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(RegistrableServiceTypes.CODE));
    }

    @Test
    void validateContent_Q564_careLevelIsSavedBeforeTheDoctorReassesses() {
        longTermBase();
        when(assessments.latestConfirmed(20L)).thenReturn(Optional.empty());
        handler.validateContent(json(CARE_CONTENT));
    }

    @Test
    void validateContent_careLevelEqualToTheContractIsReportedAsUnmetConditions() {
        longTermBase();
        String same = "{\"contractId\":1,\"changeTypes\":[\"CARE_LEVEL\"],\"newValue\":{\"careLevel\":\"BASIC\"}}";
        assertThatThrownBy(() -> handler.validateContent(json(same))).isInstanceOf(ConditionNotMetException.class);
    }

    // --- người đại diện đề nghị loại phòng (D chốt 2026-12-18, Q-548) ----------------------------------------------

    @Test
    void validateContent_representativeMayWishForARoomTypeWithoutABed() {
        when(user.type()).thenReturn(AccountType.FAMILY_MEMBER);
        when(user.familyMemberId()).thenReturn(Optional.of(300L));
        when(representatives.isActiveRepresentative(300L, 20L, TODAY)).thenReturn(true);
        longTermBase();
        when(structure.roomType(4L)).thenReturn(Optional.of(new RoomTypeRef(4L, "Phòng đơn")));
        handler.validateContent(
                json("{\"contractId\":1,\"changeTypes\":[\"BED\"],\"newValue\":{\"preferredRoomTypeId\":4}}"));
    }

    @Test
    void validateContent_roomTypeWishSameAsTheContractIsReportedAs422() {
        longTermBase();
        when(structure.roomType(3L)).thenReturn(Optional.of(new RoomTypeRef(3L, "Phòng đôi")));
        assertThatThrownBy(() -> handler.validateContent(
                        json("{\"contractId\":1,\"changeTypes\":[\"BED\"],\"newValue\":{\"preferredRoomTypeId\":3}}")))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ResidencyChangeHandler.SAME_ROOM_TYPE));
    }

    @Test
    void validateContent_unknownRoomTypeWishIsInvalid() {
        longTermBase();
        when(structure.roomType(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> handler.validateContent(
                        json("{\"contractId\":1,\"changeTypes\":[\"BED\"],\"newValue\":{\"preferredRoomTypeId\":9}}")))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void validateContent_bedChangeWithoutABedOrAWishIsInvalid() {
        assertThatThrownBy(() ->
                        handler.validateContent(json("{\"contractId\":1,\"changeTypes\":[\"BED\"],\"newValue\":{}}")))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void roomTypeOptions_listActiveRoomTypesWithTheResidencyFeeOfTheContractPeriod() {
        longTermBase();
        when(structure.activeRoomTypes())
                .thenReturn(List.of(new RoomTypeRef(3L, "Phòng đôi"), new RoomTypeRef(4L, "Phòng đơn")));
        // D chốt 2026-12-21: loại phòng không còn giường Trống phù hợp thì cờ hasFreeBed là false
        when(roomTypes.roomTypeIdsWithFreeBed(
                        org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(Set.of(3L));
        when(prices.residencyFeeServiceOf(4L, BillingPeriod.MONTH))
                .thenReturn(Optional.of(new ServiceView(
                        44L,
                        ServiceType.RESIDENCY_FEE,
                        "Phí lưu trú phòng đơn",
                        "tháng",
                        BillingPeriod.MONTH,
                        true,
                        null)));
        when(prices.unitPriceAt(44L, TODAY, false))
                .thenReturn(Optional.of(new UnitPriceView(44L, 1L, new BigDecimal("6000000"), TODAY, null)));
        assertThat(handler.roomTypeOptions(1L))
                .containsExactly(
                        new RoomTypeOption(3L, "Phòng đôi", true, null, BillingPeriod.MONTH, true, false),
                        new RoomTypeOption(
                                4L, "Phòng đơn", false, new BigDecimal("6000000"), BillingPeriod.MONTH, false, false));
    }

    /** D chốt 2026-12-19: hợp đồng bán trú chuyển sang nội trú lấy loại phòng theo kỳ phí gia đình chọn; không nêu kỳ thì rỗng. */
    @Test
    void roomTypeOptions_dayCareUsesTheWantedBillingPeriod() {
        dayCareBase("[]");
        when(structure.activeRoomTypes()).thenReturn(List.of(new RoomTypeRef(3L, "Phòng đôi")));
        assertThat(handler.roomTypeOptions(1L)).isEmpty();
        // bán trú sang nội trú: còn giường theo điều kiện đặt trước phân bổ đầu tiên
        when(roomTypes.roomTypeIdsWithFreeBedForFirstAllocation(
                        org.mockito.ArgumentMatchers.anyLong(),
                        org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.eq(false)))
                .thenReturn(Set.of(3L));
        assertThat(handler.roomTypeOptions(1L, BillingPeriod.MONTH))
                .containsExactly(new RoomTypeOption(3L, "Phòng đôi", false, null, BillingPeriod.MONTH, true, false));
    }

    /** Q-550: dịch vụ đăng ký được, đang hiệu lực, chưa có trong hợp đồng, kèm đơn giá hiện hành. */
    @Test
    void serviceOptions_listRegistrableServicesNotYetInTheContract() {
        baseVersion("{\"residenceType\":\"LONG_TERM_RESIDENTIAL\",\"careLevel\":\"BASIC\",\"roomTypeId\":3,"
                + "\"residencyFeeBillingPeriod\":\"MONTH\",\"services\":[{\"serviceId\":61}]}");
        var rehab = new ServiceView(
                61L, ServiceType.REHABILITATION, "Vật lý trị liệu", "buổi", BillingPeriod.SESSION, true, null);
        var walk = new ServiceView(62L, ServiceType.REHABILITATION, "Tập đi", "tháng", BillingPeriod.MONTH, true, null);
        var escort = new ServiceView(
                63L, ServiceType.MEDICAL_ESCORT, "Đưa đi khám", "lần", BillingPeriod.OCCURRENCE, true, null);
        when(prices.activeServicesOf(any())).thenReturn(List.of());
        when(prices.activeServicesOf(ServiceType.REHABILITATION)).thenReturn(List.of(rehab, walk));
        when(prices.activeServicesOf(ServiceType.MEDICAL_ESCORT)).thenReturn(List.of(escort));
        when(prices.unitPriceAt(62L, TODAY, false))
                .thenReturn(Optional.of(new UnitPriceView(62L, 1L, new BigDecimal("800000"), TODAY, null)));
        assertThat(handler.serviceOptions(1L))
                .containsExactlyInAnyOrder(
                        new ServiceOption(62L, "Tập đi", "tháng", new BigDecimal("800000"), BillingPeriod.MONTH),
                        new ServiceOption(63L, "Đưa đi khám", "lần", null, BillingPeriod.OCCURRENCE));
    }

    /** D yêu cầu 2026-12-19: phụ phí chăm sóc chỉ có trong danh sách khi hợp đồng ở mức Chăm sóc đặc biệt (Q-509). */
    @Test
    void serviceOptions_careSupplementsOnlyForSpecialCare() {
        var sonde = new ServiceView(
                71L, ServiceType.CARE_SUPPLEMENT, "Nuôi ăn qua sonde", "tháng", BillingPeriod.MONTH, true, null);
        when(prices.activeServicesOf(any())).thenReturn(List.of());
        when(prices.activeServicesOf(ServiceType.CARE_SUPPLEMENT)).thenReturn(List.of(sonde));
        baseVersion("{\"residenceType\":\"LONG_TERM_RESIDENTIAL\",\"careLevel\":\"REGULAR\",\"services\":[]}");
        assertThat(handler.serviceOptions(1L)).isEmpty();
        baseVersion("{\"residenceType\":\"LONG_TERM_RESIDENTIAL\",\"careLevel\":\"SPECIAL\",\"services\":[]}");
        assertThat(handler.serviceOptions(1L))
                .containsExactly(new ServiceOption(71L, "Nuôi ăn qua sonde", "tháng", null, BillingPeriod.MONTH));
    }

    @Test
    void checkOnSubmit_roomTypeWishWithoutABedIsUnmet() {
        longTermBase();
        String content = "{\"contractId\":1,\"changeTypes\":[\"BED\"],\"newValue\":{\"preferredRoomTypeId\":4}}";
        assertThat(codes(handler.checkOnSubmit(request(ApprovalStatus.DRAFT, 50, content))))
                .contains(ResidencyChangeHandler.BED_NOT_CHOSEN);
    }

    @Test
    void validateContent_sameRoomTypeIsReportedAs422() {
        longTermBase();
        when(structure.roomTypeOfBed(5L)).thenReturn(Optional.of(new RoomTypeRef(3L, "Phòng đôi")));
        String content = "{\"contractId\":1,\"changeTypes\":[\"BED\"],\"newValue\":{\"newBedId\":5}}";
        assertThatThrownBy(() -> handler.validateContent(json(content)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ResidencyChangeHandler.SAME_ROOM_TYPE));
    }

    @Test
    void validateContent_unchangedResidenceTypeIsReportedAs422() {
        longTermBase();
        String content = "{\"contractId\":1,\"changeTypes\":[\"RESIDENCE_TYPE\"],"
                + "\"newValue\":{\"residenceType\":\"LONG_TERM_RESIDENTIAL\"}}";
        assertThatThrownBy(() -> handler.validateContent(json(content)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ResidencyChangeHandler.RESIDENCE_TYPE_UNCHANGED));
    }

    @Test
    void validateContent_billingPeriodNotAllowedIsReportedAs422() {
        longTermBase();
        String content = "{\"contractId\":1,\"changeTypes\":[\"RESIDENCE_TYPE\"],"
                + "\"newValue\":{\"residenceType\":\"DAY_CARE\",\"residencyFeeBillingPeriod\":\"DAY\"}}";
        assertThatThrownBy(() -> handler.validateContent(json(content)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ResidencyFeeBillingPeriods.NOT_ALLOWED));
    }

    @Test
    void validateContent_duplicateArrivalDayIsReportedWithItsOwnCode() {
        dayCareBase("[]");
        String content = "{\"contractId\":1,\"changeTypes\":[\"ARRIVAL_SCHEDULE\"],\"newValue\":{\"arrivalSchedule\":["
                + "{\"dayOfWeek\":1,\"arrivalTime\":\"08:00\",\"departureTime\":\"12:00\"},"
                + "{\"dayOfWeek\":1,\"arrivalTime\":\"13:00\",\"departureTime\":\"17:00\"}]}}";
        assertThatThrownBy(() -> handler.validateContent(json(content)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.errorCode())
                                .isEqualTo(ResidencyChangeHandler.ARRIVAL_SCHEDULE_DUPLICATE_DAY));
    }

    @Test
    void validateContent_validDurationChangePasses() {
        longTermBase();
        String content = "{\"contractId\":1,\"changeTypes\":[\"DURATION\"],\"newValue\":{\"endDate\":\"2027-01-01\"}}";
        handler.validateContent(json(content));
    }

    // --- sửa, xem, hủy nháp ------------------------------------------------------------------------------------

    @Test
    void mayActOnDraft_requesterAlwaysMay() {
        assertThat(handler.mayActOnDraft(user, request(ApprovalStatus.DRAFT, 50, CARE_CONTENT)))
                .isTrue();
    }

    @Test
    void mayActOnDraft_officeStaffMayCompleteAFamilyMembersDraft() {
        account(60, AccountType.FAMILY_MEMBER, Set.of(Role.FAMILY_MEMBER));
        assertThat(handler.mayActOnDraft(user, request(ApprovalStatus.DRAFT, 60, CARE_CONTENT)))
                .isTrue();
    }

    @Test
    void mayActOnDraft_officeStaffMayCompleteADoctorsDraft() {
        account(60, AccountType.STAFF, Set.of(Role.DOCTOR));
        assertThat(handler.mayActOnDraft(user, request(ApprovalStatus.DRAFT, 60, CARE_CONTENT)))
                .isTrue();
    }

    @Test
    void mayActOnDraft_officeStaffMayNotTakeOverAnotherOfficeStaffsDraft() {
        account(60, AccountType.STAFF, Set.of(Role.OFFICE_STAFF));
        assertThat(handler.mayActOnDraft(user, request(ApprovalStatus.DRAFT, 60, CARE_CONTENT)))
                .isFalse();
    }

    @Test
    void mayActOnDraft_aDoctorWhoIsAlsoOfficeStaffIsNotACompletableDoctorDraft() {
        account(60, AccountType.STAFF, Set.of(Role.DOCTOR, Role.OFFICE_STAFF));
        assertThat(handler.mayActOnDraft(user, request(ApprovalStatus.DRAFT, 60, CARE_CONTENT)))
                .isFalse();
    }

    @Test
    void mayActOnDraft_requesterAccountMissingIsNotAllowed() {
        when(accounts.byId(60L)).thenReturn(Optional.empty());
        assertThat(handler.mayActOnDraft(user, request(ApprovalStatus.DRAFT, 60, CARE_CONTENT)))
                .isFalse();
    }

    @Test
    void mayActOnDraft_staffThatIsNotOfficeStaffMayNotTakeOver() {
        when(user.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));
        assertThat(handler.mayActOnDraft(user, request(ApprovalStatus.DRAFT, 60, CARE_CONTENT)))
                .isFalse();
    }

    @Test
    void mayViewDraft_officeStaffMaySeeAnyDraft() {
        account(60, AccountType.STAFF, Set.of(Role.OFFICE_STAFF));
        assertThat(handler.mayViewDraft(user, request(ApprovalStatus.DRAFT, 60, CARE_CONTENT)))
                .isTrue();
    }

    @Test
    void mayViewDraft_familyMemberAccountMaySeeOnlyItsOwn() {
        when(user.type()).thenReturn(AccountType.FAMILY_MEMBER);
        assertThat(handler.mayViewDraft(user, request(ApprovalStatus.DRAFT, 60, CARE_CONTENT)))
                .isFalse();
        assertThat(handler.mayViewDraft(user, request(ApprovalStatus.DRAFT, 50, CARE_CONTENT)))
                .isTrue();
    }

    @Test
    void mayViewDraft_managerSeesNoOneElsesDraft() {
        when(user.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));
        assertThat(handler.mayViewDraft(user, request(ApprovalStatus.DRAFT, 60, CARE_CONTENT)))
                .isFalse();
    }

    @Test
    void mayCancel_draftFollowsTheViewRule() {
        account(60, AccountType.STAFF, Set.of(Role.OFFICE_STAFF));
        assertThat(handler.mayCancel(user, request(ApprovalStatus.DRAFT, 60, CARE_CONTENT)))
                .isTrue();
    }

    @Test
    void mayCancel_Q565_doctorCancelsOnlyWhileAwaitingTheFamilyDecision() {
        account(60, AccountType.FAMILY_MEMBER, Set.of());
        when(user.type()).thenReturn(AccountType.STAFF);
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        String lowering = "{\"contractId\":1,\"changeTypes\":[\"CARE_LEVEL\"],\"newValue\":{\"careLevel\":\"BASIC\"}}";
        // Q-565: đánh giá khác mức đề nghị, Bác sĩ ghi "gia đình rút đề nghị" (hủy) lúc xác nhận đánh giá
        when(assessments.latestConfirmed(20L)).thenReturn(Optional.of(assessment(CareLevel.REGULAR)));
        assertThat(handler.mayViewDraft(user, request(ApprovalStatus.DRAFT, 60, lowering)))
                .isTrue();
        assertThat(handler.mayCancel(user, request(ApprovalStatus.DRAFT, 60, lowering)))
                .isTrue();
        // Q-561: ngoài bước đó Bác sĩ chỉ xem, không hủy nháp của người đại diện
        when(assessments.latestConfirmed(20L)).thenReturn(Optional.of(assessment(CareLevel.BASIC)));
        assertThat(handler.mayCancel(user, request(ApprovalStatus.DRAFT, 60, lowering)))
                .isFalse();
    }

    @Test
    void requestedAtFacility_Q562_onlyOfficeOrManagerRequests() {
        account(61, AccountType.STAFF, Set.of(Role.OFFICE_STAFF));
        account(62, AccountType.STAFF, Set.of(Role.NURSING_HOME_MANAGER));
        account(63, AccountType.FAMILY_MEMBER, Set.of());
        account(64, AccountType.STAFF, Set.of(Role.DOCTOR));
        account(65, AccountType.STAFF, Set.of(Role.DOCTOR, Role.OFFICE_STAFF));
        assertThat(handler.requestedAtFacility(61)).isTrue();
        assertThat(handler.requestedAtFacility(62)).isTrue();
        assertThat(handler.requestedAtFacility(63)).isFalse();
        assertThat(handler.requestedAtFacility(64)).isFalse();
        assertThat(handler.requestedAtFacility(65)).isTrue();
        assertThat(handler.requestedAtFacility(99)).isFalse();
    }

    @Test
    void mayCancel_requesterMayCancelAPendingRequest() {
        when(user.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        assertThat(handler.mayCancel(user, request(ApprovalStatus.PENDING_APPROVAL, 50, CARE_CONTENT)))
                .isTrue();
    }

    @Test
    void mayCancel_officeStaffMayCancelAnotherPersonsPendingRequest() {
        assertThat(handler.mayCancel(user, request(ApprovalStatus.PENDING_APPROVAL, 60, CARE_CONTENT)))
                .isTrue();
    }

    @Test
    void mayCancel_managerMayCancelAnotherPersonsPendingRequest() {
        when(user.roles()).thenReturn(Set.of(Role.NURSING_HOME_MANAGER));
        assertThat(handler.mayCancel(user, request(ApprovalStatus.PENDING_APPROVAL, 60, CARE_CONTENT)))
                .isTrue();
    }

    @Test
    void mayCancel_otherStaffMayNotCancelAnotherPersonsPendingRequest() {
        when(user.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        assertThat(handler.mayCancel(user, request(ApprovalStatus.PENDING_APPROVAL, 60, CARE_CONTENT)))
                .isFalse();
    }

    @Test
    void mayCancel_familyMemberMayNotCancelSomeoneElsesRequestEvenWithAStaffRole() {
        when(user.type()).thenReturn(AccountType.FAMILY_MEMBER);
        when(user.roles()).thenReturn(Set.of(Role.OFFICE_STAFF, Role.NURSING_HOME_MANAGER));
        assertThat(handler.mayCancel(user, request(ApprovalStatus.PENDING_APPROVAL, 60, CARE_CONTENT)))
                .isFalse();
    }

    // --- hằng, phạm vi, quyền ----------------------------------------------------------------------------------

    @Test
    void typeAndPermissionsDescribeTheRequestType() {
        assertThat(handler.typeCode()).isEqualTo("M02.RESIDENCY_CHANGE");
        assertThat(handler.createPermission().function()).isEqualTo(Function.RESIDENCY_CHANGE_REQUEST);
        assertThat(handler.createPermission().operation()).isEqualTo(Operation.CREATE);
        assertThat(handler.approvePermission().operation()).isEqualTo(Operation.APPROVE);
        assertThat(handler.allowReturnToDraft()).isTrue();
    }

    @Test
    void approverRoleRestriction_onlyTheManagerApproves() {
        assertThat(handler.approverRoleRestriction(request(ApprovalStatus.PENDING_APPROVAL, 50, CARE_CONTENT)))
                .contains(Set.of(Role.NURSING_HOME_MANAGER));
    }

    @Test
    void scope_knownContractUsesTheContractTarget() {
        when(contracts.find(1L)).thenReturn(Optional.of(contract()));
        Target target = handler.scope(json(CARE_CONTENT));
        assertThat(target.id()).isEqualTo("1");
        assertThat(target.residentId()).isEqualTo(20L);
    }

    @Test
    void scope_unknownContractHasNoResident() {
        when(contracts.find(1L)).thenReturn(Optional.empty());
        Target target = handler.scope(json(CARE_CONTENT));
        assertThat(target.id()).isEqualTo("1");
        assertThat(target.residentId()).isNull();
    }

    @Test
    void extendedTransitions_supersedeFromDraftPendingAndApproved() {
        var transition = handler.extendedTransitions().byCode().get(ResidencyChangeHandler.SUPERSEDE);
        assertThat(transition.from())
                .containsExactlyInAnyOrder(
                        ApprovalStatus.DRAFT, ApprovalStatus.PENDING_APPROVAL, ApprovalStatus.APPROVED);
        assertThat(transition.to()).isEqualTo(ResidencyChangeHandler.SUPERSEDED);
    }

    // --- kiểm lúc gửi duyệt, duyệt -----------------------------------------------------------------------------

    @Test
    void checkOnSubmit_contentConditionsComeBeforeConfirmation() {
        longTermBase();
        when(assessments.latestConfirmed(20L)).thenReturn(Optional.empty());
        account(50, AccountType.STAFF, Set.of(Role.OFFICE_STAFF));
        assertThat(codes(handler.checkOnSubmit(request(ApprovalStatus.DRAFT, 50, CARE_CONTENT))))
                .containsExactly(ResidencyChangeHandler.CARE_LEVEL_AWAITING_ASSESSMENT);
    }

    private void validCareRequestSetup() {
        longTermBase();
        when(assessments.latestConfirmed(20L)).thenReturn(Optional.of(assessment(CareLevel.SPECIAL)));
    }

    @Test
    void checkOnSubmit_staffRequestNeedsNoRepresentativeConfirmation() {
        // Q-557 (D chốt 2026-12-18): bỏ bước xác nhận với người đại diện, gia đình đồng ý bằng việc ký phụ lục
        validCareRequestSetup();
        account(50, AccountType.STAFF, Set.of(Role.OFFICE_STAFF));
        assertThat(handler.checkOnSubmit(request(ApprovalStatus.DRAFT, 50, CARE_CONTENT)))
                .isEmpty();
    }

    @Test
    void checkOnSubmit_doctorMayNotSubmit() {
        // BF-08 bước 1 (D chốt 2026-12-18): Bác sĩ không tự gửi duyệt, Hành chính hoàn thiện rồi gửi
        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        assertThatThrownBy(() -> handler.checkOnSubmit(request(ApprovalStatus.DRAFT, 50, CARE_CONTENT)))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void checkOnSubmit_residentDisagreementNoLongerNeedsAReason() {
        // D chốt 2026-12-18: bỏ ý kiến người cao tuổi khỏi BF-08 (Q-547, thay Q-417)
        validCareRequestSetup();
        account(50, AccountType.FAMILY_MEMBER, Set.of(Role.FAMILY_MEMBER));
        assertThat(handler.checkOnSubmit(request(ApprovalStatus.DRAFT, 50, CARE_CONTENT), Optional.empty()))
                .isEmpty();
    }

    @Test
    void checkOnSubmit_disagreementWithAReasonIsAllowed() {
        validCareRequestSetup();
        account(50, AccountType.FAMILY_MEMBER, Set.of(Role.FAMILY_MEMBER));
        assertThat(handler.checkOnSubmit(
                        request(ApprovalStatus.DRAFT, 50, CARE_CONTENT),
                        Optional.of(new com.eldercare.backend.common.Reason("Đã trao đổi với gia đình"))))
                .isEmpty();
    }

    @Test
    void checkOnSubmit_agreementOrMissingOpinionDoesNotNeedAReason() {
        validCareRequestSetup();
        account(50, AccountType.FAMILY_MEMBER, Set.of(Role.FAMILY_MEMBER));
        assertThat(handler.checkOnSubmit(request(ApprovalStatus.DRAFT, 50, CARE_CONTENT), Optional.empty()))
                .isEmpty();
        assertThat(handler.checkOnSubmit(request(ApprovalStatus.DRAFT, 50, CARE_CONTENT), Optional.empty()))
                .isEmpty();
    }

    private static ResidentOpinion opinion(ResidentOpinion.Opinion opinion, String digest) {
        return new ResidentOpinion(
                1, 7, 20, opinion, ResidentOpinion.Source.RESIDENT, null, digest, 50, Instant.EPOCH, null);
    }

    // --- ngày hiệu lực, tiền cọc, tên loại ---------------------------------------------------------------------

    @Test
    void effectiveOn_futureRequestedDateIsKept() {
        assertThat(handler.effectiveOn(request(ApprovalStatus.PENDING_APPROVAL, 50, CARE_CONTENT)))
                .isEqualTo(LocalDate.of(2026, 12, 20));
    }

    @Test
    void effectiveOn_requestedDateTodayMovesToToday() {
        ApprovalRequestView r = request(ApprovalStatus.PENDING_APPROVAL, 50, CARE_CONTENT);
        ApprovalRequestView today = new ApprovalRequestView(
                r.id(),
                r.displayCode(),
                r.type(),
                r.status(),
                r.content(),
                r.target(),
                r.requesterId(),
                r.createdAt(),
                null,
                TODAY,
                null,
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
                1);
        assertThat(handler.effectiveOn(today)).isEqualTo(TODAY);
    }

    @Test
    void effectiveOn_pastRequestedDateMovesToToday() {
        ApprovalRequestView r = request(ApprovalStatus.PENDING_APPROVAL, 50, CARE_CONTENT);
        ApprovalRequestView past = new ApprovalRequestView(
                r.id(),
                r.displayCode(),
                r.type(),
                r.status(),
                r.content(),
                r.target(),
                r.requesterId(),
                r.createdAt(),
                null,
                TODAY.minusDays(3),
                null,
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
                1);
        assertThat(handler.effectiveOn(past)).isEqualTo(TODAY);
    }

    @Test
    void deposit_noDepositRequiredIsZero() {
        assertThat(ResidencyChangeHandler.deposit(json("{\"noDepositRequired\":true,\"depositAmount\":500}")))
                .isEqualByComparingTo("0");
    }

    @Test
    void deposit_missingOrNullAmountIsZero() {
        assertThat(ResidencyChangeHandler.deposit(json("{}"))).isEqualByComparingTo("0");
        assertThat(ResidencyChangeHandler.deposit(json("{\"depositAmount\":null}")))
                .isEqualByComparingTo("0");
    }

    @Test
    void deposit_amountIsReadWhenDepositIsRequired() {
        assertThat(ResidencyChangeHandler.deposit(json("{\"noDepositRequired\":false,\"depositAmount\":1500000}")))
                .isEqualByComparingTo("1500000");
    }

    @Test
    void names_sortsTheChangeTypeNames() {
        assertThat(ResidencyChangeHandler.names(types(ChangeType.SERVICE, ChangeType.BED, ChangeType.DURATION)))
                .containsExactly("BED", "DURATION", "SERVICE");
    }

    @Test
    void typesOf_convertsNamesBack() {
        assertThat(ResidencyChangeHandler.typesOf(Set.of("BED", "SERVICE")))
                .containsExactlyInAnyOrder(ChangeType.BED, ChangeType.SERVICE);
        assertThatThrownBy(() -> ResidencyChangeHandler.typesOf(Set.of("UNKNOWN")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // --- sẵn sàng áp dụng --------------------------------------------------------------------------------------

    private static Addendum addendum(Addendum.Status status) {
        return new Addendum(
                4,
                1,
                7,
                Set.of(ChangeType.CARE_LEVEL),
                null,
                null,
                LocalDate.of(2026, 12, 20),
                status,
                null,
                Instant.EPOCH,
                1,
                true,
                null,
                null,
                null,
                null);
    }

    @Test
    void readyToApply_noAddendumMeansReady() {
        when(addenda.findByRequest(7L)).thenReturn(Optional.empty());
        assertThat(handler.readyToApply(request(ApprovalStatus.APPROVED, 50, CARE_CONTENT)))
                .isTrue();
    }

    @Test
    void readyToApply_waitingForSignatureIsNotReady() {
        when(addenda.findByRequest(7L)).thenReturn(Optional.of(addendum(Addendum.Status.PENDING_SIGNATURE)));
        assertThat(handler.readyToApply(request(ApprovalStatus.APPROVED, 50, CARE_CONTENT)))
                .isFalse();
    }

    @Test
    void readyToApply_signedAddendumIsReady() {
        when(addenda.findByRequest(7L)).thenReturn(Optional.of(addendum(Addendum.Status.PENDING_EFFECTIVE)));
        assertThat(handler.readyToApply(request(ApprovalStatus.APPROVED, 50, CARE_CONTENT)))
                .isTrue();
    }
}
