package com.eldercare.backend.staffing;

import static org.assertj.core.api.Assertions.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.care.api.TaskHandoverApi;
import com.eldercare.backend.care.api.dto.TaskHandoverView;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.*;
import com.eldercare.backend.common.time.*;
import com.eldercare.backend.incident.api.AlertHandoverApi;
import com.eldercare.backend.incident.api.dto.AlertHandoverView;
import com.eldercare.backend.staffing.internal.handover.domain.PersonalHandoverView;
import com.eldercare.backend.staffing.internal.handover.service.PersonalHandoverService;
import com.eldercare.backend.staffing.internal.shift.persistence.ShiftStore;
import com.eldercare.backend.support.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;

/** Q-467: bàn giao việc còn lại giữa ca; lệnh thật và MySQL thật, cổng 005, 007 là bản giả ghi lại việc chuyển. */
@Import(PersonalHandoverIT.Config.class)
@Tag("Q-467")
class PersonalHandoverIT extends MySqlIntegrationTestBase {
    private static final java.util.concurrent.atomic.AtomicInteger sequence =
            new java.util.concurrent.atomic.AtomicInteger();

    @Autowired
    PersonalHandoverService service;

    @Autowired
    JdbcTemplate jdbc;

    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    BusinessTime time;

    @Autowired
    TestClockControl clock;

    @Autowired
    com.eldercare.backend.administration.account.api.spi.AssignmentApi scopeAssignments;

    @Autowired
    SwitchableUser current;

    @Autowired
    FakeTasks tasks;

    @Autowired
    FakeHeld held;

    @Autowired
    List<com.eldercare.backend.common.work.WorkItemSource> workSources;

    private CurrentUser giver, mate, carer, nextNurse, otherFloorNurse, manager;
    private long floor, shift, next, t1, t2, incident;
    private Instant starts, ends;

    @BeforeEach
    void setup() {
        starts = Instant.parse("2036-02-01T00:00:00Z").plus(Duration.ofDays(sequence.incrementAndGet()));
        ends = starts.plusSeconds(8 * 3600);
        floor = TestUsers.nextId();
        giver = person(Role.NURSING_STAFF);
        manager = person(Role.FLOOR_MANAGER);
        jdbc.update(
                "INSERT INTO staff_assignment(kind,staff_id,floor_area_id,starts_at,assigned_by,reason,status) VALUES ('FLOOR_MANAGER',?,?,?,1,'[Q-476]','ACTIVE')",
                staff(manager),
                floor,
                ShiftStore.sql(starts.minusSeconds(3600)));
        mate = person(Role.NURSING_STAFF);
        carer = person(Role.CAREGIVER);
        nextNurse = person(Role.NURSING_STAFF);
        otherFloorNurse = person(Role.NURSING_STAFF);
        long template = AssignmentFixtures.insert(
                jdbc,
                "INSERT INTO catalog_item(catalog_type,module,name,status,attributes) VALUES ('M09.SHIFT_TEMPLATE','M09',?,'ACTIVE',JSON_OBJECT('startTime','07:00:00','endTime','15:00:00','scopeType','FLOOR','requiresHandover',CAST('false' AS JSON),'originalName','x'))",
                "[Mẫu Q-467] #" + TestUsers.nextId());
        long schedule = AssignmentFixtures.insert(
                jdbc,
                "INSERT INTO shift_schedule(month,scope_type,scope_id,status) VALUES ('2036-02','FLOOR',?,'PUBLISHED')",
                floor);
        shift = shift(schedule, template, floor, starts, ends, giver, mate, carer);
        jdbc.update("UPDATE work_shift SET status='IN_PROGRESS' WHERE id=?", shift);
        next = shift(schedule, template, floor, ends, ends.plusSeconds(8 * 3600), nextNurse);
        long otherFloor = TestUsers.nextId();
        long otherSchedule = AssignmentFixtures.insert(
                jdbc,
                "INSERT INTO shift_schedule(month,scope_type,scope_id,status) VALUES ('2036-02','FLOOR',?,'PUBLISHED')",
                otherFloor);
        shift(otherSchedule, template, otherFloor, starts, ends, otherFloorNurse);
        t1 = TestUsers.nextId();
        t2 = TestUsers.nextId();
        incident = TestUsers.nextId();
        tasks.reset();
        held.reset();
        tasks.add(t1, shift, staff(giver));
        tasks.add(t2, shift, staff(giver));
        held.add(new AlertHandoverApi.SourceRef("INCIDENT", incident), giver.accountId());
        clock.setTo(starts.plusSeconds(3600));
        current.set(giver);
    }

    @AfterEach
    void reset() {
        clock.reset();
    }

    @Test
    void giao_roiNhan_chuyenCongViecVaSuCo() {
        var given = service.give(shift);
        assertThat(given.items()).extracting(PersonalHandoverView.Item::id).containsExactly(t1, t2, incident);
        current.set(mate);
        assertThat(service.visible()).extracting(PersonalHandoverView::key).doesNotContain(given.key());
        approve(given.key(), mate);
        assertThat(service.visible()).extracting(PersonalHandoverView::key).contains(given.key());
        service.receive(given.key());
        assertThat(tasks.performer(t1)).isEqualTo(staff(mate));
        assertThat(tasks.performer(t2)).isEqualTo(staff(mate));
        assertThat(held.holder(incident)).isEqualTo(mate.accountId());
        assertThat(held.note(incident)).startsWith("Nhận bàn giao từ ");
        assertThat(service.visible()).extracting(PersonalHandoverView::key).doesNotContain(given.key());
        // Q-514: người nhận được giao thêm (Hỗ trợ) các người cao tuổi của việc nhận, trong ca nhận, để thấy và ghi
        // việc.
        assertThat(support(staff(mate), shift)).containsExactlyInAnyOrder(t1, t2);
        // Q-476: Điều dưỡng cũng được Trưởng tầng chỉ định nhận việc của Nhân viên chăm sóc.
        tasks.reset();
        held.reset();
        tasks.add(t1, shift, staff(carer));
        current.set(carer);
        var caregiverRequest = service.give(shift);
        approve(caregiverRequest.key(), mate);
        service.receive(caregiverRequest.key());
        assertThat(tasks.performer(t1)).isEqualTo(staff(mate));
        // Đã có phân công người đó trong ca thì không thêm dòng trùng.
        assertThat(support(staff(mate), shift)).containsExactlyInAnyOrder(t1, t2);
    }

    /** Kiểm thử 2026-12-08: đơn chờ duyệt vào "Việc của tôi" của Trưởng tầng được giao, duyệt xong thì hết. */
    @Test
    void donChoDuyet_vaoViecCuaToiCuaTruongTang() {
        var given = service.give(shift);
        current.set(mate);
        assertThat(handoverWork()).isEmpty();
        current.set(manager);
        assertThat(handoverWork()).singleElement().satisfies(item -> {
            assertThat(item.title()).endsWith("bàn giao 3 việc còn lại, chờ duyệt");
            assertThat(item.steps()).containsExactly(com.eldercare.backend.common.work.WorkStep.APPROVE);
        });
        approve(given.key(), mate);
        current.set(manager);
        assertThat(handoverWork()).isEmpty();
    }

    private List<com.eldercare.backend.common.work.WorkItem> handoverWork() {
        return workSources.stream()
                .flatMap(source -> source.items().stream())
                .filter(item -> item.flow() == com.eldercare.backend.common.work.WorkFlow.HANDOVER)
                .toList();
    }

    @Test
    void nhan_khacVaiTro_409_khongDoi() {
        var given = service.give(shift);
        current.set(carer);
        assertThat(service.visible()).extracting(PersonalHandoverView::key).doesNotContain(given.key());
        assertThatThrownBy(() -> service.receive(given.key())).isInstanceOf(ConditionNotMetException.class);
        assertThat(tasks.performer(t1)).isEqualTo(staff(giver));
        assertThat(held.holder(incident)).isEqualTo(giver.accountId());
    }

    @Test
    void nhan_haiLan_lanSau409() {
        var given = service.give(shift);
        approve(given.key(), mate);
        service.receive(given.key());
        current.set(nextNurse);
        assertThatThrownBy(() -> service.receive(given.key()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("đã được nhận");
        assertThat(tasks.performer(t1)).isEqualTo(staff(mate));
    }

    @Test
    void mucDaDong_boQua() {
        var given = service.give(shift);
        tasks.close(t2);
        approve(given.key(), mate);
        service.receive(given.key());
        assertThat(tasks.performer(t1)).isEqualTo(staff(mate));
        assertThat(tasks.performer(t2)).isEqualTo(staff(giver));
    }

    @Test
    void giaoLai_gopMucCu() {
        var first = service.give(shift);
        long t3 = TestUsers.nextId();
        tasks.add(t3, shift, staff(giver));
        var second = service.give(shift);
        assertThat(second.key()).isNotEqualTo(first.key());
        assertThat(second.items()).extracting(PersonalHandoverView.Item::id).containsExactly(t1, t2, t3, incident);
        approve(second.key(), mate);
        assertThat(service.visible())
                .extracting(PersonalHandoverView::key)
                .contains(second.key())
                .doesNotContain(first.key());
        assertThatThrownBy(() -> service.receive(first.key())).isInstanceOf(BusinessException.class);
    }

    @Test
    void nguoiCaSau_nhanTruocGio() {
        var given = service.give(shift);
        approve(given.key(), nextNurse);
        assertThat(service.visible()).extracting(PersonalHandoverView::key).contains(given.key());
        service.receive(given.key());
        assertThat(tasks.performer(t1)).isEqualTo(staff(nextNurse));
        // Q-514: người ca sau nhận trước giờ: phân công ở ca sau, có hiệu lực từ lúc nhận để thấy việc trên checklist
        // ngay (không chờ CFG-M15-07 trước giờ vào ca sau).
        assertThat(support(staff(nextNurse), next)).containsExactlyInAnyOrder(t1, t2);
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM staff_assignment WHERE staff_id=? AND shift_id=? AND status='ACTIVE' AND starts_at>=? AND starts_at<?",
                        Integer.class,
                        staff(nextNurse),
                        next,
                        ShiftStore.sql(starts),
                        ShiftStore.sql(ends)))
                .isEqualTo(2);
        // Phạm vi (002) phải có phân công này ngay lúc nhận dù ca sau còn xa: người nhận thấy việc trên checklist.
        var at = clock.instant();
        assertThat(scopeAssignments.history(staff(nextNurse), at.minusSeconds(1), at.plusSeconds(1)))
                .anySatisfy(a -> {
                    assertThat(a.shiftId()).isEqualTo(next);
                    assertThat(a.from()).isBeforeOrEqualTo(at);
                });
    }

    @Test
    void nguoiCaSau_daCoPhanCongTuDauCa_vanDuocMoPhamViNgay() {
        // Phân công thường của ca sau chỉ mở phạm vi từ CFG-M15-07 trước giờ vào ca; nhận bàn giao sớm hơn thì vẫn phải
        // có phân công hiệu lực từ lúc nhận.
        jdbc.update(
                "INSERT INTO staff_assignment(shift_id,staff_id,target_type,target_id,role,assignment_kind,assigned_nurse,starts_at,ends_at,status,source,created_at,created_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                next,
                staff(nextNurse),
                "RESIDENT",
                t1,
                Role.NURSING_STAFF.name(),
                "PRIMARY",
                false,
                ShiftStore.sql(ends),
                ShiftStore.sql(ends.plusSeconds(8 * 3600)),
                "SCHEDULED",
                "MANUAL",
                ShiftStore.sql(starts),
                1);
        var given = service.give(shift);
        approve(given.key(), nextNurse);
        service.receive(given.key());
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM staff_assignment WHERE staff_id=? AND shift_id=? AND target_id=? AND status='ACTIVE' AND starts_at>=? AND starts_at<?",
                        Integer.class,
                        staff(nextNurse),
                        next,
                        t1,
                        ShiftStore.sql(starts),
                        ShiftStore.sql(ends)))
                .isEqualTo(1);
    }

    private List<Long> support(long staffId, long shiftId) {
        return jdbc.queryForList(
                "SELECT target_id FROM staff_assignment WHERE kind='CARE' AND assignment_kind='SUPPORT' AND target_type='RESIDENT' AND staff_id=? AND shift_id=? AND status IN ('SCHEDULED','ACTIVE')",
                Long.class,
                staffId,
                shiftId);
    }

    @Test
    void khacTang_khongThayKhongNhan() {
        var given = service.give(shift);
        current.set(otherFloorNurse);
        assertThat(service.visible()).extracting(PersonalHandoverView::key).doesNotContain(given.key());
        assertThatThrownBy(() -> service.receive(given.key())).isInstanceOf(ConditionNotMetException.class);
    }

    @Test
    void huy_truocKhiNhan_khongConCho() {
        var given = service.give(shift);
        service.cancel(shift);
        current.set(mate);
        assertThat(service.visible()).extracting(PersonalHandoverView::key).doesNotContain(given.key());
        assertThatThrownBy(() -> service.receive(given.key())).isInstanceOf(BusinessException.class);
    }

    @Test
    void huy_khiChoDuyet_truongTangKhongPhanCongDuoc() {
        var given = service.give(shift);
        service.cancel(shift);
        current.set(manager);
        assertThat(service.visible()).extracting(PersonalHandoverView::key).doesNotContain(given.key());
        assertThatThrownBy(() -> service.approve(given.key(), staff(mate))).isInstanceOf(BusinessException.class);
    }

    @Test
    void banGiaoCuoiCa_hienNhanChoNhan() {
        var given = service.give(shift);
        assertThat(service.pendingSources()).contains("TASK:" + t1, "INCIDENT:" + incident);
        approve(given.key(), mate);
        service.receive(given.key());
        assertThat(service.pendingSources()).doesNotContain("TASK:" + t1, "INCIDENT:" + incident);
    }

    @Test
    void khongConViec_409() {
        tasks.reset();
        held.reset();
        assertThatThrownBy(() -> service.give(shift)).isInstanceOf(BusinessException.class);
    }

    private void approve(String key, CurrentUser recipient) {
        long before = tasks.performer(t1);
        current.set(manager);
        service.approve(key, staff(recipient));
        assertThat(tasks.performer(t1)).isEqualTo(before);
        current.set(recipient);
    }

    private static long staff(CurrentUser user) {
        return user.staffId().orElseThrow();
    }

    private CurrentUser person(Role role) {
        var p = new TestUsers(jdbc, time).staff(role);
        jdbc.update(
                "INSERT INTO staff_profile(id,full_name,position,account_id) VALUES (?,'[Nhân viên Q-467]','Điều dưỡng',?)",
                p.staffId(),
                p.accountId());
        return p.user();
    }

    private long shift(
            long schedule,
            long template,
            long scope,
            Instant from,
            Instant to,
            CurrentUser lead,
            CurrentUser... others) {
        long id = AssignmentFixtures.insert(
                jdbc,
                "INSERT INTO work_shift(schedule_id,template_id,starts_at,ends_at,scope_type,scope_id,requires_handover,status,lead_staff_id) VALUES (?,?,?,?,'FLOOR',?,FALSE,'PUBLISHED',?)",
                schedule,
                template,
                ShiftStore.sql(from),
                ShiftStore.sql(to),
                scope,
                staff(lead));
        jdbc.update("INSERT INTO shift_staff(shift_id,staff_id) VALUES (?,?)", id, staff(lead));
        for (var other : others)
            jdbc.update("INSERT INTO shift_staff(shift_id,staff_id) VALUES (?,?)", id, staff(other));
        return id;
    }

    /** Bản giả cổng 005: công việc mở theo ca và người làm; ghi lại việc chuyển. */
    static class FakeTasks implements TaskHandoverApi {
        private record Task(long shiftId, long performer, boolean closed) {}

        private final Map<Long, Task> rows = new ConcurrentHashMap<>();

        void reset() {
            rows.clear();
        }

        void add(long id, long shiftId, long performer) {
            rows.put(id, new Task(shiftId, performer, false));
        }

        void close(long id) {
            rows.computeIfPresent(id, (k, t) -> new Task(t.shiftId(), t.performer(), true));
        }

        long performer(long id) {
            return rows.get(id).performer();
        }

        @Override
        public List<TaskHandoverView> unclosed(long floorAreaId, long shiftId) {
            return List.of();
        }

        @Override
        public Map<Long, TaskHandoverView> currentStatus(Collection<Long> ids) {
            var out = new HashMap<Long, TaskHandoverView>();
            for (long id : ids) {
                var t = rows.get(id);
                if (t != null)
                    out.put(
                            id,
                            new TaskHandoverView(
                                    id,
                                    id, // Q-514: mỗi việc của một người cao tuổi riêng (mã người = mã việc)
                                    null,
                                    "Việc #" + id,
                                    Instant.EPOCH,
                                    t.closed() ? "COMPLETED" : "DUE",
                                    "NORMAL"));
            }
            return out;
        }

        @Override
        public void recordedInHandover(long handoverId, Collection<Long> taskIds) {}

        @Override
        public List<Long> openOf(long shiftId, long staffId) {
            return rows.entrySet().stream()
                    .filter(e -> e.getValue().shiftId() == shiftId
                            && e.getValue().performer() == staffId
                            && !e.getValue().closed())
                    .map(Map.Entry::getKey)
                    .sorted()
                    .toList();
        }

        @Override
        public List<String> takeoverProblems(Collection<Long> ids, long toStaffId, Set<Role> toRoles) {
            return toRoles.contains(Role.NURSING_STAFF) ? List.of() : List.of("Vai trò không phù hợp công việc");
        }

        @Override
        public void transfer(Collection<Long> ids, long from, long to) {
            for (long id : ids) {
                var t = rows.get(id);
                if (t != null && !t.closed() && t.performer() == from) rows.put(id, new Task(t.shiftId(), to, false));
            }
        }
    }

    /** Bản giả cổng 007: sự cố, cảnh báo đang giữ theo tài khoản. */
    static class FakeHeld implements AlertHandoverApi {
        private final Map<SourceRef, Long> holders = new ConcurrentHashMap<>();
        private final Map<Long, String> notes = new ConcurrentHashMap<>();

        void reset() {
            holders.clear();
            notes.clear();
        }

        void add(SourceRef ref, long accountId) {
            holders.put(ref, accountId);
        }

        long holder(long id) {
            return holders.get(new SourceRef("INCIDENT", id));
        }

        String note(long id) {
            return notes.get(id);
        }

        @Override
        public List<AlertHandoverView> open(long floorAreaId, long shiftId) {
            return List.of();
        }

        @Override
        public Map<SourceRef, AlertHandoverView> currentStatus(Collection<SourceRef> sources) {
            var out = new HashMap<SourceRef, AlertHandoverView>();
            for (var ref : sources)
                out.put(
                        ref,
                        new AlertHandoverView(
                                ref.id(), ref.group(), 1L, null, "Mô tả", "MONITORING", "LOW", Instant.EPOCH));
            return out;
        }

        @Override
        public void onHandoverConfirmed(long handoverId, long previousShiftId, Long nextShiftId, long floorAreaId) {}

        @Override
        public List<SourceRef> heldBy(long accountId) {
            return holders.entrySet().stream()
                    .filter(e -> e.getValue() == accountId)
                    .map(Map.Entry::getKey)
                    .toList();
        }

        @Override
        public void transferHeld(Collection<SourceRef> sources, long from, long to, String note) {
            for (var ref : sources) {
                if (Objects.equals(holders.get(ref), from)) {
                    holders.put(ref, to);
                    notes.put(ref.id(), note);
                }
            }
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Config {
        @Bean
        @Primary
        SwitchableUser current() {
            return new SwitchableUser();
        }

        @Bean
        @Primary
        FakeTasks fakeTasks() {
            return new FakeTasks();
        }

        @Bean
        @Primary
        FakeHeld fakeHeld() {
            return new FakeHeld();
        }
    }
}
