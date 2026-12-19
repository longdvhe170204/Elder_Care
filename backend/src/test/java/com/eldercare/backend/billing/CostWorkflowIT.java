package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.billing.internal.item.domain.CostItemSelection;
import com.eldercare.backend.billing.internal.item.service.CostItemService;
import com.eldercare.backend.billing.internal.period.service.CostStatementService;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.*;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.*;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.event.*;
import org.springframework.transaction.annotation.Transactional;

/** T016: trạng thái/quyền thật, MySQL thật; không lập nguồn hoặc khoản bằng job. */
@Transactional
@Import(CostWorkflowIT.Users.class)
@RecordApplicationEvents
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
class CostWorkflowIT extends MySqlIntegrationTestBase {
    @TestConfiguration(proxyBeanMethods = false)
    static class Users {
        @Bean
        @Primary
        SwitchableUser costWorkflowUser() {
            return new SwitchableUser();
        }
    }

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    SwitchableUser current;

    @Autowired
    CostItemService items;

    @Autowired
    CostStatementService statements;

    @Autowired
    com.eldercare.backend.billing.internal.item.service.CostQueries queries;

    @Autowired
    com.eldercare.backend.billing.internal.provision.domain.CostForBalancePort forBalance;

    @Autowired
    com.eldercare.backend.billing.internal.period.service.CostStatementBatch batch;

    @Autowired
    ApplicationEvents events;

    @Autowired
    org.springframework.test.web.servlet.MockMvc mvc;

    @Autowired
    org.springframework.transaction.PlatformTransactionManager transactions;

    @Autowired
    com.eldercare.backend.billing.internal.period.service.CostLock costLock;

    @Autowired
    com.eldercare.backend.billing.internal.period.service.CostDailyTask calendar;

    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    AuditLogApi audit;

    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    com.eldercare.backend.resident.api.ResidentApi residentApi;

    @Autowired
    com.eldercare.backend.administration.shared.api.ResidentModuleStateApi states;

    TestUsers.TestUser office, manager;
    long period, statement, resident;
    YearMonth billedMonth;

    @BeforeEach
    void fixture() {
        // Fixture chỉ tạo bảng/khoản 010, không tạo hồ sơ 001. Không quét hồ sơ sót của IT khác.
        org.mockito.Mockito.doReturn(List.of()).when(residentApi).byStatus(org.mockito.ArgumentMatchers.anySet());
        var users = new TestUsers(jdbc, time);
        office = users.staff(Role.OFFICE_STAFF);
        manager = users.staff(Role.NURSING_HOME_MANAGER);
        current.set(office.user());
        resident = TestUsers.nextId();
        period = TestUsers.nextId();
        statement = TestUsers.nextId();
        long seed = Math.floorMod(resident, 12000);
        var month = YearMonth.of(1000 + (int) seed / 12, 1 + (int) seed % 12);
        billedMonth = month;
        var at = Timestamp.from(time.now());
        jdbc.update("""
                INSERT INTO cost_statement(id,kind,period_month,period_starts_on,period_ends_on,
                  status,unique_key,created_at)
                VALUES (?,'PERIOD',?,?,?,'AWAITING_FINALIZATION',?,?)
                """, period, month.toString(), month.atDay(1), month.atEndOfMonth(), "PERIOD:" + month, at);
        jdbc.update("""
                INSERT INTO cost_statement(id,kind,period_id,resident_id,statement_type,unique_key,created_at)
                VALUES (?,'STATEMENT',?,?,'REGULAR',?,?)
                """, statement, period, resident, "STATEMENT:" + period + ":" + resident + ":REGULAR", at);
    }

    long item(String origin, Long amount, String flags) {
        long id = TestUsers.nextId();
        String source = "source-" + id;
        jdbc.update(
                """
                INSERT INTO cost_item(id,resident_id,statement_id,period_id,cost_type,origin,
                  source_type,source_id,billing_unit,description,incurred_on,quantity,unit,unit_price,
                  amount,flags,unique_key,reason,created_at,created_by)
                VALUES (?,?,?,?,'SERVICE',?,?,?,?, 'Dịch vụ kiểm thử',?,1,'UNIT',?,?,?,?, 'Kiểm thử',?,?)
                """,
                id,
                resident,
                statement,
                period,
                origin,
                origin.equals("EVENT_BASED") ? "CARE_TASK_RESULT" : null,
                origin.equals("EVENT_BASED") ? source : null,
                origin.equals("EVENT_BASED") ? "UNIT" : null,
                billedMonth.atDay(1),
                amount,
                amount,
                flags,
                origin.equals("EVENT_BASED") ? "CARE_TASK_RESULT:" + source + ":UNIT" : null,
                Timestamp.from(time.now()),
                office.accountId());
        return id;
    }

    CostItemSelection selection(long... ids) {
        return new CostItemSelection(Arrays.stream(ids).boxed().toList(), null);
    }

    String status(String table, long id) {
        return jdbc.queryForObject("SELECT status FROM " + table + " WHERE id=?", String.class, id);
    }

    void approve(long id) {
        items.check(selection(id));
        current.set(manager.user());
        assertThat(items.approve(selection(id), null).succeededIds()).containsExactly(id);
        current.set(office.user());
    }

    @Test
    void FR_015_returningAStatementDoesNotAcceptItemsFromAnotherStatement() {
        long id = item("EVENT_BASED", 300L, "");
        items.check(selection(id));
        statements.submit(statement);
        current.set(manager.user());
        assertThatThrownBy(() ->
                        statements.returnStatement(statement, List.of(TestUsers.nextId()), new Reason("Đối chiếu lại")))
                .isInstanceOf(BusinessException.class);
        assertThat(status("cost_statement", statement)).isEqualTo("AWAITING_FINALIZATION");
        assertThat(status("cost_item", id)).isEqualTo("CHECKED");
    }

    @Test
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void FR_033_aConcurrentDraftCannotBeHiddenByAnOlderTransactionSnapshot() throws Exception {
        long id = item("EVENT_BASED", 300L, "");
        approve(id);
        statements.submit(statement);
        current.set(manager.user());
        int version = statements.read(statement).version();
        var inserted = new java.util.concurrent.CountDownLatch(1);
        var oldSnapshot = new java.util.concurrent.CountDownLatch(1);
        var committed = new java.util.concurrent.CountDownLatch(1);
        try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var insertion = pool.submit(() -> {
                new org.springframework.transaction.support.TransactionTemplate(transactions)
                        .executeWithoutResult(tx -> {
                            costLock.statement(resident, statement);
                            item("EVENT_BASED", 100L, "");
                            inserted.countDown();
                            await(oldSnapshot);
                        });
                committed.countDown();
            });
            assertThat(inserted.await(15, java.util.concurrent.TimeUnit.SECONDS))
                    .isTrue();
            var finalization = pool.submit(() -> new org.springframework.transaction.support.TransactionTemplate(
                            transactions)
                    .execute(tx -> {
                        jdbc.queryForObject("SELECT version FROM cost_statement WHERE id=?", Integer.class, statement);
                        oldSnapshot.countDown();
                        await(committed);
                        statements.finalizeStatement(statement, "\"" + version + "\"");
                        return true;
                    }));
            insertion.get(20, java.util.concurrent.TimeUnit.SECONDS);
            assertThatThrownBy(() -> finalization.get(20, java.util.concurrent.TimeUnit.SECONDS))
                    .rootCause()
                    .isInstanceOf(VersionMismatchException.class);
        }
        assertThat(status("cost_statement", statement)).isEqualTo("OPEN");
        assertThat(status("cost_item", id)).isEqualTo("APPROVED");
    }

    // Bảng kỳ cuối: Hành chính gửi chốt, Quản lý viện chốt bằng một lệnh, khoản theo sự kiện Đã kiểm tra được duyệt
    // cùng
    // lệnh; khoản nhập tay, mua hộ, điều chỉnh vẫn phải được duyệt riêng trước (BR-M11-04, BR-M11-08).
    void finalPeriod() {
        jdbc.update("UPDATE cost_statement SET final_period=1 WHERE id=?", statement);
    }

    void managerFinalizes(long id) {
        current.set(manager.user());
        statements.finalizeStatement(id, "\"" + statements.read(id).version() + "\"");
        current.set(office.user());
    }

    @Test
    void finalPeriod_officeSubmitWaitsForManager_thenManagerFinalizesCheckedEventItems() {
        finalPeriod();
        long id = item("EVENT_BASED", 300L, "");
        items.check(selection(id));
        statements.submit(statement);
        assertThat(status("cost_statement", statement)).isEqualTo("AWAITING_FINALIZATION");
        assertThat(status("cost_item", id)).isEqualTo("CHECKED");
        managerFinalizes(statement);
        assertThat(status("cost_statement", statement)).isEqualTo("FINALIZED");
        assertThat(status("cost_item", id)).isEqualTo("FINALIZED");
        assertThat(jdbc.queryForObject("SELECT total FROM cost_statement WHERE id=?", Long.class, statement))
                .isEqualTo(300L);
    }

    // Q-542 (000 FR-075b): bảng kỳ cuối Hành chính đã gửi chốt hiện ở "Việc của tôi" của Quản lý viện tới khi chốt xong
    @Test
    @org.springframework.security.test.context.support.WithMockUser
    void Q_542_submittedFinalStatement_showsInManagerWorkItems_untilFinalized() throws Exception {
        org.mockito.Mockito.doReturn(new com.eldercare.backend.resident.api.dto.IdentityView(
                        resident, "NCT-TEST", "Người kiểm thử", Optional.empty()))
                .when(residentApi)
                .identity(org.mockito.ArgumentMatchers.anyLong());
        finalPeriod();
        items.check(selection(item("EVENT_BASED", 300L, "")));
        statements.submit(statement);

        assertThat(managerWorkItemFor(statement)).isTrue();
        managerFinalizes(statement);
        assertThat(managerWorkItemFor(statement)).isFalse();
    }

    boolean managerWorkItemFor(long id) throws Exception {
        current.set(manager.user());
        try {
            String body = mvc.perform(get("/api/v1/me/work-items"))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status()
                            .isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsString();
            for (var item :
                    new tools.jackson.databind.json.JsonMapper().readTree(body).get("items")) {
                var subject = item.get("subject");
                if ("COST_CLOSING".equals(item.get("flow").asString())
                        && "COST_STATEMENT".equals(subject.get("type").asString())
                        && subject.get("id").asLong() == id) return true;
            }
            return false;
        } finally {
            current.set(office.user());
        }
    }

    // Demo 2026-11-25: thông báo chốt bảng tới người thân nêu kỳ, tổng tiền và việc đã trừ vào số dư (017 US4)
    @Test
    void finalize_familyNotificationStatesPeriodTotalAndBalanceDeduction() {
        finalPeriod();
        long a = item("EVENT_BASED", 1_250_000L, "");
        long b = item("EVENT_BASED", 300_000L, "");
        items.check(selection(a, b));
        statements.submit(statement);
        managerFinalizes(statement);
        var event = events.stream(com.eldercare.backend.billing.api.events.CostStatementFinalized.class)
                .filter(e -> e.statementId() == statement)
                .findFirst()
                .orElseThrow();
        var content =
                event.notificationRequests().getFirst().content().getFirst().content();
        assertThat(content)
                .isEqualTo("Bảng chi phí kỳ cuối tháng %02d/%d đã chốt: tổng 1.550.000 đ, đã trừ vào số dư."
                        .formatted(billedMonth.getMonthValue(), billedMonth.getYear()));
    }

    // Q-555 (2026-12-18): không còn lệnh kiểm tra, duyệt riêng; gửi chốt kiểm tra mọi khoản Nháp, chốt duyệt mọi khoản
    @Test
    void finalPeriod_draftsCheckedBySubmit_manualItemApprovedByTheFinalize() {
        finalPeriod();
        long event = item("EVENT_BASED", 300L, "");
        long manual = item("MANUAL", 50L, "");
        statements.submit(statement);
        assertThat(status("cost_item", event)).isEqualTo("CHECKED");
        assertThat(status("cost_item", manual)).isEqualTo("CHECKED");
        assertThat(jdbc.queryForObject("SELECT checked_by FROM cost_item WHERE id=?", Long.class, manual))
                .isEqualTo(office.accountId());
        managerFinalizes(statement);
        assertThat(status("cost_statement", statement)).isEqualTo("FINALIZED");
        assertThat(status("cost_item", event)).isEqualTo("FINALIZED");
        assertThat(status("cost_item", manual)).isEqualTo("FINALIZED");
        assertThat(jdbc.queryForObject("SELECT approved_by FROM cost_item WHERE id=?", Long.class, manual))
                .isEqualTo(manager.user().accountId());
    }

    @Test
    void submit_draftWithoutAPrice_blocksAndChecksNothing() {
        long priced = item("EVENT_BASED", 300L, "");
        long unpriced = item("EVENT_BASED", null, "MISSING_UNIT_PRICE");
        assertThatThrownBy(() -> statements.submit(statement))
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.errorCode()).isEqualTo("DRAFT_ITEMS_REMAIN"));
        assertThat(status("cost_statement", statement)).isEqualTo("OPEN");
        assertThat(status("cost_item", priced)).isEqualTo("DRAFT");
        assertThat(status("cost_item", unpriced)).isEqualTo("DRAFT");
    }

    @Test
    void finalPeriod_manualItemApprovedByManager_thenManagerFinalizesAll() {
        finalPeriod();
        long event = item("EVENT_BASED", 300L, "");
        long manual = item("MANUAL", 50L, "");
        items.check(selection(event));
        approve(manual);
        statements.submit(statement);
        managerFinalizes(statement);
        assertThat(status("cost_statement", statement)).isEqualTo("FINALIZED");
        assertThat(status("cost_item", event)).isEqualTo("FINALIZED");
        assertThat(status("cost_item", manual)).isEqualTo("FINALIZED");
    }

    // BF-09 bước 4 (2026-12-03): bảng thường cũng chốt một lệnh; khoản theo sự kiện Đã kiểm tra được duyệt cùng lệnh,
    // ghi
    // người duyệt như lệnh Duyệt
    @Test
    void regular_managerFinalizesCheckedEventItemsInOneCommand_recordsApprover() {
        long id = item("EVENT_BASED", 300L, "");
        items.check(selection(id));
        statements.submit(statement);
        managerFinalizes(statement);
        assertThat(status("cost_statement", statement)).isEqualTo("FINALIZED");
        assertThat(status("cost_item", id)).isEqualTo("FINALIZED");
        assertThat(jdbc.queryForObject("SELECT approved_by FROM cost_item WHERE id=?", Long.class, id))
                .isEqualTo(manager.user().accountId());
    }

    // Q-555: khoản mua hộ vượt số đã đồng ý cần một lý do cho cả bảng khi chốt
    @Test
    void regular_excessPurchase_finalizeNeedsAReason_nothingApprovedWithout() {
        long event = item("EVENT_BASED", 300L, "");
        // lệnh chốt chỉ đọc cờ vượt; khoản mua hộ thật cần đề nghị mua hộ nên fixture dùng khoản nhập tay mang cờ
        long excess = item("MANUAL", 900L, "EXCEEDS_CONSENT");
        statements.submit(statement);
        current.set(manager.user());
        String etag = "\"" + statements.read(statement).version() + "\"";
        assertThatThrownBy(() -> statements.finalizeStatement(statement, etag, null))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo("EXCESS_APPROVAL_REASON_REQUIRED"));
        assertThat(status("cost_item", event)).isEqualTo("CHECKED");
        assertThat(status("cost_item", excess)).isEqualTo("CHECKED");
        statements.finalizeStatement(statement, etag, "Giá tăng, người thân đã biết");
        current.set(office.user());
        assertThat(status("cost_statement", statement)).isEqualTo("FINALIZED");
        assertThat(jdbc.queryForObject("SELECT excess_approval_reason FROM cost_item WHERE id=?", String.class, excess))
                .isEqualTo("Giá tăng, người thân đã biết");
    }

    @Test
    void regular_itemCheckedByTheFinalizer_isNotSelfApproved() {
        long id = item("EVENT_BASED", 300L, "");
        items.check(selection(id));
        statements.submit(statement);
        jdbc.update(
                "UPDATE cost_item SET checked_by=? WHERE id=?", manager.user().accountId(), id);
        assertThatThrownBy(() -> managerFinalizes(statement)).isInstanceOf(BusinessException.class);
        current.set(office.user());
        assertThat(status("cost_item", id)).isEqualTo("CHECKED");
    }

    // Đổi ngày kết thúc sau khi đã chốt bảng kỳ cuối thì ngày lưu trú gom
    // thêm
    // thành khoản bổ sung muộn ở bảng bổ sung; Quản lý viện chốt bảng này một lệnh như bảng kỳ cuối. Điều chỉnh tay
    // (trỏ về khoản gốc) vẫn phải duyệt riêng.
    long supplementary() {
        long id = TestUsers.nextId();
        jdbc.update(
                """
                INSERT INTO cost_statement(id,kind,period_id,resident_id,statement_type,unique_key,created_at)
                VALUES (?,'STATEMENT',?,?,'SUPPLEMENTARY',?,?)
                """,
                id,
                period,
                resident,
                "STATEMENT:" + period + ":" + resident + ":SUPPLEMENTARY",
                Timestamp.from(time.now()));
        return id;
    }

    long lateAddition(long statementId, boolean fromSource) {
        long id = TestUsers.nextId();
        String source = "source-" + id;
        jdbc.update(
                """
                INSERT INTO cost_item(id,resident_id,statement_id,period_id,cost_type,origin,
                  source_type,source_id,billing_unit,description,incurred_on,quantity,unit,unit_price,
                  amount,flags,original_item_id,original_period_id,adjustment_type,reason,created_at,created_by)
                VALUES (?,?,?,?,'RESIDENCY_FEE','ADJUSTMENT',?,?,?,'Phí lưu trú',?,1,'ngày',83333,83333,
                  'AFTER_FINALIZED_PERIOD,AFFECTS_TERMINATION',?,?,'LATE_ADDITION','Kiểm thử',?,?)
                """,
                id,
                resident,
                statementId,
                period,
                fromSource ? "RESIDENCY_DAY" : null,
                fromSource ? source : null,
                fromSource ? "DAY" : null,
                billedMonth.atDay(2),
                fromSource ? null : item("EVENT_BASED", 83333L, ""),
                period,
                Timestamp.from(time.now()),
                office.accountId());
        return id;
    }

    @Autowired
    com.eldercare.backend.billing.internal.item.service.CostDestination destination;

    // FR-002a (sửa 2026-12-05): bảng bổ sung của kỳ đã chốt thì khoản mới vào một bảng bổ sung mới của cùng kỳ
    @Test
    void FR_002a_finalizedSupplement_nextAdjustmentOpensANewOne() {
        org.mockito.Mockito.doReturn(true).when(residentApi).isFinalStatus(resident);
        var tx = new org.springframework.transaction.support.TransactionTemplate(transactions);
        long first = tx.execute(
                s -> destination.adjustment(resident, office.accountId()).id());
        long again = tx.execute(
                s -> destination.adjustment(resident, office.accountId()).id());
        assertThat(again).isEqualTo(first);
        finalizeDirectly(first);

        long second = tx.execute(
                s -> destination.adjustment(resident, office.accountId()).id());
        assertThat(second).isNotEqualTo(first);
        assertThat(status("cost_statement", second)).isEqualTo("OPEN");
        finalizeDirectly(second);

        long third = tx.execute(
                s -> destination.adjustment(resident, office.accountId()).id());
        assertThat(third).isNotIn(first, second);
        assertThat(tx.<Long>execute(s ->
                        destination.adjustment(resident, office.accountId()).id()))
                .isEqualTo(third);
    }

    void finalizeDirectly(long id) {
        finalizeDirectly(id, time.now());
    }

    void finalizeDirectly(long id, java.time.Instant when) {
        var at = Timestamp.from(when);
        jdbc.update("""
                UPDATE cost_statement SET status='FINALIZED',total=0,totals_by_type=JSON_ARRAY(),
                  finalized_at=?,locked_at=? WHERE id=?
                """, at, at, id);
    }

    @Test
    void terminationSupplement_lateAdditionsFromSources_managerFinalizesInOneCommand() {
        long supp = supplementary();
        long a = lateAddition(supp, true);
        long b = lateAddition(supp, true);
        items.check(selection(a, b));
        statements.submit(supp);
        assertThat(status("cost_statement", supp)).isEqualTo("AWAITING_FINALIZATION");
        managerFinalizes(supp);
        assertThat(status("cost_statement", supp)).isEqualTo("FINALIZED");
        assertThat(status("cost_item", a)).isEqualTo("FINALIZED");
        assertThat(status("cost_item", b)).isEqualTo("FINALIZED");
    }

    @Test
    void terminationSupplement_manualAdjustment_staysAwaitingManager() {
        long supp = supplementary();
        long manual = lateAddition(supp, false);
        items.check(selection(manual));
        statements.submit(supp);
        assertThat(status("cost_statement", supp)).isEqualTo("AWAITING_FINALIZATION");
    }

    // Demo 2026-11-26 (E): bảng kỳ cuối chốt thì Kế toán được báo việc cần làm (hoàn tiền hoặc ghi nộp, rồi xác nhận
    // quyết
    // toán); nguồn là số dư của người cao tuổi để nút Xử lý ở web mở thẳng số dư
    @Test
    void finalPeriod_finalized_accountantToldWhatToDoNext_sourceIsTheBalance() {
        org.mockito.Mockito.doReturn(new com.eldercare.backend.resident.api.dto.IdentityView(
                        resident, "NCT-T", "Lê Văn Thử", java.util.Optional.empty()))
                .when(residentApi)
                .identity(resident);
        finalPeriod();
        long id = item("EVENT_BASED", 2_083_325L, "");
        items.check(selection(id));
        statements.submit(statement);
        managerFinalizes(statement);

        var request = events.stream(com.eldercare.backend.common.notification.HasNotificationRequests.class)
                .flatMap(e -> e.notificationRequests().stream())
                .filter(r -> r.eventType().equals("COST_FINAL_STATEMENT_FOR_ACCOUNTANT"))
                .filter(r -> r.residentId().orElse(0L) == resident)
                .findFirst()
                .orElseThrow();
        assertThat(request.recipientGroups())
                .containsExactly(
                        new com.eldercare.backend.common.notification.RecipientGroup.FacilityRole(Role.ACCOUNTANT));
        assertThat(request.sourceRecord().type()).isEqualTo("M11.BALANCE");
        assertThat(request.sourceRecord().id()).isEqualTo(Long.toString(resident));
        assertThat(request.content().getFirst().content())
                .contains("Lê Văn Thử")
                .contains("2.083.325 đ")
                .contains("xác nhận quyết toán");
    }

    // Góp ý demo BF-10 (2026-11-29): còn bảng thường tháng trước chưa chốt thì Kế toán chưa được báo; chốt hết thì báo
    @Test
    void finalPeriod_earlierMonthOpen_accountantToldOnlyAfterAllFinalized() {
        var earlier = billedMonth.minusMonths(1);
        var found = jdbc.queryForList(
                "SELECT id FROM cost_statement WHERE kind='PERIOD' AND period_month=?", Long.class, earlier.toString());
        long earlierPeriod = found.isEmpty() ? TestUsers.nextId() : found.getFirst();
        var at = Timestamp.from(time.now());
        if (found.isEmpty()) {
            jdbc.update(
                    "INSERT INTO cost_statement(id,kind,period_month,period_starts_on,period_ends_on,status,unique_key,"
                            + "created_at) VALUES (?,'PERIOD',?,?,?,'AWAITING_FINALIZATION',?,?)",
                    earlierPeriod,
                    earlier.toString(),
                    earlier.atDay(1),
                    earlier.atEndOfMonth(),
                    "PERIOD:" + earlier,
                    at);
        }
        long earlierStatement = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO cost_statement(id,kind,period_id,resident_id,statement_type,unique_key,created_at)"
                        + " VALUES (?,'STATEMENT',?,?,'REGULAR',?,?)",
                earlierStatement,
                earlierPeriod,
                resident,
                "STATEMENT:" + earlierPeriod + ":" + resident + ":REGULAR",
                at);
        finalPeriod();
        // Trạng thái kỳ cuối như lệnh lập hồ sơ kết thúc của 004 ghi
        new org.springframework.transaction.support.TransactionTemplate(transactions)
                .executeWithoutResult(tx -> states.save(
                        com.eldercare.backend.billing.internal.period.domain.BillingResidentState.KIND,
                        resident,
                        new com.eldercare.backend.billing.internal.period.domain.BillingResidentState(
                                null, statement, billedMonth.atEndOfMonth(), null, 1, null)));
        long id = item("EVENT_BASED", 2_083_325L, "");
        items.check(selection(id));

        statements.submit(statement);
        managerFinalizes(statement);
        assertThat(accountantRequests()).isEmpty();

        statements.submit(earlierStatement);
        managerFinalizes(earlierStatement);
        assertThat(accountantRequests())
                .singleElement()
                .satisfies(r -> assertThat(r.content().getFirst().content())
                        .contains("bảng kỳ cuối")
                        .contains("2.083.325 đ"));
    }

    private java.util.List<com.eldercare.backend.common.notification.NotificationRequest> accountantRequests() {
        return events.stream(com.eldercare.backend.common.notification.HasNotificationRequests.class)
                .flatMap(e -> e.notificationRequests().stream())
                .filter(r -> r.eventType().equals("COST_FINAL_STATEMENT_FOR_ACCOUNTANT"))
                .filter(r -> r.residentId().orElse(0L) == resident)
                .toList();
    }

    @Test
    void regularStatement_submitStillWaitsForManager() {
        long id = item("EVENT_BASED", 300L, "");
        items.check(selection(id));
        statements.submit(statement);
        assertThat(status("cost_statement", statement)).isEqualTo("AWAITING_FINALIZATION");
    }

    @Test
    void BF09_finalizeRegularStatement_notifiesAccountantWithCostStatementSource() {
        long id = item("EVENT_BASED", 300L, "");
        items.check(selection(id));
        statements.submit(statement);
        managerFinalizes(statement);

        var request = events.stream(com.eldercare.backend.common.notification.HasNotificationRequests.class)
                .flatMap(e -> e.notificationRequests().stream())
                .filter(r -> r.eventType().equals("COST_STATEMENT_FINALIZED_FOR_ACCOUNTANT"))
                .filter(r -> r.sourceRecord().id().equals(Long.toString(statement)))
                .findFirst()
                .orElseThrow();
        assertThat(request.recipientGroups())
                .containsExactly(
                        new com.eldercare.backend.common.notification.RecipientGroup.FacilityRole(Role.ACCOUNTANT));
        assertThat(request.sourceRecord().type()).isEqualTo("M11.COST_STATEMENT");
        assertThat(request.sourceRecord().id()).isEqualTo(Long.toString(statement));
    }

    // Q-486: gửi chốt nhiều bảng một lệnh, bảng còn khoản chưa có đơn giá bị bỏ qua kèm lý do, không chặn bảng khác;
    // khoản Nháp có giá được kiểm tra cùng lệnh (Q-555)
    @Test
    void batchSubmit_submitsEligibleStatementsAndSkipsTheOthersWithReason() {
        item("EVENT_BASED", null, "MISSING_UNIT_PRICE");
        long other = supplementary();
        long draft = lateAddition(other, true);

        var result = batch.submit(List.of(other, statement, other));

        assertThat(result.succeededIds()).containsExactly(other);
        assertThat(result.skipped()).hasSize(1);
        assertThat(result.skipped().getFirst().statementId()).isEqualTo(statement);
        assertThat(result.skipped().getFirst().errorCode()).isEqualTo("DRAFT_ITEMS_REMAIN");
        assertThat(status("cost_statement", other)).isEqualTo("AWAITING_FINALIZATION");
        assertThat(status("cost_item", draft)).isEqualTo("CHECKED");
        assertThat(status("cost_statement", statement)).isEqualTo("OPEN");
    }

    // Q-486: chốt nhiều bảng một lệnh, tổng khác lúc người dùng xem thì bỏ qua (STATEMENT_CHANGED)
    @Test
    void batchFinalize_finalizesMatchingTotalsAndSkipsChangedOnes() {
        long first = item("EVENT_BASED", 300L, "");
        approve(first);
        statements.submit(statement);
        long other = supplementary();
        long second = lateAddition(other, true);
        approve(second);
        statements.submit(other);
        current.set(manager.user());

        var wrongTotal = batch.finalizeAll(java.util.Map.of(other, 1L), null);
        assertThat(wrongTotal.succeededIds()).isEmpty();
        assertThat(wrongTotal.skipped().getFirst().errorCode()).isEqualTo("STATEMENT_CHANGED");
        assertThat(status("cost_statement", other)).isEqualTo("AWAITING_FINALIZATION");

        var expected = new java.util.LinkedHashMap<Long, Long>();
        expected.put(statement, 300L);
        expected.put(other, 83333L);
        var result = batch.finalizeAll(expected, null);
        assertThat(result.succeededIds()).containsExactly(statement, other);
        assertThat(status("cost_statement", statement)).isEqualTo("FINALIZED");
        assertThat(status("cost_statement", other)).isEqualTo("FINALIZED");
    }

    // Nhóm chốt 2026-12-19: chốt mọi kỳ của lần gom kết thúc một lệnh, kể cả bảng có khoản mua hộ vượt (một lý do)
    @Test
    void batchFinalize_excessPurchase_needsAReason() {
        long excess = item("MANUAL", 900L, "EXCEEDS_CONSENT");
        statements.submit(statement);
        current.set(manager.user());

        var without = batch.finalizeAll(java.util.Map.of(statement, 900L), null);
        assertThat(without.skipped().getFirst().errorCode()).isEqualTo("EXCESS_APPROVAL_REASON_REQUIRED");
        assertThat(status("cost_statement", statement)).isEqualTo("AWAITING_FINALIZATION");

        var with = batch.finalizeAll(java.util.Map.of(statement, 900L), "Giá tăng, gia đình đã biết");
        assertThat(with.succeededIds()).containsExactly(statement);
        assertThat(status("cost_item", excess)).isEqualTo("FINALIZED");
    }

    @Test
    void batchFinalize_officeStaffCannotFinalize_everyStatementSkippedWithPermissionDenied() {
        long first = item("EVENT_BASED", 300L, "");
        approve(first);
        statements.submit(statement);

        var result = batch.finalizeAll(java.util.Map.of(statement, 300L), null);

        assertThat(result.succeededIds()).isEmpty();
        assertThat(result.skipped().getFirst().errorCode()).isEqualTo("PERMISSION_DENIED");
        assertThat(status("cost_statement", statement)).isEqualTo("AWAITING_FINALIZATION");
    }

    private void await(java.util.concurrent.CountDownLatch latch) {
        try {
            if (!latch.await(15, java.util.concurrent.TimeUnit.SECONDS))
                throw new IllegalStateException("Hết thời gian chờ transaction");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /** Bảng thường của người cao tuổi ở tháng khác, tạo kỳ của tháng nếu chưa có. */
    long regularStatementOf(YearMonth month) {
        var found = jdbc.queryForList(
                "SELECT id FROM cost_statement WHERE kind='PERIOD' AND period_month=?", Long.class, month.toString());
        long periodId = found.isEmpty() ? TestUsers.nextId() : found.getFirst();
        var at = Timestamp.from(time.now());
        if (found.isEmpty())
            jdbc.update(
                    "INSERT INTO cost_statement(id,kind,period_month,period_starts_on,period_ends_on,status,unique_key,"
                            + "created_at) VALUES (?,'PERIOD',?,?,?,'AWAITING_FINALIZATION',?,?)",
                    periodId,
                    month.toString(),
                    month.atDay(1),
                    month.atEndOfMonth(),
                    "PERIOD:" + month,
                    at);
        long id = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO cost_statement(id,kind,period_id,resident_id,statement_type,unique_key,created_at)"
                        + " VALUES (?,'STATEMENT',?,?,'REGULAR',?,?)",
                id,
                periodId,
                resident,
                "STATEMENT:" + periodId + ":" + resident + ":REGULAR",
                at);
        return id;
    }

    // Q-556 (nhóm chốt 2026-12-18): chi phí kết thúc lưu trú gồm mọi bảng chưa chốt và bảng chốt từ lúc lập
    // bảng kỳ cuối, xếp theo tháng; bảng chốt trước đó và khoản đã hủy không vào; bảng kê PDF cùng danh sách
    @Test
    void Q_556_endingCosts_unfinalizedAndFinalizedSinceTheFinalStatement() {
        var now = time.now();
        long before = regularStatementOf(billedMonth.minusMonths(2));
        finalizeDirectly(before, now.minusSeconds(7200));
        long after = regularStatementOf(billedMonth.minusMonths(1));
        finalizeDirectly(after, now.plusSeconds(60));
        jdbc.update(
                "UPDATE cost_statement SET created_at=? WHERE id=?", Timestamp.from(now.minusSeconds(3600)), statement);
        finalPeriod();
        new org.springframework.transaction.support.TransactionTemplate(transactions)
                .executeWithoutResult(tx -> states.save(
                        com.eldercare.backend.billing.internal.period.domain.BillingResidentState.KIND,
                        resident,
                        new com.eldercare.backend.billing.internal.period.domain.BillingResidentState(
                                null, statement, billedMonth.atEndOfMonth(), null, 1, null)));
        long kept = item("EVENT_BASED", 300L, "");
        long cancelled = item("EVENT_BASED", 500L, "");
        jdbc.update("UPDATE cost_item SET status='CANCELLED',unique_key=NULL,locked_at=NOW() WHERE id=?", cancelled);

        var list = queries.endingCosts(resident);

        assertThat(list)
                .extracting(com.eldercare.backend.billing.api.dto.CostStatementView::id)
                .containsExactly(after, statement);
        assertThat(list.getLast().items())
                .extracting(com.eldercare.backend.billing.api.dto.CostItemView::id)
                .containsExactly(kept);
        // bảng quyết toán (017) chỉ lấy bảng Đã chốt của lần gom
        assertThat(forBalance.endingStatements(resident))
                .extracting(com.eldercare.backend.billing.api.dto.CostStatementView::id)
                .containsExactly(after);
        byte[] pdf = queries.endingCostsFile(resident);
        assertThat(new String(pdf, 0, 5, java.nio.charset.StandardCharsets.US_ASCII))
                .isEqualTo("%PDF-");
    }

    // Không có bảng kỳ cuối (chưa lập hồ sơ kết thúc) thì chỉ các bảng chưa chốt
    @Test
    void Q_556_endingCosts_withoutAFinalStatement_onlyUnfinalized() {
        long done = regularStatementOf(billedMonth.minusMonths(1));
        finalizeDirectly(done);
        item("EVENT_BASED", 300L, "");
        assertThat(queries.endingCosts(resident))
                .extracting(com.eldercare.backend.billing.api.dto.CostStatementView::id)
                .containsExactly(statement);
    }
}
