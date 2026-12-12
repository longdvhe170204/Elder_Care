package com.eldercare.backend.health;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.*;
import com.eldercare.backend.administration.shared.api.CatalogApi;
import com.eldercare.backend.administration.shared.api.dto.NewCatalogItem;
import com.eldercare.backend.administration.shared.api.dto.SharedKind;
import com.eldercare.backend.care.api.spi.VitalSignPort;
import com.eldercare.backend.care.api.spi.VitalSignPort.RecordingStatus;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.TestUsers;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * BR-M04-10: ChiSoPort.ghi trả DA_LUU / BI_CHAN / CHO_DO_LAI (S-06, FR-034).
 */
@Transactional
class BR_24_VitalSignPortIT extends com.eldercare.backend.health.VitalSignMeasurementTestBase {

    private static final Instant MEASURED_AT = Instant.parse("2026-11-02T08:00:00Z");

    @Autowired
    VitalSignPort vitalSignPort;

    @Autowired
    CatalogApi catalogs;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @MockitoSpyBean
    ParameterApi parameters;

    private long indicatorId;
    private CurrentUser nurseUser;

    @BeforeEach
    void setup() {
        doReturn(new ParameterValue(
                        ParameterCode.CFG_M06_03,
                        ParameterKind.TABLE,
                        JsonMapper.builder()
                                .build()
                                .readTree("{\"SPO2_PORT_TEST\":{\"VALUE\":{\"min\":0,\"max\":100}}}")))
                .when(parameters)
                .read(ParameterCode.CFG_M06_03);
        indicatorId = catalogs.create(
                        SharedKind.of("M06.VITAL_SIGN", Map.class).notDeletable(),
                        new NewCatalogItem<>(
                                "SPO2_PORT_TEST", "SpO2 Port", null, 0, Map.of("unit", "%", "vitalSign", true)))
                .id();
        catalogs.create(
                SharedKind.of("M06.VITAL_SIGN_COMPONENT", Map.class).notDeletable(),
                new NewCatalogItem<>("VALUE", "Giá trị", indicatorId, 0, Map.of("decimalPlaces", 0)));
        com.eldercare.backend.health.VitalSignTestThresholds.seed(jdbc, indicatorId);
        nurseUser = new TestUsers(jdbc, time).staff(Role.NURSING_STAFF).user();
        asMeasurementUser(nurseUser);
    }

    @Test
    void BR_24_dangerousValueWithoutImmediateActionReturnsAwaitingRemeasurement() {
        // SpO2 = 88 (nguy hiểm theo ngưỡng mặc định) → CHO_DO_LAI
        var result = vitalSignPort.record(
                TestUsers.nextId(),
                "SPO2_PORT_TEST",
                new BigDecimal("88.00"),
                Map.of(),
                MEASURED_AT,
                nurseUser.staffId().orElseThrow(),
                1001L,
                Optional.empty());

        assertThat(result.status()).isEqualTo(RecordingStatus.AWAITING_REMEASUREMENT);
    }
}
