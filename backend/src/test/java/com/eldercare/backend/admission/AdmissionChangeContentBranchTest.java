package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.admission.api.dto.BillingPeriod;
import com.eldercare.backend.admission.internal.change.domain.ChangeType;
import com.eldercare.backend.admission.internal.change.domain.RepresentativeConfirmation;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeDigest;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.resident.api.dto.CareLevel;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** FR-041, FR-043a (003): nhánh đọc nội dung yêu cầu thay đổi lưu trú, xác nhận người đại diện và dấu nội dung. */
class AdmissionChangeContentBranchTest {
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private static JsonNode json(String text) {
        return MAPPER.readTree(text);
    }

    private static ResidencyChangeContent parse(String types, String newValue) {
        return ResidencyChangeContent.parse(
                json("{\"contractId\":7,\"changeTypes\":" + types + ",\"newValue\":" + newValue + "}"));
    }

    private static void rejects(String text, String message) {
        assertThatThrownBy(() -> ResidencyChangeContent.parse(json(text)))
                .isInstanceOf(InvalidValueException.class)
                .hasMessageContaining(message);
    }

    private static void rejects(String types, String newValue, String message) {
        assertThatThrownBy(() -> parse(types, newValue))
                .isInstanceOf(InvalidValueException.class)
                .hasMessageContaining(message);
    }

    // ---- khung nội dung ------------------------------------------------------------------------------------------

    @Test
    void parse_theContentMustBeAnObjectWithContractTypesAndNewValue() {
        assertThatThrownBy(() -> ResidencyChangeContent.parse(null)).isInstanceOf(InvalidValueException.class);
        rejects("[]", "phải là object");
        rejects("{\"changeTypes\":[\"BED\"],\"newValue\":{}}", "contractId");
        rejects("{\"contractId\":\"7\",\"changeTypes\":[\"BED\"],\"newValue\":{}}", "contractId");
        rejects("{\"contractId\":0,\"changeTypes\":[\"BED\"],\"newValue\":{}}", "contractId");
        rejects("{\"contractId\":7,\"newValue\":{}}", "changeTypes");
        rejects("{\"contractId\":7,\"changeTypes\":\"BED\",\"newValue\":{}}", "changeTypes");
        rejects("{\"contractId\":7,\"changeTypes\":[],\"newValue\":{}}", "changeTypes");
        rejects("{\"contractId\":7,\"changeTypes\":[\"UNKNOWN\"],\"newValue\":{}}", "UNKNOWN");
        rejects("{\"contractId\":7,\"changeTypes\":[\"BED\"]}", "newValue");
        rejects("{\"contractId\":7,\"changeTypes\":[\"BED\"],\"newValue\":[]}", "newValue");
    }

    // ---- từng loại thay đổi ---------------------------------------------------------------------------------------

    @Test
    void parse_residenceTypeAndOptionalBillingPeriod() {
        var plain = parse("[\"RESIDENCE_TYPE\"]", "{\"residenceType\":\"DAY_CARE\"}");
        var withPeriod = parse(
                "[\"RESIDENCE_TYPE\"]",
                "{\"residenceType\":\"LONG_TERM_RESIDENTIAL\",\"residencyFeeBillingPeriod\":\"MONTH\"}");

        assertThat(plain.residenceType()).isEqualTo(ResidenceType.DAY_CARE);
        assertThat(plain.residencyFeeBillingPeriod()).isNull();
        assertThat(withPeriod.residencyFeeBillingPeriod()).isEqualTo(BillingPeriod.MONTH);
        rejects("[\"RESIDENCE_TYPE\"]", "{}", "residenceType");
        rejects("[\"RESIDENCE_TYPE\"]", "{\"residenceType\":\"HOTEL\"}", "residenceType");
        rejects(
                "[\"RESIDENCE_TYPE\"]",
                "{\"residenceType\":\"DAY_CARE\",\"residencyFeeBillingPeriod\":\"WEEK\"}",
                "residencyFeeBillingPeriod");
    }

    @Test
    void parse_careLevelMustBeKnown() {
        assertThat(parse("[\"CARE_LEVEL\"]", "{\"careLevel\":\"SPECIAL\"}").careLevel())
                .isEqualTo(CareLevel.SPECIAL);
        rejects("[\"CARE_LEVEL\"]", "{\"careLevel\":\"HIGH\"}", "careLevel");
    }

    @Test
    void parse_serviceLinesAreAddOrRemoveWithoutDuplicates() {
        var content = parse(
                "[\"SERVICE\"]",
                "{\"services\":[{\"serviceId\":3,\"action\":\"ADD\",\"inPackage\":true,\"quantity\":2.5,\"customUnitPrice\":1000},"
                        + "{\"serviceId\":4,\"action\":\"REMOVE\"}]}");

        assertThat(content.services()).hasSize(2);
        assertThat(content.services().get(0).inPackage()).isTrue();
        assertThat(content.services().get(0).quantity()).isEqualTo(2.5);
        assertThat(content.services().get(0).customUnitPrice()).isEqualTo(1000L);
        assertThat(content.services().get(1).quantity()).isEqualTo(1.0);
        assertThat(content.services().get(1).customUnitPrice()).isNull();

        rejects("[\"SERVICE\"]", "{}", "services");
        rejects("[\"SERVICE\"]", "{\"services\":[]}", "services");
        rejects("[\"SERVICE\"]", "{\"services\":[{\"action\":\"ADD\"}]}", "serviceId");
        rejects("[\"SERVICE\"]", "{\"services\":[{\"serviceId\":-1,\"action\":\"ADD\"}]}", "serviceId");
        rejects(
                "[\"SERVICE\"]",
                "{\"services\":[{\"serviceId\":3,\"action\":\"ADD\"},{\"serviceId\":3,\"action\":\"REMOVE\"}]}",
                "hai lần");
        rejects("[\"SERVICE\"]", "{\"services\":[{\"serviceId\":3,\"action\":\"CHANGE\"}]}", "action");
        rejects("[\"SERVICE\"]", "{\"services\":[{\"serviceId\":3,\"action\":\"ADD\",\"quantity\":0}]}", "quantity");
        rejects(
                "[\"SERVICE\"]",
                "{\"services\":[{\"serviceId\":3,\"action\":\"ADD\",\"customUnitPrice\":-1}]}",
                "customUnitPrice");
        rejects(
                "[\"SERVICE\"]",
                "{\"services\":[{\"serviceId\":3,\"action\":\"ADD\",\"customUnitPrice\":1.5}]}",
                "customUnitPrice");
    }

    @Test
    void parse_aRemoveLineMayHaveZeroQuantity() {
        var content = parse("[\"SERVICE\"]", "{\"services\":[{\"serviceId\":3,\"action\":\"REMOVE\",\"quantity\":0}]}");

        assertThat(content.services().get(0).quantity()).isZero();
    }

    @Test
    void parse_durationNeedsAValidEndDate() {
        assertThat(parse("[\"DURATION\"]", "{\"endDate\":\"2027-03-01\"}").endDate())
                .isEqualTo(LocalDate.of(2027, 3, 1));
        rejects("[\"DURATION\"]", "{}", "endDate");
        rejects("[\"DURATION\"]", "{\"endDate\":null}", "endDate");
        rejects("[\"DURATION\"]", "{\"endDate\":\"01/03/2027\"}", "yyyy-MM-dd");
        // không có loại DURATION thì ngày kết thúc không bắt buộc
        assertThat(parse("[\"CARE_LEVEL\"]", "{\"careLevel\":\"BASIC\"}").endDate())
                .isNull();
    }

    @Test
    void parse_bedNeedsAPositiveId() {
        assertThat(parse("[\"BED\"]", "{\"newBedId\":12}").newBedId()).isEqualTo(12L);
        rejects("[\"BED\"]", "{}", "newBedId");
        rejects("[\"BED\"]", "{\"newBedId\":null}", "newBedId");
        rejects("[\"BED\"]", "{\"newBedId\":0}", "newBedId");
        rejects("[\"BED\"]", "{\"newBedId\":\"12\"}", "newBedId");
    }

    @Test
    void parse_arrivalScheduleLinesAreWeeklyOrDatedWithSameDayTimes() {
        var content = parse(
                "[\"ARRIVAL_SCHEDULE\"]",
                "{\"arrivalSchedule\":[{\"dayOfWeek\":1,\"arrivalTime\":\"08:00\",\"departureTime\":\"16:00\"},"
                        + "{\"date\":\"2027-01-05\",\"arrivalTime\":\"09:00\",\"departureTime\":\"11:30\"}]}");

        assertThat(content.arrivalSchedule()).hasSize(2);
        assertThat(content.arrivalSchedule().get(0).dayOfWeek()).isEqualTo(1);
        assertThat(content.arrivalSchedule().get(0).date()).isNull();
        assertThat(content.arrivalSchedule().get(1).date()).isEqualTo(LocalDate.of(2027, 1, 5));
        assertThat(content.arrivalSchedule().get(1).departureTime()).isEqualTo(LocalTime.of(11, 30));

        rejects("[\"ARRIVAL_SCHEDULE\"]", "{}", "arrivalSchedule");
        rejects("[\"ARRIVAL_SCHEDULE\"]", "{\"arrivalSchedule\":null}", "arrivalSchedule");
        rejects("[\"ARRIVAL_SCHEDULE\"]", "{\"arrivalSchedule\":[]}", "arrivalSchedule");
        rejects("[\"ARRIVAL_SCHEDULE\"]", "{\"arrivalSchedule\":\"x\"}", "arrivalSchedule");
        rejects(
                "[\"ARRIVAL_SCHEDULE\"]",
                "{\"arrivalSchedule\":[{\"dayOfWeek\":1,\"date\":\"2027-01-05\",\"arrivalTime\":\"08:00\",\"departureTime\":\"09:00\"}]}",
                "đúng một");
        rejects(
                "[\"ARRIVAL_SCHEDULE\"]",
                "{\"arrivalSchedule\":[{\"arrivalTime\":\"08:00\",\"departureTime\":\"09:00\"}]}",
                "đúng một");
        rejects(
                "[\"ARRIVAL_SCHEDULE\"]",
                "{\"arrivalSchedule\":[{\"dayOfWeek\":0,\"arrivalTime\":\"08:00\",\"departureTime\":\"09:00\"}]}",
                "dayOfWeek");
        rejects(
                "[\"ARRIVAL_SCHEDULE\"]",
                "{\"arrivalSchedule\":[{\"dayOfWeek\":8,\"arrivalTime\":\"08:00\",\"departureTime\":\"09:00\"}]}",
                "dayOfWeek");
        rejects(
                "[\"ARRIVAL_SCHEDULE\"]",
                "{\"arrivalSchedule\":[{\"dayOfWeek\":2,\"arrivalTime\":\"8h\",\"departureTime\":\"09:00\"}]}",
                "arrivalTime");
        rejects(
                "[\"ARRIVAL_SCHEDULE\"]",
                "{\"arrivalSchedule\":[{\"dayOfWeek\":2,\"arrivalTime\":\"09:00\",\"departureTime\":\"09:00\"}]}",
                "không qua đêm");
    }

    @Test
    void parse_aScheduleGivenWithoutTheTypeIsStillCheckedButMayBeEmpty() {
        var empty = parse("[\"CARE_LEVEL\"]", "{\"careLevel\":\"BASIC\",\"arrivalSchedule\":[]}");

        assertThat(empty.arrivalSchedule()).isEmpty();
        rejects("[\"CARE_LEVEL\"]", "{\"careLevel\":\"BASIC\",\"arrivalSchedule\":\"x\"}", "arrivalSchedule");
    }

    @Test
    void parse_depositChangesAreCheckedTogether() {
        var none = parse("[\"CARE_LEVEL\"]", "{\"careLevel\":\"BASIC\",\"noDepositRequired\":true}");
        var amount = parse("[\"CARE_LEVEL\"]", "{\"careLevel\":\"BASIC\",\"depositAmount\":5000000}");
        var untouched = parse("[\"CARE_LEVEL\"]", "{\"careLevel\":\"BASIC\"}");
        var requiredWithAmount =
                parse("[\"CARE_LEVEL\"]", "{\"careLevel\":\"BASIC\",\"noDepositRequired\":false,\"depositAmount\":0}");

        assertThat(none.noDepositRequired()).isTrue();
        assertThat(none.changesDeposit()).isTrue();
        assertThat(amount.depositAmount()).isEqualTo(5000000L);
        assertThat(amount.changesDeposit()).isTrue();
        assertThat(untouched.changesDeposit()).isFalse();
        assertThat(requiredWithAmount.depositAmount()).isZero();

        rejects("[\"CARE_LEVEL\"]", "{\"careLevel\":\"BASIC\",\"noDepositRequired\":\"yes\"}", "true hoặc false");
        rejects("[\"CARE_LEVEL\"]", "{\"careLevel\":\"BASIC\",\"depositAmount\":-1}", "depositAmount");
        rejects("[\"CARE_LEVEL\"]", "{\"careLevel\":\"BASIC\",\"depositAmount\":1.5}", "depositAmount");
        rejects(
                "[\"CARE_LEVEL\"]",
                "{\"careLevel\":\"BASIC\",\"noDepositRequired\":true,\"depositAmount\":100}",
                "vừa không yêu cầu cọc");
    }

    @Test
    void parse_theReferenceIsAnAssessmentOrABedTransferOrder() {
        var assessment = ResidencyChangeContent.parse(
                json(
                        "{\"contractId\":7,\"changeTypes\":[\"BED\"],\"newValue\":{\"newBedId\":3},\"reference\":{\"type\":\"ASSESSMENT\",\"id\":9}}"));
        var nullReference = ResidencyChangeContent.parse(
                json("{\"contractId\":7,\"changeTypes\":[\"BED\"],\"newValue\":{\"newBedId\":3},\"reference\":null}"));

        assertThat(assessment.reference().path("id").asLong()).isEqualTo(9);
        assertThat(nullReference.reference()).isNull();
        rejects(
                "{\"contractId\":7,\"changeTypes\":[\"BED\"],\"newValue\":{\"newBedId\":3},\"reference\":{\"type\":\"OTHER\",\"id\":9}}",
                "reference.type");
        rejects(
                "{\"contractId\":7,\"changeTypes\":[\"BED\"],\"newValue\":{\"newBedId\":3},\"reference\":{\"type\":\"ASSESSMENT\"}}",
                "reference.id");
        rejects(
                "{\"contractId\":7,\"changeTypes\":[\"BED\"],\"newValue\":{\"newBedId\":3},\"reference\":{\"type\":\"ASSESSMENT\",\"id\":0}}",
                "reference.id");
    }

    // ---- hàm đọc trạng thái --------------------------------------------------------------------------------------

    private static ResidencyChangeContent content(
            Set<ChangeType> types, ResidenceType residenceType, Long bed, String reference) {
        return new ResidencyChangeContent(
                7,
                types,
                residenceType,
                null,
                null,
                java.util.List.of(),
                null,
                bed,
                java.util.List.of(),
                null,
                null,
                reference == null ? null : json(reference));
    }

    @Test
    void urgentTransfer_needsABedChangeAndATransferOrderReference() {
        var transfer = content(Set.of(ChangeType.BED), null, 3L, "{\"type\":\"BED_TRANSFER_ORDER\",\"id\":55}");
        var noReference = content(Set.of(ChangeType.BED), null, 3L, null);
        var notBed = content(Set.of(ChangeType.CARE_LEVEL), null, null, "{\"type\":\"BED_TRANSFER_ORDER\",\"id\":55}");
        var assessment = content(Set.of(ChangeType.BED), null, 3L, "{\"type\":\"ASSESSMENT\",\"id\":55}");

        assertThat(transfer.urgentTransferAllocationId()).isEqualTo(55L);
        assertThat(transfer.afterUrgentTransfer()).isTrue();
        assertThat(noReference.urgentTransferAllocationId()).isNull();
        assertThat(notBed.afterUrgentTransfer()).isFalse();
        assertThat(assessment.afterUrgentTransfer()).isFalse();
    }

    @Test
    void firstBed_onlyWhenADayCareResidentMovesToResidentialWithABed() {
        var types = Set.of(ChangeType.RESIDENCE_TYPE, ChangeType.BED);
        var move = content(types, ResidenceType.LONG_TERM_RESIDENTIAL, 3L, null);

        assertThat(move.firstBed(ResidenceType.DAY_CARE)).isTrue();
        assertThat(move.firstBed(ResidenceType.SHORT_TERM_RESIDENTIAL)).isFalse();
        assertThat(content(types, ResidenceType.DAY_CARE, 3L, null).firstBed(ResidenceType.DAY_CARE))
                .isFalse();
        assertThat(content(types, ResidenceType.LONG_TERM_RESIDENTIAL, null, null)
                        .firstBed(ResidenceType.DAY_CARE))
                .isFalse();
        assertThat(content(Set.of(ChangeType.BED), ResidenceType.LONG_TERM_RESIDENTIAL, 3L, null)
                        .firstBed(ResidenceType.DAY_CARE))
                .isFalse();
        assertThat(move.has(ChangeType.BED)).isTrue();
        assertThat(move.has(ChangeType.DURATION)).isFalse();
    }

    // ---- xác nhận của người đại diện ------------------------------------------------------------------------------

    private static RepresentativeConfirmation confirmation(String body) {
        return RepresentativeConfirmation.of(json("{\"representativeConfirmation\":" + body + "}"))
                .orElseThrow();
    }

    private static void confirmationRejects(String body, String message) {
        assertThatThrownBy(() -> RepresentativeConfirmation.of(json("{\"representativeConfirmation\":" + body + "}")))
                .isInstanceOf(InvalidValueException.class)
                .hasMessageContaining(message);
    }

    @Test
    void confirmation_isEmptyWhenTheFieldIsAbsent() {
        assertThat(RepresentativeConfirmation.of(null)).isEmpty();
        assertThat(RepresentativeConfirmation.of(json("{}"))).isEmpty();
        assertThat(RepresentativeConfirmation.of(json("{\"representativeConfirmation\":null}")))
                .isEmpty();
    }

    @Test
    void confirmation_wrongShapeIsRejected() {
        confirmationRejects("\"x\"", "phải là object");
        confirmationRejects("{\"method\":\"FAX\",\"confirmedOn\":\"2026-11-01\",\"evidenceFileId\":4}", "method");
        confirmationRejects("{\"method\":\"PHONE\",\"confirmedOn\":\"hôm qua\",\"evidenceFileId\":4}", "confirmedOn");
        confirmationRejects(
                "{\"method\":\"PHONE\",\"confirmedOn\":\"2026-11-01\",\"evidenceFileId\":\"4\"}", "evidenceFileId");
        confirmationRejects(
                "{\"method\":\"PHONE\",\"confirmedOn\":\"2026-11-01\",\"evidenceFileId\":0}", "evidenceFileId");
        confirmationRejects(
                "{\"method\":\"PHONE\",\"confirmedOn\":\"2026-11-01\",\"evidenceFileId\":4,\"note\":\""
                        + "x".repeat(501) + "\"}",
                "tối đa");
    }

    @Test
    void confirmation_withoutEvidenceOrMethodIsInPersonWithoutAFile() {
        // Q-549: bằng chứng không còn bắt buộc; thiếu cách xác nhận thì là gặp trực tiếp
        var c = confirmation("{\"confirmedOn\":\"2026-11-01\"}");
        assertThat(c.method()).isEqualTo(RepresentativeConfirmation.Method.IN_PERSON);
        assertThat(c.evidenceFileId()).isNull();
        assertThat(c.toJson().has("evidenceFileId")).isFalse();
    }

    @Test
    void confirmation_readsOptionalFieldsAndTrimsTheNote() {
        var minimal = confirmation("{\"method\":\"MESSAGE\",\"confirmedOn\":\"2026-11-01\",\"evidenceFileId\":4}");
        var full = confirmation(
                "{\"method\":\"IN_PERSON\",\"confirmedOn\":\"2026-11-01\",\"evidenceFileId\":4,"
                        + "\"representativeFamilyMemberId\":8,\"note\":\"  đã ký  \",\"recordedBy\":2,\"recordedAt\":\"2026-11-02T01:00:00Z\"}");
        var blankNote = confirmation(
                "{\"method\":\"PHONE\",\"confirmedOn\":\"2026-11-01\",\"evidenceFileId\":4,\"note\":\"   \"}");
        var longestNote =
                confirmation("{\"method\":\"PHONE\",\"confirmedOn\":\"2026-11-01\",\"evidenceFileId\":4,\"note\":\""
                        + "x".repeat(500) + "\"}");

        assertThat(minimal.names()).isFalse();
        assertThat(minimal.note()).isNull();
        assertThat(minimal.recordedBy()).isNull();
        assertThat(full.names()).isTrue();
        assertThat(full.note()).isEqualTo("đã ký");
        assertThat(full.recordedAt()).isEqualTo(Instant.parse("2026-11-02T01:00:00Z"));
        assertThat(blankNote.note()).isNull();
        assertThat(longestNote.note()).hasSize(500);
    }

    @Test
    void confirmation_recordedByAndToJsonKeepOnlyTheFieldsThatAreSet() {
        var minimal = confirmation("{\"method\":\"MESSAGE\",\"confirmedOn\":\"2026-11-01\",\"evidenceFileId\":4}");
        var stamped = minimal.recordedBy(5, Instant.parse("2026-11-03T00:00:00Z"));

        var small = minimal.toJson();
        var big = stamped.toJson();

        assertThat(small.has("note")).isFalse();
        assertThat(small.has("representativeFamilyMemberId")).isFalse();
        assertThat(small.has("recordedBy")).isFalse();
        assertThat(big.get("recordedBy").asLong()).isEqualTo(5);
        assertThat(big.get("recordedAt").asString()).isEqualTo("2026-11-03T00:00:00Z");
        var withAll = new RepresentativeConfirmation(
                        RepresentativeConfirmation.Method.IN_PERSON,
                        LocalDate.of(2026, 11, 1),
                        4L,
                        8L,
                        "ghi chú",
                        5L,
                        null)
                .toJson();
        assertThat(withAll.get("representativeFamilyMemberId").asLong()).isEqualTo(8);
        assertThat(withAll.get("note").asString()).isEqualTo("ghi chú");
        assertThat(withAll.has("recordedAt")).isFalse();
    }

    // ---- dấu nội dung -------------------------------------------------------------------------------------------

    @Test
    void digest_ignoresKeyAndTypeOrderButNotTheContent() {
        var a = json(
                "{\"changeTypes\":[\"BED\",\"CARE_LEVEL\"],\"newValue\":{\"newBedId\":3,\"careLevel\":\"BASIC\"},\"note\":\"a\"}");
        var b = json(
                "{\"note\":\"b\",\"newValue\":{\"careLevel\":\"BASIC\",\"newBedId\":3},\"changeTypes\":[\"CARE_LEVEL\",\"BED\"]}");
        var other = json(
                "{\"changeTypes\":[\"BED\",\"CARE_LEVEL\"],\"newValue\":{\"newBedId\":4,\"careLevel\":\"BASIC\"}}");
        var date = LocalDate.of(2026, 12, 1);

        assertThat(ResidencyChangeDigest.of(a, date)).isEqualTo(ResidencyChangeDigest.of(b, date));
        assertThat(ResidencyChangeDigest.of(a, date)).isNotEqualTo(ResidencyChangeDigest.of(other, date));
        assertThat(ResidencyChangeDigest.of(a, date)).isNotEqualTo(ResidencyChangeDigest.of(a, date.plusDays(1)));
        assertThat(ResidencyChangeDigest.of(a, date)).hasSize(64);
    }

    @Test
    void digest_coversNestedArraysNullsAndAMissingNewValue() {
        var nested = json(
                "{\"changeTypes\":[\"SERVICE\"],\"newValue\":{\"services\":[{\"serviceId\":1,\"x\":null},{\"serviceId\":2}]}}");
        var changedLine = json(
                "{\"changeTypes\":[\"SERVICE\"],\"newValue\":{\"services\":[{\"serviceId\":1,\"x\":null},{\"serviceId\":3}]}}");
        var missing = json("{\"changeTypes\":[\"SERVICE\"]}");
        var explicitNull = json("{\"changeTypes\":[\"SERVICE\"],\"newValue\":null}");
        var date = LocalDate.of(2026, 12, 1);

        assertThat(ResidencyChangeDigest.of(nested, date)).isNotEqualTo(ResidencyChangeDigest.of(changedLine, date));
        assertThat(ResidencyChangeDigest.of(missing, date)).isEqualTo(ResidencyChangeDigest.of(explicitNull, date));
    }
}
