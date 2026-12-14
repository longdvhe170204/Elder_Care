package com.eldercare.backend.medication;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.administration.account.api.spi.AssignmentKind;
import com.eldercare.backend.administration.account.api.spi.AssignmentView;
import com.eldercare.backend.administration.account.api.spi.BedAllocationView;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.medication.internal.dose.domain.DoseReview;
import com.eldercare.backend.medication.internal.dose.persistence.DoseReviewRepository;
import com.eldercare.backend.support.MySqlIntegrationTestBase;
import com.eldercare.backend.support.TestUsers;
import com.eldercare.backend.support.TestUsers.TestUser;
import com.eldercare.backend.support.fake.administration.FakeAssignments;
import com.eldercare.backend.support.fake.administration.FakeBedAllocations;
import com.eldercare.backend.support.fake.administration.FakeFamilyRelationships;
import com.eldercare.backend.support.fake.administration.FakeM15Config;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * FR-049 (NFR-01): chỉ người có quyền, đúng phạm vi mới đọc được liều thuốc và thuốc gia đình gửi; giao, nhận lại thuốc mang
 * theo, Không mang thuốc (FR-048a, 048b) và kết quả xem lại liều (FR-029) chỉ Điều dưỡng trong phạm vi.
 */
@AutoConfigureMockMvc
@Import({FakeM15Config.class, FR_049_MedicationAccessIT.Relations.class})
class FR_049_MedicationAccessIT extends MySqlIntegrationTestBase {

    @TestConfiguration
    static class Relations {
        @Bean
        @Primary
        FakeFamilyRelationships readAccessRelationships() {
            return new FakeFamilyRelationships();
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessTime time;

    @Autowired
    FakeAssignments assignments;

    @Autowired
    FakeBedAllocations bedAllocations;

    @Autowired
    FakeFamilyRelationships relationships;

    @Autowired
    DoseReviewRepository reviews;

    private TestUsers users;
    private String manager;
    private String nurseInScope;
    private String nurseOutOfScope;
    private String kitchen;
    private String office;
    private String family;
    private String otherFamily;
    private String doseKey;
    private long residentId;
    private long batchId;
    private long prescriptionId;
    private List<String> doseReads;

    @BeforeEach
    void data() {
        users = new TestUsers(jdbc, time);
        residentId = TestUsers.nextId();
        manager = bearer(users.staff(Role.NURSING_HOME_MANAGER));
        TestUser nurse = users.staff(Role.NURSING_STAFF);
        assignToFloorOf(nurse, residentId);
        nurseInScope = bearer(nurse);
        TestUser other = users.staff(Role.NURSING_STAFF);
        assignToFloorOf(other, TestUsers.nextId());
        nurseOutOfScope = bearer(other);
        kitchen = bearer(users.staff(Role.KITCHEN_STAFF));
        office = bearer(users.staff(Role.OFFICE_STAFF));
        family = familyOf(residentId);
        otherFamily = familyOf(TestUsers.nextId());

        long medication = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO catalog_item(id, catalog_type, module, code, name, status)"
                        + " VALUES (?, 'MEDICATION', 'M07', ?, ?, 'ACTIVE')",
                medication,
                "ACC" + medication,
                "[Thuốc kiểm quyền " + medication + "]");
        Instant due = time.now().truncatedTo(ChronoUnit.MINUTES);
        long prescription = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO prescription(id, resident_id, medication_id, active_ingredient_ids, dosage, dosage_unit,"
                        + " route, prescription_type, frequency_type, started_at, medication_source, prescriber_type,"
                        + " created_at) VALUES (?,?,?,'[]',1,'viên','uống','PERIODIC','EVERY_N_HOURS',?,'FACILITY',"
                        + "'INTERNAL',?)",
                prescription,
                residentId,
                medication,
                Timestamp.from(due),
                Timestamp.from(due));
        jdbc.update(
                "INSERT INTO medication_dose(id, prescription_id, resident_id, medication_id, scheduled_time,"
                        + " window_from, window_to, dosage, dosage_unit, medication_source)"
                        + " VALUES (?,?,?,?,?,?,?,1,'viên','FACILITY')",
                TestUsers.nextId(),
                prescription,
                residentId,
                medication,
                Timestamp.from(due),
                Timestamp.from(due.minusSeconds(1800)),
                Timestamp.from(due.plusSeconds(1800)));
        batchId = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO family_medication_batch(id, resident_id, custom_name, initial_quantity, unit,"
                        + " deliverer_type, receiver_id, received_at, prescription_bindings) VALUES (?,?,'[Lô kiểm quyền]',10,'viên','FREE',1,?,'[]')",
                batchId,
                residentId,
                Timestamp.from(due));
        prescriptionId = prescription;
        doseKey = prescription + "-"
                + DateTimeFormatter.ofPattern("yyyyMMddHHmm").format(due.atZone(ZoneId.of("Asia/Ho_Chi_Minh")));
        doseReads = List.of(
                "/api/v1/residents/" + residentId + "/medication-schedule?from=" + due.minusSeconds(3600) + "&to="
                        + due.plusSeconds(3600),
                "/api/v1/medication-doses/history?residentId=" + residentId + "&fromDate=" + time.today() + "&toDate="
                        + time.today(),
                "/api/v1/medication-doses/" + doseKey,
                "/api/v1/residents/" + residentId + "/medications-to-bring",
                "/api/v1/residents/" + residentId + "/medication-handovers",
                "/api/v1/prescriptions/" + prescription + "/prn-administrations");
    }

    @Test
    void FR_049_dosesOfAResident_refusedWithoutTheRightOrOutOfScope() throws Exception {
        for (String path : doseReads) {
            for (String who : List.of(kitchen, office, family, otherFamily, nurseOutOfScope)) {
                assertThat(status(path, who)).as(path).isIn(403, 404);
            }
        }
    }

    @Test
    void FR_049_dosesOfAResident_readByManagerAndNurseInScope() throws Exception {
        for (String path : doseReads) {
            assertThat(status(path, manager)).as(path).isEqualTo(200);
            assertThat(status(path, nurseInScope)).as(path).isEqualTo(200);
        }
    }

    @Test
    void FR_049_medicationRound_onlyForDoseViewersAndWithinScope() throws Exception {
        String round = "/api/v1/medication-doses/rounds";
        for (String who : List.of(kitchen, office, family)) {
            assertThat(status(round, who)).isEqualTo(403);
        }
        assertThat(body(round, nurseInScope)).contains(doseKey);
        assertThat(body(round, nurseOutOfScope)).doesNotContain(doseKey);
    }

    @Test
    void FR_049_staffLists_refusedForRolesWithoutDoseView() throws Exception {
        for (String path : List.of("/api/v1/dose-reviews", "/api/v1/floors/1/temporary-nurses")) {
            for (String who : List.of(kitchen, office, family)) {
                assertThat(status(path, who)).as(path).isEqualTo(403);
            }
            assertThat(status(path, manager)).as(path).isEqualTo(200);
        }
    }

    @Test
    void FR_049_familyMedications_ownFamilyAndNurseInScopeOnly() throws Exception {
        for (String path : List.of(
                "/api/v1/residents/" + residentId + "/family-medications", "/api/v1/family-medications/" + batchId)) {
            for (String who : List.of(kitchen, office, otherFamily, nurseOutOfScope)) {
                assertThat(status(path, who)).as(path).isIn(403, 404);
            }
            for (String who : List.of(family, nurseInScope, manager)) {
                assertThat(status(path, who)).as(path).isEqualTo(200);
            }
        }
    }

    @Test
    void FR_048_medicationTakenOut_recordedOnlyByANurseInScope() throws Exception {
        String handover = "/api/v1/residents/" + residentId + "/medication-handovers";
        String handoverBody =
                "{\"recipient\":{\"type\":\"FREE\",\"fullName\":\"[Người nhận]\",\"relationship\":\"con\"},"
                        + "\"items\":[{\"prescriptionId\":" + prescriptionId + ",\"quantity\":1}]}";
        String noMedication = "/api/v1/residents/" + residentId + "/no-medication-orders";
        String noMedicationBody = "{\"tripId\":" + TestUsers.nextId() + ",\"reason\":\"[lý do]\"}";
        assertOnlyNurseInScope(handover, handoverBody);
        assertOnlyNurseInScope(noMedication, noMedicationBody);
        assertThat(post(handover, handoverBody, nurseInScope)).isEqualTo(201);
        // Chuyến không có thật: qua được kiểm quyền, bị chặn ở điều kiện nghiệp vụ
        assertThat(post(noMedication, noMedicationBody, nurseInScope)).isEqualTo(409);

        long handoverId = jdbc.queryForObject(
                "SELECT MAX(id) FROM medication_handover WHERE resident_id = ?", Long.class, residentId);
        String giveBack = "/api/v1/medication-handovers/" + handoverId + "/return";
        String giveBackBody = "{\"items\":[{\"prescriptionId\":" + prescriptionId + ",\"quantity\":1}]}";
        assertOnlyNurseInScope(giveBack, giveBackBody);
        assertThat(post(giveBack, giveBackBody, nurseInScope)).isEqualTo(200);
    }

    @Test
    void FR_029_doseReviewResult_recordedOnlyByANurseInScope() throws Exception {
        long usage = TestUsers.nextId();
        jdbc.update(
                "INSERT INTO dose_result(id, kind, result_type, prescription_id, resident_id, administered_at, dosage,"
                        + " dosage_unit, reason, synced_after_permission_loss, recorder_id, exceeded_limit, offline_flag,"
                        + " recorded_at) VALUES (?,'PRN','ADMINISTERED',?,?,?,1,'viên','[đau]',1,1,0,1,?)",
                usage,
                prescriptionId,
                residentId,
                Timestamp.from(time.now()),
                Timestamp.from(time.now()));
        long review = reviews.save(new DoseReview(null, usage, null, null, null, time.now()))
                .getId();
        String path = "/api/v1/dose-reviews/" + review + "/result";
        String body = "{\"result\":\"ACCEPTED\"}";
        assertOnlyNurseInScope(path, body);
        assertThat(post(path, body, nurseInScope)).isEqualTo(200);
    }

    @Test
    void Q_536_leftoverFamilyMedications_stayReachableByANurseOfTheLastBedFloor() throws Exception {
        String batches = "/api/v1/residents/" + residentId + "/family-medications";
        String leftovers = "/api/v1/family-medications/leftovers";
        endStay(residentId);

        for (String path : List.of(
                batches,
                "/api/v1/family-medications/" + batchId,
                "/api/v1/residents/" + residentId + "/medication-handovers")) {
            assertThat(status(path, nurseInScope)).as(path).isEqualTo(200);
            assertThat(status(path, nurseOutOfScope)).as(path).isIn(403, 404);
        }
        assertThat(body(leftovers, nurseInScope)).contains("\"residentId\":" + residentId);
        assertThat(body(leftovers, nurseOutOfScope)).doesNotContain("\"residentId\":" + residentId);
        for (String who : List.of(kitchen, office, family)) {
            assertThat(status(leftovers, who)).isEqualTo(403);
        }
        // Chỉ mở phần thuốc còn lại: liều, lịch thuốc vẫn ngoài phạm vi
        assertThat(status(doseReads.get(0), nurseInScope)).isIn(403, 404);

        jdbc.update("UPDATE family_medication_batch SET status = \u0027RETURNED\u0027 WHERE id = ?", batchId);
        assertThat(status(batches, nurseInScope)).isIn(403, 404);
        assertThat(body(leftovers, nurseInScope)).doesNotContain("\"residentId\":" + residentId);
    }

    // 11.4: hoàn trả, hủy, ngừng, dùng hết, báo sắp hết và tiếp nhận chỉ trong phạm vi của Điều dưỡng
    @Test
    void FR_049_familyMedicationCommands_onlyForANurseInScope() throws Exception {
        String batch = "/api/v1/family-medications/" + batchId;
        String person = "{\"type\":\"FREE\",\"fullName\":\"[Người nhận]\",\"relationship\":\"con\"}";
        var commands = java.util.Map.of(
                batch + "/return",
                        "{\"quantity\":1,\"returnedAt\":\"" + time.now() + "\",\"recipient\":" + person
                                + ",\"witness\":\"[Người chứng kiến]\"}",
                batch + "/dispose",
                        "{\"quantity\":1,\"kind\":\"EXPIRED\",\"witness\":\"[Người chứng kiến]\",\"reason\":\"[lý do]\"}",
                batch + "/stop-use", "{\"reason\":\"[lý do]\"}",
                batch + "/mark-depleted", "{}",
                batch + "/notify-running-low", "{}");
        for (var command : commands.entrySet()) {
            assertThat(post(command.getKey(), command.getValue(), nurseOutOfScope))
                    .as(command.getKey())
                    .isIn(403, 404);
            assertThat(post(command.getKey(), command.getValue(), nurseInScope))
                    .as(command.getKey())
                    .isNotIn(403, 404);
        }
    }

    @Test
    void Q_536_aResidentStillInStayWithoutABed_isNotOpenedByTheLastBedFloor() throws Exception {
        profile(residentId, "IN_RESIDENCE");
        bedAllocations.release(residentId);

        assertThat(status("/api/v1/residents/" + residentId + "/family-medications", nurseInScope))
                .isIn(403, 404);
    }

    private void endStay(long resident) {
        profile(resident, "DECEASED");
        bedAllocations.release(resident);
    }

    private void profile(long resident, String status) {
        jdbc.update(
                "INSERT INTO resident (id, profile_code, full_name, date_of_birth, gender, status, status_since,"
                        + " created_at, created_by) VALUES (?, ?, \u0027[Người đã rời viện]\u0027, \u00271940-01-01\u0027, \u0027MALE\u0027, ?, ?,"
                        + " NOW(6), 1)",
                resident,
                "Q527-" + resident,
                status,
                Timestamp.from(time.now()));
    }

    private void assertOnlyNurseInScope(String path, String body) throws Exception {
        for (String who : List.of(kitchen, office, family, otherFamily, manager, nurseOutOfScope)) {
            assertThat(post(path, body, who)).as(path).isIn(403, 404);
        }
    }

    private int post(String path, String body, String token) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(path)
                        .header("Authorization", token)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn()
                .getResponse()
                .getStatus();
    }

    private void assignToFloorOf(TestUser nurse, long resident) {
        long floor = TestUsers.nextId();
        bedAllocations.allocate(
                resident, new BedAllocationView(TestUsers.nextId(), TestUsers.nextId(), TestUsers.nextId(), floor));
        assignments.assign(
                nurse.staffId(),
                new AssignmentView(
                        AssignmentKind.SHIFT_MEMBER,
                        floor,
                        null,
                        null,
                        null,
                        time.now().minus(Duration.ofDays(1)),
                        null));
    }

    private String familyOf(long resident) {
        long member = TestUsers.nextId();
        relationships.relate(member, resident);
        return bearer(users.family(member));
    }

    private String bearer(TestUser who) {
        return TestUsers.bearer(users.session(who.accountId()));
    }

    private int status(String path, String token) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(path).header("Authorization", token))
                .andReturn()
                .getResponse()
                .getStatus();
    }

    private String body(String path, String token) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(path).header("Authorization", token))
                .andReturn()
                .getResponse()
                .getContentAsString();
    }
}
