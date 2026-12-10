package com.eldercare.backend.medication.web;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.common.error.web.ProblemBody;
import com.eldercare.backend.medication.internal.dose.domain.RecordPrnBody;
import com.eldercare.backend.medication.internal.dose.service.DoseCommandPermission;
import com.eldercare.backend.medication.internal.dose.service.PrnMedicationService;
import com.eldercare.backend.medication.internal.governance.service.ActorNames;
import com.eldercare.backend.medication.internal.governance.service.MedicationAccess;
import com.eldercare.backend.medication.web.request.DoseRequests.ResultBasis;
import com.eldercare.backend.medication.web.request.NewPrnAdministrationRequest;
import com.eldercare.backend.medication.web.response.M07Problems;
import com.eldercare.backend.medication.web.response.PrnBodies.PrnHistoryBody;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** Thuốc dùng khi cần (PRN) theo api-006 (thẻ {@code prn}; FR-024, FR-025, BR-M07-04). */
@RestController
@Tag(name = "prn")
public class PrnMedicationController {

    private static final String PROBLEM = "application/problem+json";

    private final PrnMedicationService prnService;
    private final com.eldercare.backend.medication.internal.dose.service.PrnEffectivenessService effectiveness;
    private final ActorNames names;
    private final CurrentUser currentUser;
    private final DoseCommandPermission doseCommands;

    private final MedicationAccess access;

    @org.springframework.beans.factory.annotation.Autowired
    public PrnMedicationController(
            PrnMedicationService prnService,
            com.eldercare.backend.medication.internal.dose.service.PrnEffectivenessService effectiveness,
            ActorNames names,
            CurrentUser currentUser,
            DoseCommandPermission doseCommands,
            MedicationAccess access,
            @org.springframework.context.annotation.Lazy
                    com.eldercare.backend.medication.internal.prescription.service.PrnGuidanceService guidance,
            @org.springframework.context.annotation.Lazy
                    com.eldercare.backend.medication.internal.dose.service.PrnDoctorConfirmationService
                            doctorConfirmations,
            @org.springframework.context.annotation.Lazy
                    com.eldercare.backend.administration.account.api.AccountApi accounts) {
        this.guidance = guidance;
        this.doctorConfirmations = doctorConfirmations;
        this.accounts = accounts;
        this.prnService = prnService;
        this.effectiveness = effectiveness;
        this.names = names;
        this.currentUser = currentUser;
        this.doseCommands = doseCommands;
        this.access = access;
    }

    /** Constructor cho test đơn vị: phụ thuộc tùy chọn gán qua setter. */
    public PrnMedicationController(
            PrnMedicationService prnService,
            com.eldercare.backend.medication.internal.dose.service.PrnEffectivenessService effectiveness,
            ActorNames names,
            CurrentUser currentUser,
            DoseCommandPermission doseCommands,
            MedicationAccess access) {
        this(prnService, effectiveness, names, currentUser, doseCommands, access, null, null, null);
    }

    // Q-512: Bác sĩ xác nhận lại lần dùng đã đồng ý; danh sách Bác sĩ để Điều dưỡng chọn
    private com.eldercare.backend.medication.internal.dose.service.PrnDoctorConfirmationService doctorConfirmations;
    private com.eldercare.backend.administration.account.api.AccountApi accounts;
    private com.eldercare.backend.medication.internal.prescription.service.PrnGuidanceService guidance;

    public void setGuidance(
            com.eldercare.backend.medication.internal.prescription.service.PrnGuidanceService guidance) {
        this.guidance = guidance;
    }

    public void setDoctorConfirmations(
            com.eldercare.backend.medication.internal.dose.service.PrnDoctorConfirmationService doctorConfirmations) {
        this.doctorConfirmations = doctorConfirmations;
    }

    public void setAccounts(com.eldercare.backend.administration.account.api.AccountApi accounts) {
        this.accounts = accounts;
    }

    private java.util.Map<Long, com.eldercare.backend.medication.internal.dose.domain.PrnDoctorConfirmation>
            confirmationsOf(java.util.List<Long> ids) {
        return doctorConfirmations == null ? java.util.Map.of() : doctorConfirmations.byAdministration(ids);
    }

    private void requireDoctor() {
        if (!currentUser.roles().contains(com.eldercare.backend.common.Role.DOCTOR)) {
            throw new com.eldercare.backend.common.error.PermissionDeniedException(
                    "PERMISSION_DENIED", "Chỉ Bác sĩ xác nhận lần dùng thuốc khi cần (Q-512)", java.util.Map.of());
        }
    }

    @GetMapping("/api/v1/prn-orders")
    @ApiResponse(responseCode = "200", description = "OK")
    public java.util.List<com.eldercare.backend.medication.web.response.PrnBodies.PrnOrderSummaryBody> activeOrders(
            @org.springframework.web.bind.annotation.RequestParam(value = "floorAreaId", required = false)
                    Long floorAreaId) {
        // FR-049: danh sách không gắn một người cao tuổi; chỉ trả người trong phạm vi xem liều của người gọi
        access.requireDoseViewer();
        return prnService.activeOrders(floorAreaId).stream()
                .filter(s -> access.seesDoses(s.residentId()))
                .map(s -> {
                    var recorded = effectiveness.byAdministration(s.administrationIdsIn24h());
                    int awaiting = (int) s.administrationIdsIn24h().stream()
                            .filter(id -> !recorded.containsKey(id))
                            .count();
                    return new com.eldercare.backend.medication.web.response.PrnBodies.PrnOrderSummaryBody(
                            s.prescriptionId(),
                            s.residentId(),
                            s.floorAreaId(),
                            s.medicationId(),
                            s.dosage(),
                            s.dosageUnit(),
                            s.indication(),
                            s.usesIn24h(),
                            s.maxDosesPer24h(),
                            s.lastAdministeredAt(),
                            s.canAdministerNow(),
                            s.earliestNextAllowedTime(),
                            s.medicationAvailable(),
                            s.requiresDoctorAgreement(),
                            awaiting);
                })
                .toList();
    }

    @GetMapping("/api/v1/prn-doctors")
    @ApiResponse(responseCode = "200", description = "OK")
    public java.util.List<com.eldercare.backend.medication.web.response.PrnBodies.PrnDoctorBody> doctors() {
        if (accounts == null) {
            return java.util.List.of();
        }
        return accounts.activeWithRole(com.eldercare.backend.common.Role.DOCTOR).stream()
                .map(a -> new com.eldercare.backend.medication.web.response.PrnBodies.PrnDoctorBody(
                        a.accountId(), names.of(a.accountId())))
                .toList();
    }

    @GetMapping("/api/v1/prn-administrations/awaiting-doctor-confirmation")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(
                responseCode = "403",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public java.util.List<com.eldercare.backend.medication.web.response.PrnBodies.PrnAdministrationBody>
            awaitingDoctorConfirmation() {
        requireDoctor();
        if (doctorConfirmations == null) {
            return java.util.List.of();
        }
        var awaiting = doctorConfirmations.awaiting(currentUser.accountId());
        var recorded = effectiveness.byAdministration(
                awaiting.stream().map(a -> a.getId()).toList());
        return awaiting.stream()
                .map(a -> com.eldercare.backend.medication.web.response.PrnBodies.PrnAdministrationBody.of(
                        prnService.toResponse(a), names::of, recorded.get(a.getId()), null))
                .toList();
    }

    /** api-006 {@code PrnDoctorConfirmationRequest}. */
    public record PrnDoctorConfirmationRequest(
            @jakarta.validation.constraints.Size(max = 2000) String note) {}

    @PostMapping("/api/v1/prescriptions/{id}/prn-administrations/{prnId}/doctor-confirmation")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Bác sĩ đã xác nhận", content = @Content),
        @ApiResponse(
                responseCode = "403",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "404",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public ResponseEntity<Void> confirmByDoctor(
            @PathVariable("id") Long prescriptionId,
            @PathVariable("prnId") Long prnId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody PrnDoctorConfirmationRequest body) {
        requireDoctor();
        doctorConfirmations.confirm(prescriptionId, prnId, body.note(), currentUser.accountId());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping("/api/v1/prescriptions/{id}/prn-administrations")
    @ApiResponse(responseCode = "200", description = "OK")
    public PrnHistoryBody getPrnHistory(@PathVariable("id") Long prescriptionId) {
        access.requireDoses(MedicationAccess.resident(prnService.residentOf(prescriptionId)));
        var history = prnService.getPrnHistory(prescriptionId);
        var recorded = effectiveness.byAdministration(
                history.getAdministrations().stream().map(a -> a.getId()).toList());
        return PrnHistoryBody.of(
                history,
                names::of,
                recorded,
                confirmationsOf(history.getAdministrations().stream()
                        .map(a -> a.getId())
                        .toList()),
                effectiveness.indicationOf(prescriptionId),
                guidance == null ? null : guidance.decisionOf(prescriptionId).orElse(null));
    }

    /** api-006 {@code PrnEffectivenessRequest}. */
    public record PrnEffectivenessRequest(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 2000)
            String effectiveness) {}

    @PostMapping("/api/v1/prescriptions/{id}/prn-administrations/{prnId}/effectiveness")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Đã ghi hiệu quả", content = @Content),
        @ApiResponse(
                responseCode = "404",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public ResponseEntity<Void> recordEffectiveness(
            @PathVariable("id") Long prescriptionId,
            @PathVariable("prnId") Long prnId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody PrnEffectivenessRequest body) {
        doseCommands.require(currentUser);
        effectiveness.record(prescriptionId, prnId, body.effectiveness(), currentUser.accountId());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/api/v1/prescriptions/{id}/prn-administrations")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Đã dùng", content = @Content),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = M07Problems.Prn.class))),
        @ApiResponse(
                responseCode = "422",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public ResponseEntity<Void> recordPrn(
            @PathVariable("id") Long prescriptionId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody NewPrnAdministrationRequest body) {
        doseCommands.require(currentUser);
        RecordPrnBody command = new RecordPrnBody();
        command.setAdministeredAt(body.administeredAt());
        command.setDosage(body.dosage());
        command.setReason(body.reason());
        command.setAdverseReaction(body.adverseReaction());
        command.setNote(body.note());
        // Ghi theo báo lại (FR-027): người báo lại ghi bằng họ tên
        if (body.basis() == ResultBasis.REPORTED_BY_OTHERS && body.reportedBy() != null) {
            command.setReportedBy(body.reportedBy().fullName());
        }
        command.setRecordedAfterDisconnect(Boolean.TRUE.equals(body.recordedAfterDisconnect()));
        command.setAgreedDoctorId(body.agreedDoctorId());
        if (body.measurements() != null) {
            command.setMeasurements(body.measurements().stream()
                    .map(m -> new com.eldercare.backend.medication.api.dto.DoseMeasurement(m.code(), m.value()))
                    .toList());
        }
        prnService.recordPrn(prescriptionId, command, currentUser.accountId());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
