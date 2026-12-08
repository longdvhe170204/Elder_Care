package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.care.api.dto.AttendanceStatus;
import com.eldercare.backend.care.api.dto.CareEventContext;
import com.eldercare.backend.care.api.events.AttendanceChanged;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.RealCareFixture;
import com.eldercare.backend.support.TestUsers;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 010 FR-020 (demo BF-10, 2026-12-07): khoản buổi bán trú lập trước khi điểm danh được tính lại sau khi điểm danh đổi.
 * Listener chạy nền, không có phiên; test dùng {@code CurrentUser} thật (không {@code SwitchableUser}) vì bản giả luôn có
 * người dùng nên không thấy lỗi.
 */
class FR_020_BackgroundRecalculationIT extends MySqlIntegrationTestBase {

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    TransactionTemplate tx;

    @Autowired
    ApplicationEventPublisher publisher;

    @Test
    void FR_020_attendanceChangedAfterTheCostWasCreated_recalculatesTheSessionAsTheScheduler() {
        LocalDate date = time.today().minusDays(1);
        long resident = new RealCareFixture(jdbc, time)
                .resident("IN_RESIDENCE", "DAY_CARE", time.now().minus(Duration.ofDays(20)));
        long service = sessionService();
        contractContent(resident, service, date);
        long attendance = attendance(resident, date);
        long item = halfPriceItem(resident, service, date);

        tx.executeWithoutResult(s -> {
            jdbc.update("UPDATE simple_record SET status='PRESENT' WHERE id=?", attendance);
            publisher.publishEvent(new AttendanceChanged(
                    resident,
                    date,
                    AttendanceStatus.PRESENT,
                    false,
                    new CareEventContext(
                            "M04.DAY_CARE_ATTENDANCE",
                            attendance,
                            "CORRECTED:1",
                            time.now(),
                            Optional.empty(),
                            List.of())));
        });

        Awaitility.await()
                .atMost(Duration.ofSeconds(15))
                .untilAsserted(() -> assertThat(
                                jdbc.queryForObject("SELECT amount FROM cost_item WHERE id=?", Long.class, item))
                        .as("buổi có mặt thu 100%")
                        .isEqualTo(300_000));
        var log = jdbc.queryForMap(
                "SELECT actor_type, basis ->> '$.ruleCode' AS rule_code FROM audit_log"
                        + " WHERE entity_type='M11.COST_ITEM' AND entity_id=? AND action='COST_ITEM_RECALCULATE'",
                Long.toString(item));
        assertThat(log.get("actor_type")).isEqualTo("SCHEDULER");
        assertThat(log.get("rule_code")).isEqualTo("010.FR-020");
    }

    private long sessionService() {
        long service = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO catalog_item (id, catalog_type, module, name, status, attributes)"
                        + " VALUES (?, 'M02.SERVICE', 'M02', ?, 'ACTIVE', ?)",
                service,
                "Buổi bán trú " + service,
                "{\"type\":\"DAY_CARE_SESSION\",\"unit\":\"buổi\",\"billingPeriod\":\"SESSION\",\"careLevelCode\":null,"
                        + "\"roomTypeId\":null,\"medicationId\":null}");
        jdbc.update(
                "INSERT INTO price_version (service_id, unit_price, effective_from, effective_to, referenced)"
                        + " VALUES (?, 300000, '2000-01-01', NULL, FALSE)",
                service);
        return service;
    }

    /** Phiên bản nội dung thứ hai, cùng ngày bắt đầu: giá buổi, lịch đến đúng ngày {@code date}. */
    private void contractContent(long resident, long service, LocalDate date) {
        long contract = jdbc.queryForObject("SELECT id FROM contract WHERE resident_id=?", Long.class, resident);
        LocalDate start = jdbc.queryForObject("SELECT start_date FROM contract WHERE id=?", LocalDate.class, contract);
        jdbc.update(
                "INSERT INTO contract_version (kind, contract_id, sequence_no, effective_from, content, residence_type,"
                        + " care_level, created_at, locked_at) VALUES ('CONTENT', ?, 2, ?, ?, 'DAY_CARE', 'BASIC',"
                        + " UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
                contract,
                start,
                "{\"residenceType\":\"DAY_CARE\",\"careLevel\":\"BASIC\",\"startDate\":\"" + start
                        + "\",\"residencyFeeBillingPeriod\":\"SESSION\",\"services\":[{\"serviceId\":" + service
                        + ",\"inPackage\":false,\"quantity\":1,\"recordedUnitPrice\":300000}],\"arrivalSchedule\":[{\"dayOfWeek\":null,"
                        + "\"date\":\"" + date + "\",\"arrivalTime\":\"08:00\",\"departureTime\":\"17:00\"}]}");
    }

    private long attendance(long resident, LocalDate date) {
        long id = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO simple_record (id, kind, module, resident_id, status, content, effective_from, unique_key,"
                        + " created_at, created_by) VALUES (?, 'M04.DAY_CARE_ATTENDANCE', 'M04', ?,"
                        + " 'UNREPORTED_ABSENT', ?, ?, ?, NOW(6), 1)",
                id,
                resident,
                "{\"floorAreaId\":1,\"expectedArrival\":\"08:00:00\",\"expectedReturn\":\"17:00:00\","
                        + "\"currentExpectedReturn\":\"17:00:00\",\"adHocSession\":false}",
                date,
                "M04.DAY_CARE_ATTENDANCE:" + resident + ":" + date);
        return id;
    }

    /** Khoản đã lập khi buổi còn là vắng: hệ số 50%. */
    private long halfPriceItem(long resident, long service, LocalDate date) {
        YearMonth month = YearMonth.from(date);
        var at = Timestamp.from(time.now());
        jdbc.update(
                "INSERT IGNORE INTO cost_statement(kind,period_month,period_starts_on,period_ends_on,status,unique_key,"
                        + "created_at) VALUES ('PERIOD',?,?,?,'OPEN',?,?)",
                month.toString(),
                month.atDay(1),
                month.atEndOfMonth(),
                "PERIOD:" + month,
                at);
        long period =
                jdbc.queryForObject("SELECT id FROM cost_statement WHERE unique_key=?", Long.class, "PERIOD:" + month);
        long statement = TestUsers.nextId();
        long item = TestUsers.nextId();
        String source = resident + ":" + date + ":1";
        jdbc.update(
                "INSERT INTO cost_statement(id,kind,period_id,resident_id,statement_type,unique_key,created_at)"
                        + " VALUES (?,'STATEMENT',?,?,'REGULAR',?,?)",
                statement,
                period,
                resident,
                "STATEMENT:" + period + ":" + resident + ":REGULAR",
                at);
        jdbc.update(
                "INSERT INTO cost_item(id,resident_id,statement_id,period_id,cost_type,origin,source_type,source_id,"
                        + "billing_unit,service_id,description,incurred_on,quantity,unit,unit_price,factor_percent,amount,"
                        + "source_values,unique_key,created_at,created_by) VALUES (?,?,?,?,'DAY_CARE_SESSION_FEE',"
                        + "'EVENT_BASED','DAY_CARE_SESSION',?,'SESSION',?,'Phí buổi bán trú',?,1,'buổi',300000,50,150000,"
                        + "'{}',?,?,1)",
                item,
                resident,
                statement,
                period,
                source,
                service,
                date,
                "DAY_CARE_SESSION:" + source + ":SESSION",
                at);
        return item;
    }
}
