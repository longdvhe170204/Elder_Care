package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;

import com.eldercare.backend.admission.api.ContractReadApi;
import com.eldercare.backend.admission.api.ResidencyDayApi;
import com.eldercare.backend.admission.api.dto.ContractContentView;
import com.eldercare.backend.billing.internal.source.domain.BillingSourceKey;
import com.eldercare.backend.billing.internal.source.domain.IndexedBillingSource;
import com.eldercare.backend.billing.internal.source.domain.SourceCostSelection;
import com.eldercare.backend.billing.internal.source.persistence.BillingSourceIndexStore;
import com.eldercare.backend.billing.internal.source.service.SourceCostCommands;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.SwitchableUser;
import com.eldercare.backend.support.TestUsers;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Q-306 (sửa 2026-11-29, FR-005): lệnh của hệ thống lập khoản Nháp không cần tài khoản người dùng, ghi người tạo là hệ
 * thống (0), bảng được lập cùng khoản đầu tiên, và lập lại cùng đơn vị nguồn thì bị bỏ qua (FR-006).
 */
@Transactional
@Import(CostWorkflowIT.Users.class)
class SystemCreatedCostIT extends MySqlIntegrationTestBase {
    private static final LocalDate DAY = LocalDate.of(2026, 10, 5);

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    SwitchableUser current;

    @Autowired
    BillingSourceIndexStore index;

    @Autowired
    SourceCostCommands commands;

    @MockitoSpyBean
    ContractReadApi contracts;

    @MockitoSpyBean
    ResidencyDayApi residencyDays;

    long resident;
    long diaper;

    @BeforeEach
    void fixture() {
        // Job M11 chạy bằng người dùng Bộ lập lịch (FR-045): nhật ký phải có căn cứ, không có tài khoản Hành chính
        current.set(com.eldercare.backend.administration.account.internal.auth.domain.SchedulerUser.INSTANCE);
        resident = TestUsers.nextId();
        doReturn(Optional.of(new ContractContentView(
                        TestUsers.nextId(),
                        1,
                        LocalDate.of(2026, 1, 1),
                        null,
                        JsonMapper.builder().build().readTree("{}"),
                        Map.of())))
                .when(contracts)
                .contentAtDate(eq(resident), any());
        doReturn(Optional.empty()).when(residencyDays).billingStopDate(resident);
        String name = "Tã người lớn " + UUID.randomUUID();
        jdbc.update(
                "INSERT INTO catalog_item (catalog_type, module, name, status, attributes)"
                        + " VALUES ('M02.SERVICE', 'M02', ?, 'ACTIVE', ?)",
                name,
                "{\"type\":\"CONSUMABLE\",\"unit\":\"gói\",\"billingPeriod\":\"OCCURRENCE\",\"careLevelCode\":null,\"roomTypeId\":null,\"medicationId\":null}");
        diaper = jdbc.queryForObject(
                "SELECT id FROM catalog_item WHERE catalog_type='M02.SERVICE' AND name=? ORDER BY id DESC LIMIT 1",
                Long.class,
                name);
        jdbc.update(
                "INSERT INTO price_version (service_id, unit_price, effective_from, effective_to, referenced)"
                        + " VALUES (?, 20000, '2000-01-01', NULL, FALSE)",
                diaper);
        index.insertIfAbsent(
                new IndexedBillingSource(
                        "CARE_TASK_RESULT",
                        "sys-" + resident,
                        "UNIT",
                        resident,
                        DAY,
                        Instant.parse("2026-10-05T02:00:00Z"),
                        diaper,
                        null,
                        new BigDecimal("1"),
                        null),
                time.now());
    }

    private SourceCostSelection selection() {
        return new SourceCostSelection(
                resident,
                "CARE_TASK_RESULT",
                null,
                List.of(new BillingSourceKey("sys-" + resident, "UNIT")),
                null,
                null);
    }

    @Test
    void systemCreatesADraftItemWithTheSystemActorAndItsStatement() {
        var result = commands.createBySystem(selection());

        assertThat(result.succeededIds()).hasSize(1);
        var row = jdbc.queryForMap(
                "SELECT status, created_by, statement_id FROM cost_item WHERE id=?",
                result.succeededIds().get(0));
        assertThat(row.get("status")).isEqualTo("DRAFT");
        assertThat(((Number) row.get("created_by")).longValue()).isEqualTo(SourceCostCommands.SYSTEM_ACTOR);
        assertThat(jdbc.queryForObject(
                        "SELECT resident_id FROM cost_statement WHERE id=?",
                        Long.class,
                        ((Number) row.get("statement_id")).longValue()))
                .isEqualTo(resident);
    }

    @Test
    void FR_006_runningTheSystemCommandAgainCreatesNothing() {
        commands.createBySystem(selection());

        var again = commands.createBySystem(selection());

        assertThat(again.succeededIds()).isEmpty();
        assertThat(again.skipped())
                .singleElement()
                .extracting(s -> s.errorCode())
                .isEqualTo("COST_ITEM_ALREADY_EXISTS");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM cost_item WHERE resident_id=?", Long.class, resident))
                .isEqualTo(1);
    }
}
