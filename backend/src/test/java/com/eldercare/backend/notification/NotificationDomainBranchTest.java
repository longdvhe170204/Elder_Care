package com.eldercare.backend.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.common.notification.ContentPart;
import com.eldercare.backend.common.notification.FamilyRight;
import com.eldercare.backend.common.notification.InformationSubject;
import com.eldercare.backend.common.notification.InformationType;
import com.eldercare.backend.common.notification.NotificationLevel;
import com.eldercare.backend.common.notification.NotificationRequest;
import com.eldercare.backend.common.notification.RecipientGroup;
import com.eldercare.backend.common.notification.SourceGroup;
import com.eldercare.backend.common.notification.SourceRecord;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.notification.api.dto.RecipientType;
import com.eldercare.backend.notification.internal.delivery.domain.ChannelSelection;
import com.eldercare.backend.notification.internal.delivery.domain.OutOfAppContent;
import com.eldercare.backend.notification.internal.delivery.domain.SmsBatching;
import com.eldercare.backend.notification.internal.intake.domain.IntakeResult;
import com.eldercare.backend.notification.internal.intake.domain.RequestValidation;
import com.eldercare.backend.notification.internal.intake.domain.ValidatedRequest;
import com.eldercare.backend.notification.internal.quiethours.domain.QuietHours;
import com.eldercare.backend.notification.internal.recipient.domain.ConsentScope;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 009: bổ sung nhánh và điều kiện còn thiếu của các hàm thuần thông báo. */
class NotificationDomainBranchTest {

    private static final SourceRecord SOURCE = new SourceRecord("M05.INCIDENT", "1");
    private static final List<RecipientGroup> MANAGERS =
            List.of(new RecipientGroup.FacilityRole(com.eldercare.backend.common.Role.NURSING_HOME_MANAGER));
    private static final List<ContentPart> GENERAL = List.of(new ContentPart(InformationType.GENERAL, "Có sự cố"));

    private static ValidatedRequest validate(
            SourceRecord source,
            String eventKey,
            Optional<NotificationLevel> level,
            List<RecipientGroup> groups,
            List<ContentPart> content,
            Optional<String> shortContent,
            Optional<InformationSubject> subject) {
        return RequestValidation.validate(new NotificationRequest(
                "M05",
                "INCIDENT_CREATED",
                SourceGroup.INCIDENT,
                source,
                eventKey,
                level,
                Optional.of(10L),
                Optional.of(2L),
                groups,
                content,
                shortContent,
                Optional.empty(),
                Optional.empty(),
                false,
                Instant.parse("2026-12-06T01:00:00Z"),
                null,
                false,
                subject,
                Optional.empty()));
    }

    private static ValidatedRequest low(List<RecipientGroup> groups, List<ContentPart> content) {
        return validate(
                SOURCE,
                "created",
                Optional.of(NotificationLevel.LOW),
                groups,
                content,
                Optional.empty(),
                Optional.empty());
    }

    @Test
    void FR_001a_missingOptionalFieldsGetDefaultsAndRejection() {
        var result = validate(SOURCE, "created", null, null, null, null, null);

        assertThat(result.level()).isEqualTo(NotificationLevel.LOW);
        assertThat(result.rejectionReason()).contains("MISSING_RECIPIENT_GROUPS");
    }

    @Test
    void FR_001a_requestWithoutSourceOrEventKeyIsRejected() {
        for (var source :
                new SourceRecord[] {null, new SourceRecord(null, "1"), new SourceRecord("M05.INCIDENT", " ")}) {
            assertThat(validate(source, "created", null, MANAGERS, GENERAL, null, null)
                            .rejectionReason())
                    .contains("MISSING_SOURCE_RECORD");
        }
        assertThat(validate(SOURCE, " ", null, MANAGERS, GENERAL, null, null).rejectionReason())
                .contains("MISSING_EVENT_KEY");
    }

    @Test
    void FR_001a_requestWithoutContentIsRejected() {
        assertThat(low(MANAGERS, List.of()).rejectionReason()).contains("MISSING_CONTENT");
        assertThat(low(MANAGERS, List.of(new ContentPart(InformationType.GENERAL, " ")))
                        .rejectionReason())
                .contains("MISSING_CONTENT");
    }

    @Test
    void FR_003_residentMayOnlyReceiveLowNonHealthNonCostContent() {
        List<RecipientGroup> resident = List.of(new RecipientGroup.Resident(10L));

        assertThat(low(resident, GENERAL).result()).isEqualTo(IntakeResult.VALID);
        assertThat(low(resident, List.of(new ContentPart(InformationType.HEALTH, "x")))
                        .rejectionReason())
                .contains("INVALID_RESIDENT_GROUP");
        assertThat(low(resident, List.of(new ContentPart(InformationType.COSTS, "x")))
                        .rejectionReason())
                .contains("INVALID_RESIDENT_GROUP");
        assertThat(validate(
                                SOURCE,
                                "created",
                                Optional.of(NotificationLevel.URGENT),
                                resident,
                                GENERAL,
                                Optional.of("Mở ứng dụng"),
                                Optional.empty())
                        .rejectionReason())
                .contains("INVALID_RESIDENT_GROUP");
    }

    @Test
    void FR_001a_everyFamilyGroupNeedsAnInformationSubject() {
        for (RecipientGroup group : new RecipientGroup[] {
            new RecipientGroup.Representative(10L),
            new RecipientGroup.FamilyWithRight(10L, FamilyRight.values()[0]),
            new RecipientGroup.FamilyMember(3L, "REPRESENTATIVE")
        }) {
            assertThat(low(List.of(group), GENERAL).informationSubject()).contains(InformationSubject.ABOUT_RESIDENT);
        }
    }

    private static Instant at(int day, int hour) {
        return LocalDateTime.of(2026, 12, day, hour, 0)
                .atZone(BusinessTime.ZONE)
                .toInstant();
    }

    private static QuietHours quiet(int from, int to) {
        return new QuietHours(LocalTime.of(from, 0), LocalTime.of(to, 0));
    }

    @Test
    void FR_quietHours_daytimeAndOvernightWindows() {
        assertThat(quiet(8, 8).endIfWithin(at(6, 8))).isEmpty();
        assertThat(quiet(12, 14).endIfWithin(at(6, 12))).contains(at(6, 14));
        assertThat(quiet(12, 14).endIfWithin(at(6, 11))).isEmpty();
        assertThat(quiet(12, 14).endIfWithin(at(6, 14))).isEmpty();
        assertThat(quiet(22, 6).endIfWithin(at(6, 23))).contains(at(7, 6));
        assertThat(quiet(22, 6).endIfWithin(at(6, 5))).contains(at(6, 6));
        assertThat(quiet(22, 6).endIfWithin(at(6, 12))).isEmpty();
    }

    @Test
    void FR_smsDigest_listsPlacesOnlyWhenKnown() {
        assertThat(SmsBatching.digest(2, List.of())).isEqualTo(SmsBatching.digest(2));
        assertThat(SmsBatching.digest(2, List.of("Phòng 101", "Phòng 102"))).contains("(Phòng 101; Phòng 102)");
    }

    @Test
    void FR_outOfAppContent_needsShortTextWithoutHealthParameters() {
        assertThat(OutOfAppContent.invalid(null, null)).isTrue();
        assertThat(OutOfAppContent.invalid(null, Optional.of(" "))).isTrue();
        assertThat(OutOfAppContent.invalid(null, Optional.of("Mở ứng dụng"))).isFalse();
        assertThat(OutOfAppContent.invalid(Map.of("room", "101"), Optional.of("Mở ứng dụng")))
                .isFalse();
        assertThat(OutOfAppContent.invalid(Map.of("diagnosis", "x"), Optional.of("Mở ứng dụng")))
                .isTrue();
    }

    @Test
    void FR_channel_disabledOrUnmatchedChannelsAreSkipped() {
        var staff = new ChannelSelection.Recipient(RecipientType.STAFF, false, Optional.of("0900000000"), true);
        var channels = List.of(
                new ChannelSelection.Channel(ChannelSelection.SMS, true, Set.of()),
                new ChannelSelection.Channel("OTHER_CALL", true, Set.of(NotificationLevel.URGENT)),
                new ChannelSelection.Channel("OTHER_PUSH", false, Set.of(NotificationLevel.LOW)),
                new ChannelSelection.Channel("EMAIL", true, Set.of(NotificationLevel.LOW)));

        assertThat(ChannelSelection.plan(NotificationLevel.LOW, staff, false, channels))
                .isEmpty();
        assertThat(ChannelSelection.plan(NotificationLevel.URGENT, staff, false, channels))
                .extracting(ChannelSelection.Planned::channel)
                .containsExactly(ChannelSelection.SMS, "OTHER_CALL");
    }

    @Test
    void FR_consent_outOfScopeFamilyInformation() {
        var about = InformationSubject.ABOUT_RESIDENT;

        assertThat(ConsentScope.decide(InformationSubject.ABOUT_FAMILY_MATTER, false, false, NotificationLevel.LOW))
                .isEqualTo(ConsentScope.Decision.SEND);
        assertThat(ConsentScope.decide(about, true, false, NotificationLevel.LOW))
                .isEqualTo(ConsentScope.Decision.SEND);
        assertThat(ConsentScope.decide(about, false, true, NotificationLevel.LOW))
                .isEqualTo(ConsentScope.Decision.SEND_WITH_CASE);
        assertThat(ConsentScope.decide(about, false, false, NotificationLevel.URGENT))
                .isEqualTo(ConsentScope.Decision.MISSING_CASE);
        assertThat(ConsentScope.decide(about, false, false, NotificationLevel.LOW))
                .isEqualTo(ConsentScope.Decision.SKIP);
    }

    @Test
    void FR_001a_nonLowRequestNeedsShortContentButKeepsAGivenSubject() {
        var urgent = Optional.of(NotificationLevel.URGENT);
        var blank = validate(SOURCE, "created", urgent, MANAGERS, GENERAL, Optional.of(" "), Optional.empty());
        var complete = validate(
                SOURCE,
                "created",
                urgent,
                List.of(new RecipientGroup.PrimaryContact(10L)),
                GENERAL,
                Optional.of("Mở ứng dụng"),
                Optional.of(InformationSubject.ABOUT_RESIDENT));

        assertThat(blank.flags()).hasSize(2);
        assertThat(complete.flags()).isEmpty();
    }

    @Test
    void FR_channel_externalChannelWithInvalidContentIsNotSent() {
        var staff = new ChannelSelection.Recipient(RecipientType.STAFF, false, Optional.empty(), true);
        var call = List.of(new ChannelSelection.Channel("OTHER_CALL", true, Set.of(NotificationLevel.URGENT)));

        assertThat(ChannelSelection.plan(NotificationLevel.URGENT, staff, true, call))
                .allSatisfy(p -> assertThat(p.immediate()).isPresent())
                .hasSize(1);
    }
}
