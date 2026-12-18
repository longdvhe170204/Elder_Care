package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.admission.api.spi.FinalPeriodPort;
import com.eldercare.backend.billing.api.FinalPeriodCostApi;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.*;
import java.sql.Timestamp;
import java.time.*;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@Import(CostWorkflowIT.Users.class)
@org.springframework.test.context.event.RecordApplicationEvents
class FinalPeriodIT extends MySqlIntegrationTestBase {
    @Autowired
    FinalPeriodPort port;

    @Autowired
    FinalPeriodCostApi conditions;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    SwitchableUser current;

    @Autowired
    com.eldercare.backend.billing.internal.finalperiod.service.FinalPeriodService service;

    @Autowired
    com.eldercare.backend.billing.internal.finalperiod.service.CostStatusParticipant participant;

    @Autowired
    com.eldercare.backend.billing.internal.finalperiod.service.FinalBillingWindow window;

    @Autowired
    com.eldercare.backend.administration.shared.api.ResidentModuleStateApi states;

    @Autowired
    com.eldercare.backend.administration.shared.api.RecordEventApi changes;

    @Autowired
    com.eldercare.backend.billing.internal.period.persistence.CostStatementStore statements;

    @Autowired
    com.eldercare.backend.billing.internal.item.service.CostDestination destination;

    @MockitoSpyBean
    com.eldercare.backend.resident.api.ResidentApi residents;

    @MockitoSpyBean
    com.eldercare.backend.admission.api.ResidencyDayApi days;

    @MockitoSpyBean
    com.eldercare.backend.admission.api.ResidencyEndingReadApi endings;

    @MockitoSpyBean
    com.eldercare.backend.administration.auditlog.api.AuditLogApi audit;

    @Autowired
    org.springframework.transaction.PlatformTransactionManager transactions;

    @Autowired
    com.eldercare.backend.billing.internal.finalperiod.service.FinalPeriodDailyTask daily;

    @MockitoSpyBean
    com.eldercare.backend.billing.internal.finalperiod.persistence.FinalPeriodStore finalStore;

    @MockitoSpyBean
    com.eldercare.backend.billing.internal.item.service.CostRecalculationService recalculation;

    long resident;
    LocalDate end;

    @BeforeEach
    void setup() {
        current.set(new TestUsers(jdbc, time).staff(Role.OFFICE_STAFF).user());
        resident = TestUsers.nextId();
        end = time.today().plusDays(5);
        doReturn(false).when(residents).isFinalStatus(resident);
        doReturn(List.of()).when(days).daysBetween(eq(resident), any(), any());
    }

    @Autowired
    org.springframework.test.context.event.ApplicationEvents events;

    @Test
    void FR_035_overdueDaysRemainRequiredAndBillableOnlyForPreparingEnding() {
        end = time.today().minusDays(2);
        long statement = port.createDraft(resident, end);
        fee(statement, end, "FINALIZED", "");
        finalizeTable(statement);
        var todayEnd = end.plusDays(1);
        var required = List.of(
                new com.eldercare.backend.admission.api.dto.ResidencyDayView(
                        end, 1L, 1L, "PRESENT", null, false, false, false, false),
                new com.eldercare.backend.admission.api.dto.ResidencyDayView(
                        todayEnd, 1L, 1L, "PRESENT", null, false, false, false, true));
        doReturn(required).when(days).daysBetween(eq(resident), any(), any());
        doReturn(Optional.of(new com.eldercare.backend.admission.api.dto.ResidencyEndingView(
                        1, resident, com.eldercare.backend.admission.api.dto.EndCase.DISCHARGE, end, end.plusDays(1))))
                .when(endings)
                .preparing(resident);
        doReturn(Optional.of(end)).when(days).billingStopDate(resident);
        assertThat(conditions.finalPeriodCondition(resident).satisfied()).isFalse();
        assertThat(window.overdueBillable(resident, todayEnd)).isTrue();
        assertThat(window.overdueBillable(resident, time.today())).isFalse();
        doReturn(true).when(residents).isFinalStatus(resident);
        assertThat(window.overdueBillable(resident, todayEnd)).isFalse();
    }

    @Test
    void FR_035_dailyReminderIsIdempotentAndNeverCreatesCharges() {
        end = time.today().minusDays(1);
        port.createDraft(resident, end);
        doReturn(List.of(resident)).when(finalStore).trackedResidents();
        assertThat(daily.run(time.now())).isEqualTo(1);
        assertThat(daily.run(time.now())).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM cost_item WHERE resident_id=?", Long.class, resident))
                .isZero();
        doReturn(true).when(residents).isFinalStatus(resident);
        assertThat(daily.run(time.now().plusSeconds(86400))).isZero();
    }

    @Test
    void Q_459_monthlyResidencyFeeCoversEveryDayOfItsMonth() {
        end = time.today().withDayOfMonth(time.today().lengthOfMonth());
        long statement = port.createDraft(resident, end);
        var required = List.of(
                new com.eldercare.backend.admission.api.dto.ResidencyDayView(
                        end.minusDays(1), 1L, 1L, "PRESENT", null, false, false, false, false),
                new com.eldercare.backend.admission.api.dto.ResidencyDayView(
                        end, 1L, 1L, "ABSENT", null, false, false, false, false));
        doReturn(required).when(days).daysBetween(eq(resident), any(), any());
        var month = java.time.YearMonth.from(end);
        // một khoản cả tháng ghi ngày đầu tháng phủ cả hai ngày cuối tháng
        fee(statement, end.withDayOfMonth(1), "FINALIZED", "", resident + ":" + month, "MONTH");
        finalizeTable(statement);

        assertThat(conditions.finalPeriodCondition(resident).satisfied()).isTrue();
    }

    @Test
    void Q_472_monthItemChargedByDays_coversOnlyChargedDays() {
        // Demo BF-10 (2026-12-06): kỳ cuối chốt tới ngày 5 (khoản cả tháng thu 5/31 ngày), đổi ngày kết thúc sang ngày
        // 6
        // thì ngày 6 chưa có phí, điều kiện (a) phải Chưa đạt
        end = time.today().withDayOfMonth(1).plusMonths(1).plusDays(5);
        long statement = port.createDraft(resident, end);
        var required = List.of(
                new com.eldercare.backend.admission.api.dto.ResidencyDayView(
                        end.minusDays(1), 1L, 1L, "PRESENT", null, false, false, false, false),
                new com.eldercare.backend.admission.api.dto.ResidencyDayView(
                        end, 1L, 1L, "PRESENT", null, false, false, false, false));
        doReturn(required).when(days).daysBetween(eq(resident), any(), any());
        var month = java.time.YearMonth.from(end);
        fee(
                statement,
                month.atDay(1),
                "FINALIZED",
                "",
                resident + ":" + month,
                "MONTH",
                "{\"chargedDays\":5,\"daysInMonth\":" + month.lengthOfMonth() + "}");
        finalizeTable(statement);

        var condition = conditions.finalPeriodCondition(resident);
        assertThat(condition.satisfied()).isFalse();
        assertThat(condition.reasons()).contains("Còn ngày lưu trú chưa có khoản phí thuộc bảng đã chốt");
    }

    @Autowired
    com.eldercare.backend.billing.internal.adjustment.service.CostAdjustmentService adjustments;

    @Test
    void Q_472_adjustmentFromEndDateChange_coversNewChargedDaysOnceFinalized() {
        // Demo BF-10 (2026-12-06): khoản cả tháng đã chốt không gom lại được; Hành chính lập điều chỉnh từ biến động
        // "đổi ngày kết thúc" (chargedDays 5 → 6), chốt bảng bổ sung thì ngày 6 có phí, điều kiện (a) Đạt
        end = time.today().withDayOfMonth(1).plusMonths(1).plusDays(5);
        long statement = port.createDraft(resident, end);
        var required = List.of(
                new com.eldercare.backend.admission.api.dto.ResidencyDayView(
                        end.minusDays(1), 1L, 1L, "PRESENT", null, false, false, false, false),
                new com.eldercare.backend.admission.api.dto.ResidencyDayView(
                        end, 1L, 1L, "PRESENT", null, false, false, false, false));
        doReturn(required).when(days).daysBetween(eq(resident), any(), any());
        var month = java.time.YearMonth.from(end);
        long item = fee(
                statement,
                month.atDay(1),
                "FINALIZED",
                "",
                resident + ":" + month,
                "MONTH",
                "{\"chargedDays\":5,\"daysInMonth\":" + month.lengthOfMonth() + "}");
        finalizeTable(statement);
        long change = changes.add(
                        com.eldercare.backend.billing.internal.adjustment.domain.PostFinalizationChange.KIND,
                        new com.eldercare.backend.administration.shared.api.dto.EntityRef("M11.COST_ITEM", item),
                        new com.eldercare.backend.administration.shared.api.dto.NewRecordEvent<>(
                                new com.eldercare.backend.billing.internal.adjustment.domain.PostFinalizationChange(
                                        "END_DATE_CHANGED",
                                        Map.of("chargedDays", 5, "daysInMonth", month.lengthOfMonth()),
                                        Map.of("chargedDays", 6, "daysInMonth", month.lengthOfMonth()),
                                        "END_DATE_CHANGED",
                                        time.now()),
                                null,
                                null,
                                true,
                                time.now(),
                                null,
                                time.now(),
                                null,
                                null))
                .id();

        long adjustment = adjustments.adjust(
                item, 20, "SOURCE_CHANGE", com.eldercare.backend.common.Reason.of("Đổi ngày kết thúc"), change);
        assertThat(conditions.finalPeriodCondition(resident).satisfied()).isFalse();

        long supplement = jdbc.queryForObject("SELECT statement_id FROM cost_item WHERE id=?", Long.class, adjustment);
        jdbc.update(
                "UPDATE cost_item SET status='FINALIZED',locked_at=? WHERE id=?",
                Timestamp.from(time.now()),
                adjustment);
        finalizeTable(supplement);
        assertThat(conditions.finalPeriodCondition(resident).satisfied()).isTrue();
    }

    @Test
    void Q_472_packageItemCoversEveryDayOfItsPackage() {
        end = time.today().withDayOfMonth(time.today().lengthOfMonth());
        long statement = port.createDraft(resident, end);
        var required = List.of(
                new com.eldercare.backend.admission.api.dto.ResidencyDayView(
                        end.minusDays(1), 1L, 1L, "PRESENT", null, false, false, false, false),
                new com.eldercare.backend.admission.api.dto.ResidencyDayView(
                        end, 1L, 1L, "PRESENT", null, false, false, false, false));
        doReturn(required).when(days).daysBetween(eq(resident), any(), any());
        var start = end.withDayOfMonth(1);
        // packageEnd ghi ngay lúc chèn: khoản FINALIZED đã khóa, trigger chặn mọi UPDATE sau đó (M11_ITEM_LOCKED)
        fee(statement, start, "FINALIZED", "", resident + ":P:" + start, "PACKAGE", "{\"packageEnd\":\"" + end + "\"}");
        finalizeTable(statement);

        assertThat(conditions.finalPeriodCondition(resident).satisfied()).isTrue();
    }

    @Test
    void Q_472_endDateChangeAndCancel_recalculateStopMonthsOldAndNew() {
        var first = java.time.YearMonth.from(end);
        var later = end.plusMonths(1);
        var second = java.time.YearMonth.from(later);

        port.createDraft(resident, end);
        verify(recalculation)
                .calendar(
                        resident,
                        first.minusMonths(1).atDay(1),
                        first.atEndOfMonth(),
                        "RESIDENCY_DAY",
                        "END_DATE_CHANGED");

        port.recalculate(resident, later);
        verify(recalculation, times(2))
                .calendar(
                        resident,
                        first.minusMonths(1).atDay(1),
                        first.atEndOfMonth(),
                        "RESIDENCY_DAY",
                        "END_DATE_CHANGED");
        verify(recalculation)
                .calendar(resident, first.atDay(1), second.atEndOfMonth(), "RESIDENCY_DAY", "END_DATE_CHANGED");

        port.cancelStop(resident);
        verify(recalculation, times(2))
                .calendar(resident, first.atDay(1), second.atEndOfMonth(), "RESIDENCY_DAY", "END_DATE_CHANGED");
    }

    /** Q-505: hồ sơ kết thúc của 004 với trường hợp đã cho, mốc dừng là {@code day}. */
    void ending(com.eldercare.backend.admission.api.dto.EndCase endCase, LocalDate day) {
        doReturn(Optional.of(new com.eldercare.backend.admission.api.dto.ResidencyEndingView(
                        1, resident, endCase, day, null)))
                .when(endings)
                .preparing(resident);
        doReturn(Optional.of(day)).when(days).billingStopDate(resident);
    }

    @Test
    void Q_505_earlyTermination_lastMonthChargedInFull_evenAfterEndingCompleted() {
        ending(com.eldercare.backend.admission.api.dto.EndCase.CONTRACT_TERMINATION, end);
        port.createDraft(resident, end);
        assertThat(window.prorateStop(resident)).isEmpty();

        // Kết thúc lưu trú xong thì không còn hồ sơ Đang chuẩn bị; tính lại tháng cuối vẫn thu đủ tháng
        doReturn(Optional.empty()).when(endings).preparing(resident);
        assertThat(window.prorateStop(resident)).isEmpty();
    }

    @Test
    void Q_505_contractExpiry_lastMonthByDaysUntilStop() {
        ending(com.eldercare.backend.admission.api.dto.EndCase.CONTRACT_EXPIRED, end);
        port.createDraft(resident, end);
        assertThat(window.prorateStop(resident)).contains(end);
    }

    @Test
    void Q_505_dateMovedToContractExpiry_backToByDays_cancelClearsIt() {
        ending(com.eldercare.backend.admission.api.dto.EndCase.CONTRACT_TERMINATION, end);
        port.createDraft(resident, end);
        var later = end.plusMonths(1);
        ending(com.eldercare.backend.admission.api.dto.EndCase.CONTRACT_EXPIRED, later);
        port.recalculate(resident, later);
        assertThat(window.prorateStop(resident)).contains(later);

        ending(com.eldercare.backend.admission.api.dto.EndCase.CONTRACT_TERMINATION, end);
        port.recalculate(resident, end);
        port.cancelStop(resident);
        doReturn(Optional.empty()).when(endings).preparing(resident);
        doReturn(Optional.empty()).when(days).billingStopDate(resident);
        assertThat(window.prorateStop(resident)).isEmpty();
        assertThat(window.stopDate(resident)).isEmpty();
    }

    @Test
    void Q_505_deathDuringEarlyTermination_lastMonthByDaysUntilDeath() {
        ending(com.eldercare.backend.admission.api.dto.EndCase.CONTRACT_TERMINATION, end);
        port.createDraft(resident, end);
        service.death(resident, time.now());
        assertThat(window.prorateStop(resident)).contains(time.today());
    }

    @Autowired
    com.eldercare.backend.billing.internal.provision.domain.CostForBalancePort forBalance;

    /**
     * Q-556: bảng kỳ cuối thường là bảng tháng có sẵn được dùng lại, nên lần gom tính từ lúc lập hồ sơ kết thúc, không từ lúc
     * tạo bảng; đổi ngày kết thúc không đổi mốc đó.
     */
    @Test
    void Q_556_reusedMonthStatement_gatherStartsWhenTheEndingIsRecorded() {
        var now = time.now();
        var month = java.time.YearMonth.from(end);
        var tx = new org.springframework.transaction.support.TransactionTemplate(transactions);
        long billed = tx.execute(x -> destination
                .regular(resident, month.minusMonths(2), current.accountId())
                .id());
        long late = tx.execute(x -> destination
                .regular(resident, month.minusMonths(1), current.accountId())
                .id());
        long reused = tx.execute(
                x -> destination.regular(resident, month, current.accountId()).id());
        jdbc.update(
                "UPDATE cost_statement SET created_at=? WHERE id=?",
                java.sql.Timestamp.from(now.minusSeconds(10 * 86400)),
                reused);
        statements.finalizeStatement(billed, current.accountId(), now.minusSeconds(86400), Map.of());

        assertThat(port.createDraft(resident, end)).isEqualTo(reused);
        statements.finalizeStatement(late, current.accountId(), time.now().plusSeconds(1), Map.of());
        port.recalculate(resident, end.plusDays(1));

        assertThat(forBalance.endingStatements(resident))
                .extracting(com.eldercare.backend.billing.api.dto.CostStatementView::id)
                .containsExactly(late);
    }

    String status(String table, long id) {
        return jdbc.queryForObject("SELECT status FROM " + table + " WHERE id=?", String.class, id);
    }

    void finalizeTable(long statement) {
        statements.finalizeStatement(statement, current.accountId(), time.now(), Map.of());
    }

    long fee(long statement, LocalDate day, String status, String flags) {
        return fee(statement, day, status, flags, resident + ":" + day, "DAY");
    }

    long fee(long statement, LocalDate day, String status, String flags, String sourceId, String unit) {
        return fee(statement, day, status, flags, sourceId, unit, "{}");
    }

    long fee(
            long statement,
            LocalDate day,
            String status,
            String flags,
            String sourceId,
            String unit,
            String sourceValues) {
        long id = TestUsers.nextId();
        long period = statements.statement(statement).periodId();
        jdbc.update(
                """
                INSERT INTO cost_item(id,resident_id,statement_id,period_id,cost_type,origin,source_type,source_id,
                  billing_unit,description,incurred_on,quantity,unit,unit_price,amount,source_values,flags,unique_key,status,locked_at,created_at,created_by)
                VALUES (?,?,?,?,'RESIDENCY_FEE','EVENT_BASED','RESIDENCY_DAY',?,?,'Phí lưu trú',?,1,'ngày',100,100,?,?,?,?, ?,?,?)
                """,
                id,
                resident,
                statement,
                period,
                sourceId,
                unit,
                day,
                sourceValues,
                flags,
                "RESIDENCY_DAY:" + sourceId + ":" + unit,
                status,
                status.equals("FINALIZED") ? Timestamp.from(time.now()) : null,
                Timestamp.from(time.now()),
                current.accountId());
        return id;
    }

    long manual(long statement, String flags) {
        long id = TestUsers.nextId();
        jdbc.update(
                """
                INSERT INTO cost_item(id,resident_id,statement_id,period_id,cost_type,origin,description,incurred_on,
                  quantity,unit,amount,reason,flags,created_at,created_by)
                VALUES (?,?,?,?,'OTHER','MANUAL','Khoản kiểm thử',?,1,'khoản',100,'Kiểm thử',?,?,?)
                """,
                id,
                resident,
                statement,
                statements.statement(statement).periodId(),
                end,
                flags,
                Timestamp.from(time.now()),
                current.accountId());
        return id;
    }
}
