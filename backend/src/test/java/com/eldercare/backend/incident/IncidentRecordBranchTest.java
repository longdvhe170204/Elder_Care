package com.eldercare.backend.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.FailedLayer;
import com.eldercare.backend.administration.account.api.dto.PermissionBasis;
import com.eldercare.backend.administration.account.api.dto.PermissionResult;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.administration.parameter.api.dto.ParameterValue;
import com.eldercare.backend.care.api.ActivityRegistrationAutoCancelApi;
import com.eldercare.backend.care.api.CarePlanReviewApi;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.ReasonRequiredException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.incident.api.dto.FamilyNotice;
import com.eldercare.backend.incident.api.dto.RecordIncidentCommand;
import com.eldercare.backend.incident.api.events.ContactListRequested;
import com.eldercare.backend.incident.api.events.FallIncidentRecorded;
import com.eldercare.backend.incident.api.events.IncidentNotificationCreated;
import com.eldercare.backend.incident.api.events.IncidentRecorded;
import com.eldercare.backend.incident.api.events.InfectionSuspicionChanged;
import com.eldercare.backend.incident.api.spi.AlertStaffPort;
import com.eldercare.backend.incident.internal.alert.domain.IncidentLevel;
import com.eldercare.backend.incident.internal.alert.domain.IncidentTypeView;
import com.eldercare.backend.incident.internal.alert.service.IncidentCatalogService;
import com.eldercare.backend.incident.internal.governance.domain.ResidentItemClosed;
import com.eldercare.backend.incident.internal.governance.service.MonitoringLock;
import com.eldercare.backend.incident.internal.incident.domain.EmergencyActivationRequested;
import com.eldercare.backend.incident.internal.incident.domain.FallMonitoringSetting;
import com.eldercare.backend.incident.internal.incident.domain.IncidentState;
import com.eldercare.backend.incident.internal.incident.domain.NewIncident;
import com.eldercare.backend.incident.internal.incident.persistence.FallMonitoringStore;
import com.eldercare.backend.incident.internal.incident.persistence.IncidentStore;
import com.eldercare.backend.incident.internal.incident.service.IncidentRecordService;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import com.eldercare.backend.roombedallocation.api.ResidentLocationApi;
import com.eldercare.backend.roombedallocation.api.dto.LocationView;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

/** FR-040 → FR-043, FR-047a, FR-051 (013), BF-06: các nhánh còn lại của IncidentRecordService.record. */
class IncidentRecordBranchTest {
    private static final Instant NOW = Instant.parse("2026-11-04T01:00:00Z");
    private static final long RESIDENT = 101L;
    private static final long FLOOR = 7L;

    private final IncidentStore incidents = mock(IncidentStore.class);
    private final IncidentCatalogService catalog = mock(IncidentCatalogService.class);
    private final PermissionApi permissions = mock(PermissionApi.class);
    private final AuditLogApi audit = mock(AuditLogApi.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final BusinessTime time = mock(BusinessTime.class);
    private final ParameterApi parameters = mock(ParameterApi.class);
    private final MonitoringLock monitoringLock = mock(MonitoringLock.class);
    private final AlertStaffPort staff = mock(AlertStaffPort.class);
    private final ResidentApi residents = mock(ResidentApi.class);
    private final ResidentLocationApi locations = mock(ResidentLocationApi.class);
    private final FallMonitoringStore fallMonitoring = mock(FallMonitoringStore.class);
    private final ActivityRegistrationAutoCancelApi autoCancel = mock(ActivityRegistrationAutoCancelApi.class);
    private final CarePlanReviewApi carePlanReview = mock(CarePlanReviewApi.class);
    private final CurrentUser user = mock(CurrentUser.class);

    private IncidentRecordService service;
    private IncidentRecordService bare;

    @BeforeEach
    void setUp() {
        service = new IncidentRecordService(
                incidents,
                catalog,
                permissions,
                audit,
                events,
                time,
                parameters,
                monitoringLock,
                staff,
                residents,
                locations,
                fallMonitoring,
                autoCancel,
                carePlanReview);
        bare = new IncidentRecordService(
                incidents,
                catalog,
                permissions,
                audit,
                events,
                time,
                parameters,
                monitoringLock,
                null,
                null,
                null,
                fallMonitoring,
                null,
                carePlanReview);
        when(time.now()).thenReturn(NOW);
        when(user.accountId()).thenReturn(900L);
        when(user.roles()).thenReturn(Set.of(Role.NURSING_STAFF));
        when(permissions.hasPermission(eq(user), any(), any()))
                .thenReturn(PermissionResult.allowed(PermissionBasis.ROLE));
        when(catalog.incidentTypes())
                .thenReturn(List.of(
                        type(1, "FALL", IncidentLevel.CRITICAL, true),
                        type(2, "OTHER", IncidentLevel.MEDIUM, true),
                        type(3, "BELONGINGS_LOST", IncidentLevel.MEDIUM, true),
                        type(4, "FACILITY", IncidentLevel.LOW, true),
                        type(5, "SUSPECTED_INFECTION", IncidentLevel.MEDIUM, true),
                        new IncidentTypeView(6, "OLD", "OLD", IncidentLevel.LOW, false, false, false, 0)));
        when(locations.current(RESIDENT))
                .thenReturn(Optional.of(new LocationView(null, null, FLOOR, "Tầng 1", 3L, "P101", 9L, "G1")));
        when(staff.onDutyDoctors(NOW)).thenReturn(List.of(55L));
        var medium = mock(ParameterValue.class);
        when(medium.asDuration()).thenReturn(Duration.ofMinutes(30));
        when(parameters.read(ParameterCode.CFG_M05_01)).thenReturn(medium);
        var lead = mock(ParameterValue.class);
        when(lead.asDuration()).thenReturn(Duration.ofMinutes(30));
        when(parameters.read(ParameterCode.CFG_M09_04)).thenReturn(lead);
        when(staff.shiftAt(FLOOR, NOW))
                .thenReturn(Optional.of(new com.eldercare.backend.incident.api.dto.AlertShiftView(
                        1L, FLOOR, NOW.minusSeconds(3600), NOW.plusSeconds(7200))));
        var fall = mock(ParameterValue.class);
        when(fall.asTable(FallMonitoringSetting.class))
                .thenReturn(new FallMonitoringSetting(
                        new FallMonitoringSetting.Amount(4, "HOURS"), new FallMonitoringSetting.Amount(72, "HOURS")));
        when(parameters.read(ParameterCode.CFG_M05_06)).thenReturn(fall);
        when(incidents.insert(any())).thenReturn(41L);
        when(incidents.openEmergency(RESIDENT)).thenReturn(Optional.empty());
        when(incidents.lock(41L))
                .thenReturn(
                        Optional.of(new IncidentState(41L, RESIDENT, FLOOR, "NEW", IncidentLevel.MEDIUM, false, 0)));
    }

    private static IncidentTypeView type(long id, String code, IncidentLevel level, boolean allowsNoResident) {
        return new IncidentTypeView(id, code, code, level, false, allowsNoResident, true, 0);
    }

    /** Lệnh ghi thường: mô tả đủ, giờ xảy ra và phát hiện hợp lệ; các trường khác chỉnh trực tiếp bằng with…. */
    private static final class Cmd {
        Long resident = RESIDENT;
        long typeId = 2;
        Instant occurredAt = NOW.minusSeconds(600);
        Instant detectedAt = NOW;
        Long floor;
        String description = "Mô tả sự cố";
        String level = "MEDIUM";
        String lowerReason;
        boolean createDespite;
        boolean later;
        FamilyNotice notice;
        boolean autoReceive;
        boolean closeNow;
        String resolution;

        Cmd resident(Long value) {
            resident = value;
            return this;
        }

        Cmd type(long value) {
            typeId = value;
            return this;
        }

        Cmd level(String value) {
            level = value;
            return this;
        }

        Cmd floor(Long value) {
            floor = value;
            return this;
        }

        Cmd description(String value) {
            description = value;
            return this;
        }

        Cmd times(Instant occurred, Instant detected) {
            occurredAt = occurred;
            detectedAt = detected;
            return this;
        }

        Cmd lowerReason(String value) {
            lowerReason = value;
            return this;
        }

        Cmd createDespite() {
            createDespite = true;
            return this;
        }

        Cmd later(FamilyNotice value) {
            later = true;
            notice = value;
            return this;
        }

        Cmd notice(FamilyNotice value) {
            notice = value;
            return this;
        }

        Cmd autoReceive() {
            autoReceive = true;
            return this;
        }

        Cmd closeNow(String value) {
            closeNow = true;
            resolution = value;
            return this;
        }

        String context;

        Cmd context(String value) {
            context = value;
            return this;
        }

        RecordIncidentCommand build() {
            return new RecordIncidentCommand(
                    resident,
                    typeId,
                    context,
                    occurredAt,
                    detectedAt,
                    floor,
                    "Phòng 101",
                    null,
                    description,
                    level,
                    lowerReason,
                    null,
                    createDespite,
                    later,
                    notice,
                    autoReceive,
                    closeNow,
                    resolution);
        }
    }

    private static FamilyNotice informed(Instant at) {
        return new FamilyNotice(FamilyNotice.INFORMED, at, "PHONE", "đã gọi");
    }

    private static FamilyNotice notYet() {
        return new FamilyNotice(FamilyNotice.NOT_YET, null, null, null);
    }

    private <T> List<T> published(Class<T> type) {
        var captor = ArgumentCaptor.forClass(Object.class);
        verify(events, atLeast(0)).publishEvent(captor.capture());
        var found = new ArrayList<T>();
        for (var event : captor.getAllValues()) if (type.isInstance(event)) found.add(type.cast(event));
        return found;
    }

    private NewIncident inserted() {
        var captor = ArgumentCaptor.forClass(NewIncident.class);
        verify(incidents).insert(captor.capture());
        return captor.getValue();
    }

    // ---- kiểm đầu vào
    // -------------------------------------------------------------------------------------------------

    @Test
    void record_anUnknownOrInactiveTypeIsRejected() {
        assertThatThrownBy(() -> service.record(new Cmd().type(99).build(), user))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.record(new Cmd().type(6).build(), user))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void record_aResidentIsRequiredExceptForFacilityIncidentsWhichNeedAFloor() {
        assertThatThrownBy(() -> service.record(new Cmd().resident(null).build(), user))
                .isInstanceOf(ConditionNotMetException.class);
        assertThatThrownBy(() -> service.record(
                        new Cmd().resident(null).type(4).level("LOW").build(), user))
                .isInstanceOf(ConditionNotMetException.class);

        var result = service.record(
                new Cmd().resident(null).type(4).level("LOW").floor(FLOOR).build(), user);

        assertThat(result.incidentId()).isEqualTo(41L);
        var saved = inserted();
        assertThat(saved.residentId()).isNull();
        assertThat(saved.floorAreaId()).isEqualTo(FLOOR);
        assertThat(published(IncidentRecorded.class)).isEmpty();
        verify(monitoringLock, never()).lock(anyLong());
    }

    @Test
    void record_theDescriptionIsRequiredAndLimited() {
        assertThatThrownBy(() -> service.record(new Cmd().description(null).build(), user))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.record(new Cmd().description("   ").build(), user))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() ->
                        service.record(new Cmd().description("a".repeat(2001)).build(), user))
                .isInstanceOf(InvalidValueException.class);

        service.record(new Cmd().description("a".repeat(2000)).build(), user);
        verify(incidents).insert(any());
    }

    @Test
    void record_theContextMustBeKnown() {
        assertThatThrownBy(() -> service.record(new Cmd().context("INDOOR").build(), user))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.record(new Cmd().context("").build(), user))
                .isInstanceOf(InvalidValueException.class);

        service.record(new Cmd().context("EATING").build(), user);
        verify(incidents).insert(any());
    }

    @Test
    void record_theLevelMustBeKnown() {
        assertThatThrownBy(() -> service.record(new Cmd().level(null).build(), user))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.record(new Cmd().level("HIGH").build(), user))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void record_theTimesMayNotBeInTheFutureOrReversed() {
        assertThatThrownBy(() -> service.record(
                        new Cmd().times(NOW.plusSeconds(3600), null).build(), user))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.record(
                        new Cmd().times(null, NOW.plusSeconds(3600)).build(), user))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.record(
                        new Cmd()
                                .times(NOW.minusSeconds(60), NOW.minusSeconds(600))
                                .build(),
                        user))
                .isInstanceOf(InvalidValueException.class);

        service.record(new Cmd().times(null, null).build(), user);
        service.record(
                new Cmd().times(NOW.plusSeconds(120), NOW.plusSeconds(180)).build(), user);
        verify(incidents, atLeast(2)).insert(any());
    }

    @Test
    void record_theFamilyNoticeNeedsAValidStateMethodAndTime() {
        assertThatThrownBy(() -> service.record(
                        new Cmd()
                                .notice(new FamilyNotice("MAYBE", null, "PHONE", null))
                                .build(),
                        user))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.record(
                        new Cmd()
                                .notice(new FamilyNotice("INFORMED", NOW, "FAX", null))
                                .build(),
                        user))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.record(
                        new Cmd().notice(informed(NOW.plusSeconds(3600))).build(), user))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void record_recordingLaterAboutAResidentNeedsTheFamilyNoticeButAFacilityDoesNot() {
        assertThatThrownBy(() -> service.record(new Cmd().later(null).build(), user))
                .isInstanceOf(InvalidValueException.class);

        service.record(
                new Cmd()
                        .later(null)
                        .resident(null)
                        .type(4)
                        .level("LOW")
                        .floor(FLOOR)
                        .build(),
                user);

        verify(incidents).saveFamilyNotice(41L, true, "NONE", null, null, null, null);
    }

    @Test
    void record_closingNowNeedsRecordingLaterAResolutionAndACloserRole() {
        assertThatThrownBy(() -> service.record(
                        new Cmd().notice(informed(NOW)).closeNow("xong").build(), user))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.record(
                        new Cmd().later(informed(NOW)).closeNow(null).build(), user))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.record(
                        new Cmd().later(informed(NOW)).closeNow("  ").build(), user))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> service.record(
                        new Cmd()
                                .later(informed(NOW))
                                .closeNow("x".repeat(2001))
                                .build(),
                        user))
                .isInstanceOf(InvalidValueException.class);

        when(user.roles()).thenReturn(Set.of(Role.CAREGIVER));
        assertThatThrownBy(() -> service.record(
                        new Cmd().later(informed(NOW)).closeNow("xong").build(), user))
                .isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void record_aLowerLevelThanTheTypeDefaultNeedsAReason() {
        assertThatThrownBy(
                        () -> service.record(new Cmd().type(1).level("MEDIUM").build(), user))
                .isInstanceOf(ReasonRequiredException.class);
        assertThatThrownBy(() -> service.record(
                        new Cmd().type(1).level("MEDIUM").lowerReason("  ").build(), user))
                .isInstanceOf(ReasonRequiredException.class);

        service.record(
                new Cmd().type(1).level("MEDIUM").lowerReason("Chỉ trượt nhẹ").build(), user);
        assertThat(inserted().lowerLevelReason()).isEqualTo("Chỉ trượt nhẹ");
    }

    @Test
    void record_aReasonIsDroppedWhenTheLevelIsNotLower() {
        service.record(new Cmd().level("MEDIUM").lowerReason("không cần").build(), user);

        assertThat(inserted().lowerLevelReason()).isNull();
    }

    // ---- quyền và tình trạng người cao tuổi
    // ----------------------------------------------------------------------------

    @Test
    void record_withoutPermissionIsDeniedAndOutOfScopeKeepsOnlyIdentification() {
        when(permissions.hasPermission(eq(user), any(), any())).thenReturn(PermissionResult.denied(FailedLayer.ROLE));
        assertThatThrownBy(() -> service.record(new Cmd().build(), user)).isInstanceOf(PermissionDeniedException.class);

        when(permissions.hasPermission(eq(user), any(), any()))
                .thenReturn(PermissionResult.allowed(PermissionBasis.OUT_OF_SCOPE));
        var result = service.record(new Cmd().build(), user);

        assertThat(result.identificationOnly()).isTrue();
        assertThat(inserted().outOfScope()).isTrue();
    }

    @Test
    void record_floorComesFromTheBedOtherwiseFromTheCommand() {
        service.record(new Cmd().floor(99L).build(), user);
        assertThat(inserted().floorAreaId()).isEqualTo(FLOOR);
    }

    @Test
    void record_withoutALocationSourceTheFloorChosenByTheRecorderIsUsed() {
        bare.record(new Cmd().floor(99L).build(), user);

        assertThat(inserted().floorAreaId()).isEqualTo(99L);
    }

    @Test
    void record_aResidentInAFinalStatusOrInHospitalBlocksNewIncidentsButNotRecordingLater() {
        when(residents.isFinalStatus(RESIDENT)).thenReturn(true);
        assertThatThrownBy(() -> service.record(new Cmd().build(), user)).isInstanceOf(ConditionNotMetException.class);

        when(residents.isFinalStatus(RESIDENT)).thenReturn(false);
        when(residents.status(RESIDENT)).thenReturn(ResidentStatus.HOSPITALIZED);
        assertThatThrownBy(() -> service.record(new Cmd().build(), user)).isInstanceOf(ConditionNotMetException.class);

        service.record(new Cmd().later(informed(NOW)).build(), user);
        verify(incidents).insert(any());
    }

    @Test
    void record_anOpenEmergencyConflictsUnlessCreatedDespiteItOrRecordedLater() {
        when(incidents.openEmergency(RESIDENT)).thenReturn(Optional.of(7L));

        assertThatThrownBy(() -> service.record(new Cmd().build(), user))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Khẩn cấp");

        service.record(new Cmd().createDespite().build(), user);
        service.record(new Cmd().later(informed(NOW)).build(), user);
        verify(incidents, atLeast(2)).insert(any());
    }

    // ---- bác sĩ trực, hạn tiếp nhận --------------------------------------------------------------------------------

    @Test
    void record_aCriticalIncidentWithNoDoctorOnDutyOrNoStaffSourceIsFlagged() {
        when(staff.onDutyDoctors(NOW)).thenReturn(List.of());
        var noDoctor = service.record(new Cmd().level("CRITICAL").build(), user);
        var noSource = bare.record(new Cmd().level("CRITICAL").build(), user);
        when(staff.onDutyDoctors(NOW)).thenReturn(List.of(55L));
        var withDoctor = service.record(new Cmd().level("CRITICAL").build(), user);
        var notCritical = service.record(new Cmd().level("MEDIUM").build(), user);

        assertThat(noDoctor.noOnDutyDoctor()).isTrue();
        assertThat(noSource.noOnDutyDoctor()).isTrue();
        assertThat(withDoctor.noOnDutyDoctor()).isFalse();
        assertThat(notCritical.noOnDutyDoctor()).isFalse();
    }

    @Test
    void record_theAcknowledgementDeadlineFollowsTheLevelAndIsEmptyWhenRecordedLater() {
        service.record(new Cmd().level("MEDIUM").build(), user);
        assertThat(inserted().acknowledgementDeadline()).isEqualTo(NOW.plus(Duration.ofMinutes(30)));
    }

    @Test
    void record_recordedLaterHasNoDeadline() {
        service.record(new Cmd().later(informed(NOW)).build(), user);

        assertThat(inserted().acknowledgementDeadline()).isNull();
    }

    // ---- báo người nhà ----------------------------------------------------------------------------------------------

    @Test
    void record_savesTheFamilyNoticeWithWhoWhenAndHowOnlyWhenInformed() {
        service.record(new Cmd().notice(informed(NOW.minusSeconds(60))).build(), user);
        verify(incidents).saveFamilyNotice(41L, false, "INFORMED", 900L, NOW.minusSeconds(60), "PHONE", "đã gọi");
    }

    @Test
    void record_anInformedNoticeWithoutATimeUsesNow() {
        service.record(new Cmd().notice(informed(null)).build(), user);

        verify(incidents).saveFamilyNotice(41L, false, "INFORMED", 900L, NOW, "PHONE", "đã gọi");
    }

    @Test
    void record_aNotYetNoticeRecordsNobodyAndNoTime() {
        service.record(new Cmd().later(notYet()).build(), user);

        verify(incidents).saveFamilyNotice(41L, true, "NOT_YET", null, null, null, null);
    }

    @Test
    void record_withoutAFamilyNoticeOrRecordingLaterNothingIsSaved() {
        service.record(new Cmd().build(), user);

        verify(incidents, never()).saveFamilyNotice(anyLong(), anyBoolean(), any(), any(), any(), any(), any());
    }

    private static boolean anyBoolean() {
        return org.mockito.ArgumentMatchers.anyBoolean();
    }

    // ---- đóng luôn, tự tiếp nhận ------------------------------------------------------------------------------------

    @Test
    void record_closingNowClosesTheIncidentAndTellsTheResidentItemsAboutIt() {
        service.record(new Cmd().later(informed(NOW)).closeNow("  Đã xử lý  ").build(), user);

        verify(incidents).closeRecordedLater(41L, "Đã xử lý", 900L, NOW);
        assertThat(published(ResidentItemClosed.class)).hasSize(1);
        verify(incidents, never()).receive(anyLong(), anyLong(), any(), anyInt());
    }

    @Test
    void record_closingNowForAFacilityIncidentTellsNoResident() {
        service.record(
                new Cmd()
                        .later(null)
                        .resident(null)
                        .type(4)
                        .level("LOW")
                        .floor(FLOOR)
                        .closeNow("Đã sửa")
                        .build(),
                user);

        verify(incidents).closeRecordedLater(41L, "Đã sửa", 900L, NOW);
        assertThat(published(ResidentItemClosed.class)).isEmpty();
    }

    @Test
    void record_autoReceiveOnlyAppliesToMedicalStaffRecordingLiveWithoutASourceAlert() {
        service.record(new Cmd().autoReceive().build(), user);
        verify(incidents).receive(41L, 900L, NOW, 0);

        when(user.roles()).thenReturn(Set.of(Role.DOCTOR));
        service.record(new Cmd().autoReceive().build(), user);
        verify(incidents, atLeast(2)).receive(anyLong(), anyLong(), any(), anyInt());
    }

    @Test
    void record_autoReceiveIsSkippedForASourceAlertRecordingLaterOrOtherRoles() {
        service.record(new Cmd().autoReceive().build(), user, 77L);
        service.record(new Cmd().autoReceive().later(informed(NOW)).build(), user);
        when(user.roles()).thenReturn(Set.of(Role.FLOOR_MANAGER));
        service.record(new Cmd().autoReceive().build(), user);

        verify(incidents, never()).receive(anyLong(), anyLong(), any(), anyInt());
        verify(incidents, atLeast(1)).insert(any());
    }

    // ---- sự kiện sau khi ghi
    // ------------------------------------------------------------------------------------------

    @Test
    void record_tellsWhetherAReassessmentIsNeededByTypeAndLevel() {
        service.record(new Cmd().type(3).level("CRITICAL").build(), user); // mất đồ: không đánh giá lại
        service.record(new Cmd().type(2).level("LOW").lowerReason("nhẹ").build(), user); // thường, mức nhẹ: không
        service.record(new Cmd().type(2).level("MEDIUM").build(), user); // thường, mức vừa: có
        service.record(new Cmd().type(1).level("CRITICAL").build(), user); // ngã, mức nhẹ có: kiểm riêng

        var flags = published(IncidentRecorded.class).stream()
                .map(IncidentRecorded::needsReassessment)
                .toList();
        assertThat(flags).containsExactly(false, false, true, true);
    }

    @Test
    void record_aLowFallStillNeedsAReassessment() {
        service.record(new Cmd().type(1).level("LOW").lowerReason("nhẹ").build(), user);

        assertThat(published(IncidentRecorded.class))
                .singleElement()
                .satisfies(event -> assertThat(event.needsReassessment()).isTrue());
    }

    @Test
    void record_liveRecordingRaisesTheRecordedNoticeAndAnEmergencyOnlyForACriticalResidentIncident() {
        service.record(new Cmd().level("CRITICAL").build(), user);

        assertThat(published(IncidentNotificationCreated.class)).singleElement().satisfies(event -> {
            assertThat(event.level()).isEqualTo("CRITICAL");
            assertThat(event.eventKey()).endsWith(":RECORDED");
        });
        assertThat(published(EmergencyActivationRequested.class)).hasSize(1);
    }

    @Test
    void record_aMediumOrFacilityIncidentRaisesNoEmergencyActivation() {
        service.record(new Cmd().level("MEDIUM").build(), user);
        service.record(
                new Cmd().resident(null).type(4).level("CRITICAL").floor(FLOOR).build(), user);

        assertThat(published(EmergencyActivationRequested.class)).isEmpty();
    }

    @Test
    void record_recordedLaterRaisesALowNoticeWithoutAnEmergencyEvenForACriticalIncident() {
        service.record(new Cmd().level("CRITICAL").later(notYet()).build(), user);

        assertThat(published(IncidentNotificationCreated.class)).singleElement().satisfies(event -> {
            assertThat(event.level()).isEqualTo("LOW");
            assertThat(event.eventKey()).endsWith(":RECORDED_LATER");
        });
        assertThat(published(EmergencyActivationRequested.class)).isEmpty();
    }

    @Test
    void record_recordedLaterWithAnInformedFamilyAlsoRaisesTheLowNotice() {
        service.record(new Cmd().later(informed(NOW)).build(), user);

        assertThat(published(IncidentNotificationCreated.class)).hasSize(1);
    }

    // ---- ngã, nghi nhiễm --------------------------------------------------------------------------------------------

    @Test
    void record_aFallStartsMonitoringAsksForTheCarePlanReviewAndSchedulesTheFollowUp() {
        service.record(new Cmd().type(1).level("CRITICAL").build(), user);

        verify(fallMonitoring).start(eq(RESIDENT), eq(41L), any(), any(), any(), eq(900L));
        verify(carePlanReview).fallIncidentRecorded(RESIDENT, 41L);
        assertThat(published(FallIncidentRecorded.class)).hasSize(1);
    }

    @Test
    void record_aSuspectedInfectionAsksForTheContactListAndCancelsGroupActivities() {
        service.record(new Cmd().type(5).level("MEDIUM").build(), user);

        assertThat(published(ContactListRequested.class)).hasSize(1);
        assertThat(published(InfectionSuspicionChanged.class)).hasSize(1);
        verify(autoCancel).cancelForSuspectedInfection(RESIDENT, NOW);
    }

    @Test
    void record_aSuspectedInfectionWithoutTheCareModuleStillFlagsTheResident() {
        bare.record(new Cmd().type(5).level("MEDIUM").build(), user);

        assertThat(published(InfectionSuspicionChanged.class)).hasSize(1);
        verify(autoCancel, never()).cancelForSuspectedInfection(anyLong(), any());
    }
}
