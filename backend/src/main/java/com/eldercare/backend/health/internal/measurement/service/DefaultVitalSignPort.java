package com.eldercare.backend.health.internal.measurement.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.shared.api.CatalogApi;
import com.eldercare.backend.care.api.spi.VitalSignPort;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.health.api.dto.RecordVitalSignCommand;
import com.eldercare.backend.health.api.dto.VitalSignConfirmationStatus;
import com.eldercare.backend.health.internal.catalog.domain.HealthCatalogs;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cài {@link VitalSignPort} của 005 (contracts module-interfaces 005 mục 2.1; BR-M04-10, FR-034, research S-06): ghi giá
 * trị của công việc đo vào bản ghi chỉ số. {@code vitalSignType} là mã chỉ số trong danh mục. Phải đủ đúng các
 * thành phần của chỉ số, thiếu hay thừa thì chặn.
 */
@Service
class DefaultVitalSignPort implements VitalSignPort {

    private final VitalSignMeasurementService measurements;
    private final CatalogApi catalogs;
    private final CurrentUser currentUser;

    DefaultVitalSignPort(VitalSignMeasurementService measurements, CatalogApi catalogs, CurrentUser currentUser) {
        this.measurements = measurements;
        this.catalogs = catalogs;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public RecordingResult record(
            long residentId,
            String vitalSignType,
            BigDecimal value,
            Map<String, BigDecimal> componentValues,
            Instant measuredAt,
            long measuredById,
            long taskId,
            Optional<Instant> deviceAt) {
        var indicator = catalogs.findByCode(HealthCatalogs.VITAL_SIGN, null, vitalSignType);
        if (indicator.isEmpty()) {
            return blocked("Loại công việc khai mã chỉ số \"" + vitalSignType + "\" không có trong danh mục");
        }
        var components = catalogs.list(
                HealthCatalogs.VITAL_SIGN_COMPONENT, indicator.get().id(), false);
        var codes = components.stream().map(c -> c.code()).collect(Collectors.toSet());
        var values = componentValues;
        if (values.isEmpty() && codes.size() == 1 && value != null)
            values = Map.of(components.getFirst().code(), value);
        if (!values.keySet().equals(codes)) {
            return blocked(indicator.get().name() + " cần đủ giá trị: "
                    + components.stream().map(c -> c.name()).collect(Collectors.joining(", ")));
        }
        var command = new RecordVitalSignCommand(
                residentId,
                indicator.get().id(),
                measuredAt,
                currentUser.accountId(),
                values,
                false,
                taskId,
                deviceAt.orElse(null),
                deviceAt.isPresent(),
                null);
        try {
            var record = measurements.record(command, currentUser);
            boolean awaiting = record.confirmationStatus() == VitalSignConfirmationStatus.AWAITING_REMEASUREMENT;
            return new RecordingResult(
                    awaiting ? RecordingStatus.AWAITING_REMEASUREMENT : RecordingStatus.SAVED,
                    Optional.of(record.id()),
                    Optional.empty(),
                    awaiting ? Optional.of(record.id()) : Optional.empty());
        } catch (BusinessException e) {
            if ("OUT_OF_PHYSICAL_RANGE".equals(e.errorCode())) return blocked(e.getMessage());
            throw e;
        }
    }

    private static RecordingResult blocked(String reason) {
        return new RecordingResult(RecordingStatus.BLOCKED, Optional.empty(), Optional.of(reason), Optional.empty());
    }
}
