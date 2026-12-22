package com.eldercare.backend.medication.web;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.spi.FamilyRelationshipApi;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.web.ProblemBody;
import com.eldercare.backend.medication.internal.family.domain.ConfirmBatchUseBody;
import com.eldercare.backend.medication.internal.family.domain.DisposeBatchBody;
import com.eldercare.backend.medication.internal.family.domain.ReceiveBatchBody;
import com.eldercare.backend.medication.internal.family.domain.ReturnBatchBody;
import com.eldercare.backend.medication.internal.family.service.FamilyMedicationService;
import com.eldercare.backend.medication.internal.family.service.LeftoverMedications;
import com.eldercare.backend.medication.internal.governance.service.MedicationAccess;
import com.eldercare.backend.medication.web.request.DoseRequests.PersonType;
import com.eldercare.backend.medication.web.request.FamilyMedicationRequests.ConfirmUseRequest;
import com.eldercare.backend.medication.web.request.FamilyMedicationRequests.DisposeRequest;
import com.eldercare.backend.medication.web.request.FamilyMedicationRequests.NotifyRunningLowRequest;
import com.eldercare.backend.medication.web.request.FamilyMedicationRequests.ReceiveFamilyMedicationRequest;
import com.eldercare.backend.medication.web.request.FamilyMedicationRequests.ReturnFamilyMedicationRequest;
import com.eldercare.backend.medication.web.request.ReasonRequest;
import com.eldercare.backend.medication.web.response.FamilyMedicationBatchBody;
import com.eldercare.backend.medication.web.response.LeftoverMedicationResidentBody;
import com.eldercare.backend.resident.api.ResidentApi;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** Thuốc gia đình gửi theo api-006 (thẻ {@code family-medication}; FR-040 → FR-046; Q-393 không theo dõi số còn). */
@RestController
@Tag(name = "family-medication")
public class FamilyMedicationController {

    private static final String PROBLEM = "application/problem+json";

    private final FamilyMedicationService familyMedicationService;
    private final CurrentUser currentUser;
    private final PermissionApi permissions;

    private final MedicationAccess access;
    private final LeftoverMedications leftovers;
    private final ResidentApi residents;
    private final FamilyRelationshipApi family;

    @Autowired
    public FamilyMedicationController(
            FamilyMedicationService familyMedicationService,
            CurrentUser currentUser,
            PermissionApi permissions,
            MedicationAccess access,
            LeftoverMedications leftovers,
            ResidentApi residents,
            FamilyRelationshipApi family) {
        this.familyMedicationService = familyMedicationService;
        this.currentUser = currentUser;
        this.permissions = permissions;
        this.access = access;
        this.leftovers = leftovers;
        this.residents = residents;
        this.family = family;
    }

    /** Tiếp nhận, báo sắp hết, dùng hết, hoàn trả, hủy thuộc thao tác kho/vật lý của Điều dưỡng (mục 11.4). */
    /** Tiếp nhận thuốc gia đình gửi chỉ Bác sĩ (D yêu cầu 2026-12-22, thay mục 11.4: trước đây chỉ Điều dưỡng). */
    private void requireDoctorIntake(String message) {
        if (!currentUser.roles().contains(Role.DOCTOR)
                || !permissions
                        .permissions(currentUser)
                        .contains(new PermissionKey(Function.MEDICATION_RECONCILIATION, Operation.CREATE))) {
            throw new PermissionDeniedException("PERMISSION_DENIED", message, Map.of("failedLayer", "ROLE"));
        }
    }

    private void requireNursingIntake(Operation operation, String message) {
        if (!currentUser.roles().contains(Role.NURSING_STAFF)
                || !permissions
                        .permissions(currentUser)
                        .contains(new PermissionKey(Function.MEDICATION_RECONCILIATION, operation))) {
            throw new PermissionDeniedException("PERMISSION_DENIED", message, Map.of("failedLayer", "ROLE"));
        }
    }

    /** Xác nhận sử dụng, chỉ giữ hộ, ngừng sử dụng là quyết định chuyên môn của Bác sĩ hoặc Điều dưỡng (mục 11.4). */
    private void requireClinicalDecision(String message) {
        boolean clinicalRole =
                currentUser.roles().contains(Role.DOCTOR) || currentUser.roles().contains(Role.NURSING_STAFF);
        if (!clinicalRole
                || !permissions
                        .permissions(currentUser)
                        .contains(new PermissionKey(Function.MEDICATION_RECONCILIATION, Operation.CONFIRM))) {
            throw new PermissionDeniedException("PERMISSION_DENIED", message, Map.of("failedLayer", "ROLE"));
        }
    }

    private long residentOf(long batchId) {
        return familyMedicationService.getBatch(batchId).getResidentId();
    }

    @GetMapping("/api/v1/residents/{residentId}/family-medications")
    @ApiResponse(responseCode = "200", description = "OK")
    public List<FamilyMedicationBatchBody> listBatches(@PathVariable("residentId") Long residentId) {
        access.requireFamilyMedications(access.leftover(residentId));
        return familyMedicationService.listBatches(residentId).stream()
                .map(FamilyMedicationBatchBody::of)
                .toList();
    }

    @PostMapping("/api/v1/residents/{residentId}/family-medications")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Chờ đối chiếu", content = @Content),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public ResponseEntity<Void> receiveBatch(
            @PathVariable("residentId") Long residentId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody ReceiveFamilyMedicationRequest body) {
        requireDoctorIntake("Chỉ Bác sĩ có quyền tiếp nhận thuốc gia đình gửi (D yêu cầu 2026-12-22)");
        access.requireFamilyIntake(MedicationAccess.resident(residentId));
        ReceiveBatchBody command = new ReceiveBatchBody();
        command.setMedicationId(body.medicationId());
        command.setCustomName(body.customName());
        command.setCustomActiveIngredient(body.customActiveIngredient());
        command.setCustomConcentration(body.concentration());
        command.setDosageForm(body.dosageForm());
        command.setRoute(body.route());
        command.setInitialQuantity(body.quantity());
        command.setUnit(body.unit());
        command.setExpiryDate(body.expiryDate());
        command.setPackagingCondition(body.packagingCondition());
        command.setHasPrescription(body.hasPrescription());
        command.setFileIds(body.fileIds());
        // Người giao là nhân viên mua hộ khi có đề nghị mua hộ (Q-139)
        command.setDelivererType(
                body.deliverer().type() == PersonType.STAFF
                        ? "PURCHASING_STAFF"
                        : body.deliverer().type() == null
                                ? null
                                : body.deliverer().type().name());
        command.setDelivererId(body.deliverer().id());
        command.setDelivererName(body.deliverer().fullName());
        command.setRelationship(body.deliverer().relationship());
        command.setPurchaseRequestId(body.purchaseAssistanceId());
        if (body.intakeChecks() != null) {
            command.setLabelOk(body.intakeChecks().labelOk());
            command.setExpiryOk(body.intakeChecks().expiryOk());
            command.setPackagingOk(body.intakeChecks().packagingOk());
            command.setNameOk(body.intakeChecks().nameOk());
        }
        command.setReceivedAt(body.receivedAt());
        if (body.reconciliationOrder() != null) {
            var ro = body.reconciliationOrder();
            var order = new ReceiveBatchBody.ReconciliationOrderBody();
            order.setReason(ro.reason() == null ? null : ro.reason().name());
            order.setReasonDetail(ro.reasonDetail());
            order.setFacilityName(ro.facilityName());
            order.setPrescriberName(ro.prescriberName());
            order.setPrescribedAt(ro.prescribedAt());
            order.setComparisonSource(ro.comparisonSource());
            order.setAttachmentFileId(ro.attachmentFileId());
            order.setAttachmentName(ro.attachmentName());
            order.setNurseNote(ro.nurseNote());
            order.setNewPrescription(
                    ro.newPrescription() == null ? null : M07RequestMapper.prescription(ro.newPrescription()));
            command.setReconciliationOrder(order);
        }
        if (body.prnOrder() != null) {
            command.setPrnOrder(M07RequestMapper.prescription(body.prnOrder()));
        }
        familyMedicationService.receiveBatch(residentId, command, currentUser.accountId());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping("/api/v1/family-medications/leftovers")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true),
        @ApiResponse(
                responseCode = "403",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public List<LeftoverMedicationResidentBody> leftovers() {
        if (!currentUser.roles().contains(Role.NURSING_STAFF)) {
            throw new PermissionDeniedException(
                    "PERMISSION_DENIED",
                    "Chỉ Điều dưỡng xem thuốc chờ hoàn trả (Q-536)",
                    Map.of("failedLayer", "ROLE"));
        }
        return leftovers.residentIds().stream()
                .filter(access::seesLeftover)
                .map(id -> {
                    var identity = residents.identity(id);
                    List<Long> members = family.activeMembersOf(id);
                    var names = family.familyMemberNames(members);
                    return new LeftoverMedicationResidentBody(
                            id,
                            identity.profileCode(),
                            identity.fullName(),
                            members.stream()
                                    .filter(names::containsKey)
                                    .map(m -> new LeftoverMedicationResidentBody.LeftoverRecipient(m, names.get(m)))
                                    .toList());
                })
                .toList();
    }

    @GetMapping("/api/v1/family-medications/{id}")
    @ApiResponse(responseCode = "200", description = "OK")
    public FamilyMedicationBatchBody getBatch(@PathVariable("id") Long id) {
        var batch = familyMedicationService.getBatch(id);
        access.requireFamilyMedications(access.leftover(batch.getResidentId()));
        return FamilyMedicationBatchBody.of(batch);
    }

    @PostMapping("/api/v1/family-medications/{id}/confirm-use")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Được sử dụng", content = @Content),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public ResponseEntity<Void> confirmUse(
            @PathVariable("id") Long id,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody ConfirmUseRequest body) {
        requireClinicalDecision("Chỉ Bác sĩ hoặc Điều dưỡng xác nhận sử dụng thuốc gia đình gửi (11.4)");
        access.requireFamilyDecision(access.leftover(residentOf(id)));
        ConfirmBatchUseBody command = new ConfirmBatchUseBody();
        command.setPrescriptionIds(body.prescriptionIds());
        command.setMedicationId(body.medicationId());
        command.setPackagingRecognizable(body.packagingRecognizable());
        command.setBasis(body.basis() == null ? null : body.basis().name());
        familyMedicationService.confirmUse(id, command, currentUser.accountId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/api/v1/family-medications/{id}/hold-only")
    @ApiResponse(responseCode = "200", description = "Chỉ giữ hộ", content = @Content)
    public ResponseEntity<Void> holdOnly(
            @PathVariable("id") Long id,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody ReasonRequest body) {
        requireClinicalDecision("Chỉ Bác sĩ hoặc Điều dưỡng chuyển giữ hộ thuốc gia đình gửi (11.4)");
        access.requireFamilyDecision(access.leftover(residentOf(id)));
        familyMedicationService.holdOnly(id, body.reason(), currentUser.accountId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/api/v1/family-medications/{id}/stop-use")
    @ApiResponse(responseCode = "200", description = "Chỉ giữ hộ", content = @Content)
    public ResponseEntity<Void> stopUse(
            @PathVariable("id") Long id,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody ReasonRequest body) {
        requireClinicalDecision("Chỉ Bác sĩ hoặc Điều dưỡng ngừng sử dụng thuốc gia đình gửi (11.4)");
        access.requireFamilyDecision(access.leftover(residentOf(id)));
        familyMedicationService.stopUse(id, body.reason(), currentUser.accountId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/api/v1/family-medications/{id}/mark-depleted")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Đã dùng hết", content = @Content),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public ResponseEntity<Void> markDepleted(
            @PathVariable("id") Long id,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        requireNursingIntake(Operation.UPDATE, "Chỉ Điều dưỡng ghi dùng hết thuốc gia đình gửi (11.4)");
        access.requireFamilyHandling(access.leftover(residentOf(id)));
        familyMedicationService.markDepleted(id, currentUser.accountId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/api/v1/family-medications/{id}/notify-running-low")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Đã gửi yêu cầu thông báo", content = @Content),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public ResponseEntity<Void> notifyRunningLow(
            @PathVariable("id") Long id,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody(required = false) NotifyRunningLowRequest body) {
        requireNursingIntake(Operation.UPDATE, "Chỉ Điều dưỡng báo gia đình sắp hết thuốc (11.4)");
        access.requireFamilyHandling(access.leftover(residentOf(id)));
        familyMedicationService.notifyRunningLow(id, body == null ? null : body.note(), currentUser.accountId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/api/v1/family-medications/{id}/return")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Đã hoàn trả", content = @Content),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public ResponseEntity<Void> returnBatch(
            @PathVariable("id") Long id,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody ReturnFamilyMedicationRequest body) {
        requireNursingIntake(Operation.UPDATE, "Chỉ Điều dưỡng hoàn trả thuốc gia đình gửi (11.4)");
        access.requireFamilyHandling(access.leftover(residentOf(id)));
        ReturnBatchBody command = new ReturnBatchBody();
        command.setQuantity(body.quantity());
        command.setRecipientName(body.recipient().fullName());
        command.setRelationship(body.recipient().relationship());
        command.setReturnedAt(body.returnedAt());
        command.setWitness(body.witness());
        familyMedicationService.returnBatch(id, command, currentUser.accountId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/api/v1/family-medications/{id}/dispose")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Đã hủy theo yêu cầu gia đình", content = @Content),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    public ResponseEntity<Void> disposeBatch(
            @PathVariable("id") Long id,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody DisposeRequest body) {
        requireNursingIntake(Operation.UPDATE, "Chỉ Điều dưỡng hủy thuốc gia đình gửi (11.4)");
        access.requireFamilyHandling(access.leftover(residentOf(id)));
        DisposeBatchBody command = new DisposeBatchBody();
        command.setQuantity(body.quantity());
        command.setKind(body.kind() == null ? null : body.kind().name());
        command.setRepresentativeId(body.representativeId());
        command.setRequestMethod(body.requestMethod());
        command.setWitness(body.witness());
        command.setReason(body.reason());
        familyMedicationService.disposeBatch(id, command, currentUser.accountId());
        return ResponseEntity.ok().build();
    }
}
