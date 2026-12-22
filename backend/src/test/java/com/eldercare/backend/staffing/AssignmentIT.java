package com.eldercare.backend.staffing;

import static org.assertj.core.api.Assertions.*;

import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.spi.*;
import com.eldercare.backend.care.api.spi.CareShiftPort;
import com.eldercare.backend.common.*;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.*;
import com.eldercare.backend.common.time.*;
import com.eldercare.backend.incident.api.spi.AlertStaffPort;
import com.eldercare.backend.medication.api.spi.NursingShiftPort;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import com.eldercare.backend.staffing.internal.assignment.domain.AssignmentInput;
import com.eldercare.backend.staffing.internal.assignment.service.*;
import com.eldercare.backend.staffing.internal.shift.service.ShiftScheduleService;
import com.eldercare.backend.support.*;
import com.eldercare.backend.support.SwitchableUserConfig;
import com.eldercare.backend.support.fake.care.*;
import com.eldercare.backend.support.fake.resident.*;
import com.eldercare.backend.support.fake.roombedallocation.*;
import com.eldercare.backend.support.fake.roombedallocation.FakeLocations;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.event.*;

/** T018/T020/T021: lệnh thật, MySQL thật, chỉ nguồn B/C dùng bản giả chung. */
@Import({FakeM01Config.class, FakeLocations.Config.class, FakeM04Config.class, SwitchableUserConfig.class})
@RecordApplicationEvents
class AssignmentIT extends MySqlIntegrationTestBase {
    private static final java.util.concurrent.atomic.AtomicInteger sequence =
            new java.util.concurrent.atomic.AtomicInteger();

    @Autowired
    AssignmentService service;

    @Autowired
    FloorManagerService managers;

    @Autowired
    AssignmentApi assignments;

    @Autowired
    DutyApi duties;

    @Autowired
    ShiftScheduleService schedules;

    @Autowired
    AssignmentLifecycle lifecycle;

    @Autowired
    ResidentFinalAssignmentEffects residentEffects;

    @Autowired
    ResidentTransferAssignmentEffects transferEffects;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    TestClockControl clock;

    @Autowired
    SwitchableUser current;

    @Autowired
    FakeLocations locations;

    @Autowired
    FakeResidents residents;

    @Autowired
    FakeCareRequirements tasks;

    @Autowired
    @Qualifier("careShiftLookup")
    CareShiftPort care;

    @Autowired
    NursingShiftPort nursing;

    @Autowired
    AlertStaffPort alerts;

    @Autowired
    ApplicationEvents applicationEvents;

    @Autowired
    com.eldercare.backend.staffing.internal.service.M09Jobs jobs;

    @Autowired
    org.springframework.context.ApplicationEventPublisher publisher;

    @Autowired
    org.springframework.transaction.PlatformTransactionManager transactions;

    @Autowired
    com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore shifts;

    private long floor, room, resident, worker, shift, schedule;
    private Instant from, to;

    @BeforeEach
    void setup() {
        // Đặt đồng hồ trước khi tạo người dùng: quyền của Quản lý viện phải có hiệu lực từ trước mốc đồng hồ của test
        clock.setTo(Instant.parse("2026-11-01T01:00:00Z"));
        // phân công trên ca tầng do Trưởng tầng làm (quyết định 2026-12-08); quyền ma trận cấp viện giữ như trước
        current.set(new TestUsers(jdbc, time)
                .staff(Role.NURSING_HOME_MANAGER, Role.FLOOR_MANAGER)
                .user());
        floor = TestUsers.nextId();
        room = TestUsers.nextId();
        resident = TestUsers.nextId();
        locations.floor(floor, TestUsers.nextId()).room(room, floor);
        from = Instant.parse("2026-11-01T02:00:00Z").plusSeconds(60L * sequence.incrementAndGet());
        to = from.plusSeconds(8 * 3600);
        locations.stay(resident, room, from.minusSeconds(7200), null);
        residents.resident(resident, "[Họ tên NCT kiểm thử]", null, ResidentStatus.IN_RESIDENCE);
        worker = staff(Role.CAREGIVER);
        shift = shift(worker, "DRAFT", from, to);
        tasks.failOnEnd(false);
    }

    @AfterEach
    void reset() {
        clock.reset();
        tasks.failOnEnd(false);
    }

    private long insert(String sql, Object... args) {
        return AssignmentFixtures.insert(jdbc, sql, args);
    }

    private long staff(Role role) {
        var account = new TestUsers(jdbc, time).staff(role);
        jdbc.update(
                "INSERT INTO staff_profile(id,full_name,position,account_id) VALUES (?,'[Nhân viên kiểm thử phân công]','Chức danh',?)",
                account.staffId(),
                account.accountId());
        return account.staffId();
    }

    private long shift(long person, String status, Instant starts, Instant ends) {
        long template = insert(
                "INSERT INTO catalog_item(catalog_type,module,name,status,attributes) SELECT 'M09.SHIFT_TEMPLATE','M09',src.name,'ACTIVE',JSON_OBJECT('createdAt',DATE_FORMAT(UTC_TIMESTAMP(6),'%Y-%m-%dT%H:%i:%s.%fZ'),'startTime',TIME_FORMAT(src.start_time,'%H:%i:%s'),'endTime',TIME_FORMAT(src.end_time,'%H:%i:%s'),'scopeType',src.scope_type,'requiresHandover',IF(src.requires_handover,CAST('true' AS JSON),CAST('false' AS JSON)),'originalName',src.name) FROM (SELECT '[Ca phân công] #"
                        + com.eldercare.backend.support.TestUsers.nextId()
                        + "' AS name,'07:00' AS start_time,'15:00' AS end_time,'FLOOR' AS scope_type,FALSE AS requires_handover) src");
        schedule = insert(
                "INSERT INTO shift_schedule(month,scope_type,scope_id,status,created_by) VALUES (?,'FLOOR',?,?,?)",
                YearMonth.from(starts.atZone(BusinessTime.ZONE)).toString(),
                floor,
                "DRAFT".equals(status) ? "DRAFT" : "PUBLISHED",
                current.accountId());
        long id = insert(
                "INSERT INTO work_shift(schedule_id,template_id,scope_type,scope_id,starts_at,ends_at,requires_handover,status) VALUES (?,?,'FLOOR',?,?,?,FALSE,?)",
                schedule,
                template,
                floor,
                com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore.sql(starts),
                com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore.sql(ends),
                status);
        jdbc.update("INSERT INTO shift_staff(shift_id,staff_id) VALUES (?,?)", id, person);
        return id;
    }

    private AssignmentInput input(long person, String type, long target, Long task, Role role, String kind) {
        return new AssignmentInput(person, type, target, task, role, kind, false, null, null);
    }

    private AssignmentInput usual() {
        return input(worker, "FLOOR", floor, null, Role.CAREGIVER, "PRIMARY");
    }

    private Target target() {
        return new Target("M09.SHIFT", Long.toString(shift), null, floor);
    }

    private long create(AssignmentInput input) {
        return service.create(shift, input, target()).id();
    }

    private void published() {
        jdbc.update("UPDATE shift_schedule SET status='PUBLISHED' WHERE id=?", schedule);
        jdbc.update("UPDATE work_shift SET status='PUBLISHED' WHERE id=?", shift);
    }

    @Autowired
    org.springframework.context.ApplicationContext context;

    private void credential(long person, LocalDate expires) {
        jdbc.update(
                "INSERT INTO credential(staff_id,credential_type_id,issue_date,expiry_date) SELECT ?,id,?,? FROM (SELECT c.id AS id,c.name AS name,c.status AS status,c.version AS version,CAST(REPLACE(REPLACE(NULLIF(JSON_UNQUOTE(c.attributes->'$.createdAt'),'null'),'T',' '),'Z','') AS DATETIME(6)) AS created_at,COALESCE(NULLIF(JSON_UNQUOTE(c.attributes->'$.legacyCode'),'null'),c.code) AS code,NULLIF(JSON_UNQUOTE(c.attributes->'$.credentialGroup'),'null') AS credential_group,(c.attributes->'$.hasExpiry'=CAST('true' AS JSON)) AS has_expiry,c.attributes->'$.requiredForRoles' AS required_for_roles,(c.attributes->'$.hasPracticeScopes'=CAST('true' AS JSON)) AS has_practice_scopes FROM catalog_item c WHERE c.catalog_type='M09.CREDENTIAL_TYPE') credential_type WHERE code='FIRST_AID_TRAINING'",
                person,
                expires.minusDays(30),
                expires);
    }

    @Test
    void managerOnly_cannotAssignOnFloorShift_andGetsNoCommands() {
        current.set(new TestUsers(jdbc, time).staff(Role.NURSING_HOME_MANAGER).user());
        assertThatThrownBy(() -> create(usual()))
                .isInstanceOf(com.eldercare.backend.common.error.PermissionDeniedException.class);
        assertThat(service.allowedCommands(shifts.shift(shift, false))).isEmpty();
        assertThat(service.list(shift)).isEmpty();
    }

    @Test
    void FR_028_concurrentPrimaryCommandsOnlyOneSucceeds() throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var barrier = new CyclicBarrier(2);
        try {
            var a = pool.submit(() -> race(barrier));
            var b = pool.submit(() -> race(barrier));
            assertThat(List.of(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(true, false);
        } finally {
            pool.shutdownNow();
        }
    }

    private boolean race(CyclicBarrier barrier) throws Exception {
        barrier.await();
        try {
            create(usual());
            return true;
        } catch (BusinessException ex) {
            return false;
        }
    }

    /** Lỗi 2026-12-23: chuyển tầng mà phân công ở ca tầng cũ còn nguyên thì tầng mới không phân được ai. */
    @Test
    void FR_026_floorTransferReleasesOldFloorAssignmentsSoNewFloorCanAssign() {
        published();
        var direct = input(worker, "RESIDENT", resident, null, Role.CAREGIVER, "PRIMARY");
        long running = create(direct);
        long byFloor = create(usual());
        long oldFloor = floor, oldShift = shift;
        // Mỗi ca một tháng: shift() lập lịch riêng, mỗi tầng một lịch mỗi tháng
        Instant laterFrom = from.plusSeconds(35L * 86_400), laterTo = to.plusSeconds(35L * 86_400);
        shift = shift(worker, "PUBLISHED", laterFrom, laterTo);
        long future = create(direct);
        shift = shift(worker, "DRAFT", laterFrom.plusSeconds(35L * 86_400), laterTo.plusSeconds(35L * 86_400));
        long draft = create(direct);

        clock.setTo(from.plusSeconds(60));
        lifecycle.run(time.now(), time.now());
        long nextRoom = TestUsers.nextId();
        floor = TestUsers.nextId();
        locations.floor(floor, TestUsers.nextId()).room(nextRoom, floor);
        locations.closeStays(resident, time.now()).stay(resident, nextRoom, time.now(), null);
        long colleague = staff(Role.CAREGIVER);
        shift = shift(colleague, "PUBLISHED", laterFrom, laterTo);
        var next = input(colleague, "RESIDENT", resident, null, Role.CAREGIVER, "PRIMARY");
        assertThatThrownBy(() -> create(next))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("[Nhân viên kiểm thử phân công]")
                .hasMessageContaining("[Tầng kiểm thử]");

        var event = new com.eldercare.backend.roombedallocation.api.events.BedTransferred(
                resident, TestUsers.nextId(), TestUsers.nextId(), oldFloor, floor, time.now());
        var tx = new org.springframework.transaction.support.TransactionTemplate(transactions);
        // Sự kiện thật sau commit, xử lý bất đồng bộ
        tx.executeWithoutResult(s -> publisher.publishEvent(event));
        org.awaitility.Awaitility.await()
                .atMost(Duration.ofSeconds(20))
                .until(() -> "CANCELLED".equals(status(future)));

        assertThat(status(running)).isEqualTo("ENDED");
        assertThat(status(future)).isEqualTo("CANCELLED");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM staff_assignment WHERE id=?", Integer.class, draft))
                .isZero();
        assertThat(status(byFloor)).isEqualTo("ACTIVE");
        assertThat(tasks.endedAssignments()).contains(running).doesNotContain(future);
        long created = create(next);
        // Sự kiện chạy lại không gỡ phân công vừa lập ở tầng mới
        // (gọi thẳng đối tượng gốc để chạy đồng bộ, không qua proxy bất đồng bộ)
        ResidentTransferAssignmentEffects effects =
                org.springframework.test.util.AopTestUtils.getUltimateTargetObject(transferEffects);
        tx.executeWithoutResult(s -> effects.moved(event));
        assertThat(status(created)).isEqualTo("SCHEDULED");
        assertThat(shifts.shift(oldShift, false).scopeId()).isEqualTo(oldFloor);
    }

    /** Gửi cả tuần (Q-478): một lệnh chép mọi người phụ trách của ca, giữ người đã chọn, báo vị trí không chép được. */
    @Test
    void FR_032_copyResidentPrimariesFillsOnlyVacantPositions() {
        published();
        long source = shift;
        long kept = residentHere(ResidentStatus.IN_RESIDENCE), missing = residentHere(ResidentStatus.IN_RESIDENCE);
        long absent = residentHere(ResidentStatus.IN_RESIDENCE), replaced = residentHere(ResidentStatus.IN_RESIDENCE);
        long colleague = staff(Role.CAREGIVER), outsider = staff(Role.CAREGIVER), nurse = staff(Role.NURSING_STAFF);
        for (long person : List.of(colleague, outsider, nurse))
            jdbc.update("INSERT INTO shift_staff(shift_id,staff_id) VALUES (?,?)", source, person);
        create(usual());
        for (long person : List.of(resident, kept, absent))
            create(input(worker, "RESIDENT", person, null, Role.CAREGIVER, "PRIMARY"));
        long unlicensed = create(input(nurse, "RESIDENT", resident, null, Role.NURSING_STAFF, "PRIMARY"));
        long notInTarget = create(input(outsider, "RESIDENT", missing, null, Role.CAREGIVER, "PRIMARY"));
        long early = create(input(worker, "RESIDENT", replaced, null, Role.CAREGIVER, "PRIMARY"));
        jdbc.update("UPDATE staff_assignment SET status='CANCELLED' WHERE id=?", early);
        residents.changeStatus(absent, ResidentStatus.HOSPITALIZED, time.now());

        long next = insert(
                "INSERT INTO work_shift(schedule_id,template_id,scope_type,scope_id,starts_at,ends_at,requires_handover,status) SELECT schedule_id,template_id,scope_type,scope_id,starts_at + INTERVAL 1 DAY,ends_at + INTERVAL 1 DAY,FALSE,'PUBLISHED' FROM work_shift WHERE id=?",
                source);
        for (long person : List.of(worker, colleague, nurse))
            jdbc.update("INSERT INTO shift_staff(shift_id,staff_id) VALUES (?,?)", next, person);
        shift = next;
        long chosen = create(input(colleague, "RESIDENT", kept, null, Role.CAREGIVER, "PRIMARY"));

        var result = service.copy(source, next, true, target());

        assertThat(result.copiedIds()).hasSize(1);
        assertThat(result.notCopied())
                .extracting(AssignmentService.NotCopied::sourceAssignmentId)
                .containsExactlyInAnyOrder(unlicensed, notInTarget);
        assertThat(service.list(next))
                .extracting(a -> a.targetId() + ":" + a.staffId())
                .containsExactlyInAnyOrder(resident + ":" + worker, kept + ":" + colleague);
        assertThat(status(chosen)).isEqualTo("SCHEDULED");

        // Gửi lại không lập trùng
        assertThat(service.copy(source, next, true, target()).copiedIds()).isEmpty();
        assertThat(service.list(next)).hasSize(2);
    }

    private long residentHere(ResidentStatus status) {
        long id = TestUsers.nextId();
        locations.stay(id, room, from.minusSeconds(7200), null);
        residents.resident(id, "[Họ tên NCT kiểm thử]", null, status);
        return id;
    }

    private String status(long id) {
        return jdbc.queryForObject("SELECT status FROM staff_assignment WHERE id=?", String.class, id);
    }

    @Test
    void FR_027_earlyEndIsAtomicWithTaskEffectAndStopsScopeImmediately() {
        published();
        long id = create(usual());
        clock.setTo(from.plusSeconds(60));
        lifecycle.run(time.now(), time.now());
        tasks.failOnEnd(true);
        assertThatThrownBy(() -> service.end(id, new Reason("Đổi nhân viên"), target()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(jdbc.queryForObject("SELECT status FROM staff_assignment WHERE id=?", String.class, id))
                .isEqualTo("ACTIVE");
        tasks.failOnEnd(false);
        service.end(id, new Reason("Đổi nhân viên"), target());
        assertThat(tasks.endedAssignments()).contains(id);
        var cut = jdbc.queryForObject(
                        "SELECT actual_end_at FROM staff_assignment WHERE id=?", java.time.LocalDateTime.class, id)
                .toInstant(ZoneOffset.UTC);
        assertThat(assignments.history(worker, from, to)).anyMatch(a -> cut.equals(a.scopeEndsAt()));
        assertThat(assignments.activeAt(worker, time.now())).isEmpty();
    }

    @Autowired
    com.eldercare.backend.staffing.internal.assignment.service.AssignmentQueries queries;

    @Autowired
    com.eldercare.backend.administration.parameter.api.ParameterApi parameters;

    @Autowired
    @Qualifier("shiftLocationReferences")
    com.eldercare.backend.roombedallocation.api.spi.LocationReferences locationReferences;
}
