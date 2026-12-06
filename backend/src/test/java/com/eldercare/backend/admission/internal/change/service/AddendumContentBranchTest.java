package com.eldercare.backend.admission.internal.change.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.internal.change.domain.ChangeType;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent.ArrivalChange;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent.ServiceChange;
import com.eldercare.backend.admission.internal.registration.service.ExpectedStayDuration;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** FR-024, FR-042 (003), FR-001, FR-001a, FR-007 (003): nhánh dựng nội dung phụ lục và tính thời gian lưu trú dự kiến. */
class AddendumContentBranchTest {
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private static final String BASE = "{\"residenceType\":\"LONG_TERM_RESIDENTIAL\",\"roomTypeId\":1,\"bedId\":2,"
            + "\"endDate\":\"2027-01-01\",\"arrivalSchedule\":[],\"careLevel\":\"BASIC\",\"noDepositRequired\":false,"
            + "\"depositAmount\":1000000,\"services\":["
            + "{\"serviceId\":10,\"inPackage\":true,\"quantity\":1,\"customUnitPrice\":null},"
            + "{\"serviceId\":11,\"inPackage\":false,\"quantity\":2,\"customUnitPrice\":500}]}";

    private static final String DAY_CARE_BASE = "{\"residenceType\":\"DAY_CARE\",\"roomTypeId\":null,\"bedId\":null,"
            + "\"arrivalSchedule\":[{\"dayOfWeek\":1,\"date\":null,\"arrivalTime\":\"08:00\",\"departureTime\":\"16:00\"}],"
            + "\"services\":[]}";

    private static JsonNode json(String text) {
        return MAPPER.readTree(text);
    }

    /** Dịch vụ chăm sóc của mức, giá chuẩn và loại phòng của giường do bài kiểm thử đặt. */
    private static final class FakePricing implements AddendumContent.Pricing {
        Optional<Long> careService = Optional.of(900L);
        Optional<BigDecimal> price = Optional.of(new BigDecimal("100000.00"));
        Optional<Long> roomType = Optional.of(7L);

        @Override
        public Optional<Long> careServiceOf(CareLevel level) {
            return careService;
        }

        @Override
        public Optional<BigDecimal> unitPrice(long serviceId) {
            return price;
        }

        @Override
        public boolean isCareService(long serviceId) {
            return serviceId == 10;
        }

        @Override
        public Optional<Long> roomTypeOfBed(long bedId) {
            return roomType;
        }
    }

    private static ResidencyChangeContent change(
            Set<ChangeType> types,
            ResidenceType residenceType,
            BillingPeriod period,
            CareLevel careLevel,
            List<ServiceChange> services,
            LocalDate endDate,
            Long bed,
            List<ArrivalChange> schedule,
            Boolean noDeposit,
            Long deposit) {
        return new ResidencyChangeContent(
                7, types, residenceType, period, careLevel, services, endDate, bed, schedule, noDeposit, deposit, null);
    }

    private static ResidencyChangeContent only(Set<ChangeType> types) {
        return change(types, null, null, null, List.of(), null, null, List.of(), null, null);
    }

    private static AddendumContent.Built build(String base, ResidencyChangeContent change, FakePricing pricing) {
        return AddendumContent.build(json(base), change, pricing);
    }

    // ---- đổi loại lưu trú -----------------------------------------------------------------------------------------

    @Test
    void build_toShortTermStaysSetsTheTypeBillingPeriodAndEndDate() {
        var change = change(
                Set.of(ChangeType.RESIDENCE_TYPE),
                ResidenceType.SHORT_TERM_RESIDENTIAL,
                BillingPeriod.DAY,
                null,
                List.of(),
                LocalDate.of(2027, 2, 1),
                null,
                List.of(),
                null,
                null);

        var built = build(BASE, change, new FakePricing());

        assertThat(built.content().get("residenceType").asString()).isEqualTo("SHORT_TERM_RESIDENTIAL");
        assertThat(built.content().get("residencyFeeBillingPeriod").asString()).isEqualTo("DAY");
        assertThat(built.content().get("endDate").asString()).isEqualTo("2027-02-01");
        assertThat(built.before().get("endDate").asString()).isEqualTo("2027-01-01");
        assertThat(built.before().get("residenceType").asString()).isEqualTo("LONG_TERM_RESIDENTIAL");
        assertThat(built.before().get("residencyFeeBillingPeriod").isNull()).isTrue();
    }

    @Test
    void build_toLongTermWithoutADateLeavesTheEndDateAndTheSameTypeLeavesNoDiff() {
        var longTerm = change(
                Set.of(ChangeType.RESIDENCE_TYPE),
                ResidenceType.LONG_TERM_RESIDENTIAL,
                null,
                null,
                List.of(),
                null,
                null,
                List.of(),
                null,
                null);

        var built = build(BASE, longTerm, new FakePricing());

        assertThat(built.before().size()).isZero();
        assertThat(built.after().size()).isZero();
        assertThat(built.content().get("endDate").asString()).isEqualTo("2027-01-01");
        var shortWithoutDate = change(
                Set.of(ChangeType.RESIDENCE_TYPE),
                ResidenceType.SHORT_TERM_RESIDENTIAL,
                null,
                null,
                List.of(),
                null,
                null,
                List.of(),
                null,
                null);
        assertThat(build(BASE, shortWithoutDate, new FakePricing())
                        .content()
                        .get("endDate")
                        .asString())
                .isEqualTo("2027-01-01");
    }

    @Test
    void build_toDayCareClearsTheBedAndTakesTheScheduleWhenGiven() {
        var schedule = List.of(new ArrivalChange(2, null, LocalTime.of(9, 0), LocalTime.of(15, 0)));
        var withSchedule = change(
                Set.of(ChangeType.RESIDENCE_TYPE),
                ResidenceType.DAY_CARE,
                null,
                null,
                List.of(),
                null,
                null,
                schedule,
                null,
                null);
        var withoutSchedule = change(
                Set.of(ChangeType.RESIDENCE_TYPE),
                ResidenceType.DAY_CARE,
                null,
                null,
                List.of(),
                null,
                null,
                List.of(),
                null,
                null);

        var a = build(BASE, withSchedule, new FakePricing());
        var b = build(BASE, withoutSchedule, new FakePricing());

        assertThat(a.content().get("bedId").isNull()).isTrue();
        assertThat(a.content().get("roomTypeId").isNull()).isTrue();
        assertThat(a.content().get("arrivalSchedule")).hasSize(1);
        assertThat(a.content().get("arrivalSchedule").get(0).get("arrivalTime").asString())
                .isEqualTo("09:00");
        assertThat(b.content().get("arrivalSchedule")).isEmpty();
    }

    @Test
    void build_fromDayCareToResidentialTakesTheNewBedAndDropsTheSchedule() {
        var withBed = change(
                Set.of(ChangeType.RESIDENCE_TYPE, ChangeType.BED),
                ResidenceType.LONG_TERM_RESIDENTIAL,
                null,
                null,
                List.of(),
                null,
                30L,
                List.of(),
                null,
                null);
        var withoutBed = change(
                Set.of(ChangeType.RESIDENCE_TYPE),
                ResidenceType.LONG_TERM_RESIDENTIAL,
                null,
                null,
                List.of(),
                null,
                null,
                List.of(),
                null,
                null);

        var a = build(DAY_CARE_BASE, withBed, new FakePricing());
        var b = build(DAY_CARE_BASE, withoutBed, new FakePricing());

        assertThat(a.content().get("bedId").asLong()).isEqualTo(30);
        assertThat(a.content().get("roomTypeId").asLong()).isEqualTo(7);
        assertThat(a.content().get("arrivalSchedule")).isEmpty();
        assertThat(b.content().get("bedId").isNull()).isTrue();
        assertThat(b.content().get("arrivalSchedule")).isEmpty();
    }

    // ---- thời hạn, giường, lịch đến ---------------------------------------------------------------------------------

    @Test
    void build_durationBedAndScheduleReplaceTheirFields() {
        var pricing = new FakePricing();
        pricing.roomType = Optional.empty();
        var schedule = List.of(
                new ArrivalChange(3, null, LocalTime.of(9, 0), LocalTime.of(10, 0)),
                new ArrivalChange(1, null, LocalTime.of(10, 0), LocalTime.of(11, 0)),
                new ArrivalChange(1, null, LocalTime.of(8, 0), LocalTime.of(9, 0)),
                new ArrivalChange(null, LocalDate.of(2027, 1, 5), LocalTime.of(8, 0), LocalTime.of(9, 0)),
                new ArrivalChange(null, LocalDate.of(2027, 1, 4), LocalTime.of(8, 0), LocalTime.of(9, 0)));
        var change = change(
                Set.of(ChangeType.DURATION, ChangeType.BED, ChangeType.ARRIVAL_SCHEDULE),
                null,
                null,
                null,
                List.of(),
                LocalDate.of(2027, 6, 30),
                44L,
                schedule,
                null,
                null);

        var built = build(BASE, change, pricing);

        assertThat(built.content().get("endDate").asString()).isEqualTo("2027-06-30");
        assertThat(built.content().get("bedId").asLong()).isEqualTo(44);
        // không biết loại phòng của giường mới thì giữ loại phòng cũ
        assertThat(built.content().get("roomTypeId").asLong()).isEqualTo(1);
        var lines = built.content().get("arrivalSchedule");
        assertThat(lines).hasSize(5);
        // ngày thuần (không thứ) trước, rồi theo thứ, cùng thứ theo giờ đến
        assertThat(lines.get(0).get("date").asString()).isEqualTo("2027-01-04");
        assertThat(lines.get(1).get("date").asString()).isEqualTo("2027-01-05");
        assertThat(lines.get(2).get("arrivalTime").asString()).isEqualTo("08:00");
        assertThat(lines.get(3).get("arrivalTime").asString()).isEqualTo("10:00");
        assertThat(lines.get(4).get("dayOfWeek").asInt()).isEqualTo(3);
    }

    // ---- khoản cọc -------------------------------------------------------------------------------------------------

    @Test
    void build_depositChangesFollowTheFlagAndTheAmount() {
        var noDeposit = change(Set.of(ChangeType.BED), null, null, null, List.of(), null, 2L, List.of(), true, null);
        var amountOnly =
                change(Set.of(ChangeType.BED), null, null, null, List.of(), null, 2L, List.of(), null, 2500000L);
        var explicit =
                change(Set.of(ChangeType.BED), null, null, null, List.of(), null, 2L, List.of(), false, 3000000L);
        var same = change(Set.of(ChangeType.BED), null, null, null, List.of(), null, 2L, List.of(), null, 1000000L);
        var none = change(Set.of(ChangeType.BED), null, null, null, List.of(), null, 2L, List.of(), null, null);

        var a = build(BASE, noDeposit, new FakePricing());
        var b = build(
                BASE.replace("\"noDepositRequired\":false", "\"noDepositRequired\":true"),
                amountOnly,
                new FakePricing());
        var c = build(BASE, explicit, new FakePricing());
        var d = build(BASE, same, new FakePricing());
        var e = build(BASE, none, new FakePricing());

        assertThat(a.content().get("noDepositRequired").asBoolean()).isTrue();
        assertThat(a.content().get("depositAmount").isNull()).isTrue();
        // nêu số tiền mà không nêu cờ thì hợp đồng nay yêu cầu cọc
        assertThat(b.content().get("noDepositRequired").asBoolean()).isFalse();
        assertThat(b.content().get("depositAmount").asLong()).isEqualTo(2500000);
        assertThat(c.after().get("depositAmount").asLong()).isEqualTo(3000000);
        // cùng giá trị thì không ghi vào bản khác biệt
        assertThat(d.after().has("depositAmount")).isFalse();
        assertThat(e.after().has("noDepositRequired")).isFalse();
        assertThat(e.after().has("depositAmount")).isFalse();
    }

    // ---- mức chăm sóc và dịch vụ -----------------------------------------------------------------------------------

    @Test
    void build_careLevelSwapsTheCareServiceAndRecordsThePrice() {
        var change = change(
                Set.of(ChangeType.CARE_LEVEL),
                null,
                null,
                CareLevel.SPECIAL,
                List.of(),
                null,
                null,
                List.of(),
                null,
                null);

        var built = build(BASE, change, new FakePricing());

        assertThat(built.content().get("careLevel").asString()).isEqualTo("SPECIAL");
        var services = built.content().get("services");
        assertThat(services).hasSize(2);
        assertThat(services.get(0).get("serviceId").asLong()).isEqualTo(11);
        assertThat(services.get(1).get("serviceId").asLong()).isEqualTo(900);
        assertThat(services.get(1).get("inPackage").asBoolean()).isTrue();
        assertThat(services.get(1).get("recordedUnitPrice").asLong()).isEqualTo(100000);
        assertThat(built.before().get("services")).hasSize(1);
        assertThat(built.before().get("services").get(0).get("serviceId").asLong())
                .isEqualTo(10);
        assertThat(built.after().get("services")).hasSize(1);
    }

    @Test
    void build_careLevelWithADecimalOrMissingPriceAndAMissingCareService() {
        var change = change(
                Set.of(ChangeType.CARE_LEVEL),
                null,
                null,
                CareLevel.REGULAR,
                List.of(),
                null,
                null,
                List.of(),
                null,
                null);
        var decimal = new FakePricing();
        decimal.price = Optional.of(new BigDecimal("100000.50"));
        var missing = new FakePricing();
        missing.price = Optional.empty();
        var noService = new FakePricing();
        noService.careService = Optional.empty();

        assertThat(build(BASE, change, decimal)
                        .content()
                        .get("services")
                        .get(1)
                        .get("recordedUnitPrice")
                        .decimalValue())
                .isEqualByComparingTo("100000.50");
        assertThat(build(BASE, change, missing)
                        .content()
                        .get("services")
                        .get(1)
                        .get("recordedUnitPrice")
                        .isNull())
                .isTrue();
        assertThatThrownBy(() -> build(BASE, change, noService)).isInstanceOf(java.util.NoSuchElementException.class);
    }

    @Test
    void build_serviceLinesAreRemovedAddedAndKeptSortedWithThePackageFlagFromTheContract() {
        var lines = List.of(
                new ServiceChange(11, ServiceChange.Action.REMOVE, false, 1, null),
                new ServiceChange(30, ServiceChange.Action.ADD, true, 2.50, 800L),
                new ServiceChange(5, ServiceChange.Action.ADD, false, 1, null),
                new ServiceChange(10, ServiceChange.Action.ADD, false, 3, null));
        var change = change(Set.of(ChangeType.SERVICE), null, null, null, lines, null, null, List.of(), null, null);

        var built = build(BASE, change, new FakePricing());

        var services = built.content().get("services");
        // còn lại: 10 (giữ nguyên dòng cũ rồi thêm dòng 10 mới), 5, 30 sắp theo mã
        assertThat(services).hasSize(4);
        assertThat(services.get(0).get("serviceId").asLong()).isEqualTo(5);
        assertThat(services.get(1).get("serviceId").asLong()).isEqualTo(10);
        assertThat(services.get(2).get("serviceId").asLong()).isEqualTo(10);
        assertThat(services.get(3).get("serviceId").asLong()).isEqualTo(30);
        var thirty = services.get(3);
        assertThat(thirty.get("quantity").decimalValue()).isEqualByComparingTo("2.5");
        assertThat(thirty.get("customUnitPrice").asLong()).isEqualTo(800);
        assertThat(thirty.get("recordedUnitPrice").asLong()).isEqualTo(800);
        // dấu thuộc gói theo hợp đồng hiện hành, bỏ qua dấu người lập gửi
        assertThat(thirty.get("inPackage").asBoolean()).isFalse();
        var five = services.get(0);
        assertThat(five.get("customUnitPrice").isNull()).isTrue();
        assertThat(five.get("recordedUnitPrice").asLong()).isEqualTo(100000);
        assertThat(built.before().get("services")).hasSize(1);
        assertThat(built.after().get("services")).hasSize(3);
        assertThat(built.after().get("services").get(0).has("recordedUnitPrice"))
                .isFalse();
    }

    // ---- thời gian lưu trú dự kiến
    // -----------------------------------------------------------------------------------

    private static ExpectedStayDuration.StayPeriod stay(String start, String end) {
        return new ExpectedStayDuration.StayPeriod(LocalDate.parse(start), end == null ? null : LocalDate.parse(end));
    }

    @Test
    void stayDuration_aContinuousChainStartsAtTheFirstContract() {
        var result = ExpectedStayDuration.of(
                List.of(stay("2026-04-01", "2026-06-30"), stay("2026-01-01", "2026-03-31")), null);

        assertThat(result.from()).isEqualTo(LocalDate.of(2026, 1, 1));
        assertThat(result.to()).isEqualTo(LocalDate.of(2026, 6, 30));
        assertThat(result.days()).hasValue(181);
    }

    @Test
    void stayDuration_aGapRestartsTheChainAndAnOpenEndIsUnlimited() {
        var result = ExpectedStayDuration.of(List.of(stay("2026-01-01", "2026-02-28"), stay("2026-04-01", null)), null);

        assertThat(result.from()).isEqualTo(LocalDate.of(2026, 4, 1));
        assertThat(result.to()).isNull();
        assertThat(result.days()).isEmpty();
    }

    @Test
    void stayDuration_overlappingOrEndlessContractsBeforeAnotherAreRejected() {
        assertThatThrownBy(() -> ExpectedStayDuration.of(List.of(), null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ExpectedStayDuration.of(
                        List.of(stay("2026-01-01", "2026-03-31"), stay("2026-03-31", "2026-05-01")), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("chồng");
        assertThatThrownBy(() -> ExpectedStayDuration.of(
                        List.of(stay("2026-01-01", null), stay("2026-05-01", "2026-06-01")), null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void stayDuration_theResidentialStartCountsOnlyWhenLaterThanTheChainStartAndNotAfterTheEnd() {
        var contracts = List.of(stay("2026-01-01", "2026-12-31"));

        assertThat(ExpectedStayDuration.of(contracts, LocalDate.of(2026, 7, 1)).from())
                .isEqualTo(LocalDate.of(2026, 7, 1));
        assertThat(ExpectedStayDuration.of(contracts, LocalDate.of(2025, 7, 1)).from())
                .isEqualTo(LocalDate.of(2026, 1, 1));
        assertThat(ExpectedStayDuration.of(contracts, LocalDate.of(2026, 12, 31))
                        .days())
                .hasValue(1);
        assertThatThrownBy(() -> ExpectedStayDuration.of(contracts, LocalDate.of(2027, 1, 1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(ExpectedStayDuration.of(List.of(stay("2026-01-01", null)), LocalDate.of(2030, 1, 1))
                        .from())
                .isEqualTo(LocalDate.of(2030, 1, 1));
    }

    @Test
    void stayPeriod_needsAStartAndAnEndNotBeforeIt() {
        assertThatThrownBy(() -> new ExpectedStayDuration.StayPeriod(null, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> stay("2026-02-01", "2026-01-31")).isInstanceOf(IllegalArgumentException.class);
        assertThat(stay("2026-02-01", "2026-02-01").end()).isEqualTo(LocalDate.of(2026, 2, 1));
    }
}
