package com.eldercare.backend.resident.web;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.common.error.web.ProblemBody;
import com.eldercare.backend.common.web.VersionEtag;
import com.eldercare.backend.resident.api.AssessmentApi;
import com.eldercare.backend.resident.api.ConsentApi;
import com.eldercare.backend.resident.api.dto.CareNeedView;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import com.eldercare.backend.resident.api.dto.StatusCommand;
import com.eldercare.backend.resident.internal.health.service.HealthItemService;
import com.eldercare.backend.resident.internal.health.service.HealthItemService.StatusFilter;
import com.eldercare.backend.resident.internal.health.service.InitialHealthRecordService;
import com.eldercare.backend.resident.internal.health.service.SelfReportedHealth;
import com.eldercare.backend.resident.internal.profile.service.ResidentProfileService;
import com.eldercare.backend.resident.internal.profile.service.ResidentProfileService.CreateResult;
import com.eldercare.backend.resident.internal.profile.service.ResidentProfileService.LinkedProfile;
import com.eldercare.backend.resident.internal.profile.service.ResidentProfileService.ProfileView;
import com.eldercare.backend.resident.internal.profile.service.ResidentProfileService.SearchPage;
import com.eldercare.backend.resident.internal.status.service.ProfileOpenGuard;
import com.eldercare.backend.resident.internal.status.service.ResidentStatusService;
import com.eldercare.backend.resident.internal.wish.service.EndOfLifeWishService;
import com.eldercare.backend.resident.internal.wish.service.TreatmentWishService;
import com.eldercare.backend.resident.web.request.CreateResidentBody;
import com.eldercare.backend.resident.web.request.UpdatePersonalInfoBody;
import com.eldercare.backend.resident.web.response.CreateProfileResultBody;
import com.eldercare.backend.resident.web.response.HealthItemBody;
import com.eldercare.backend.resident.web.response.ProfileBody;
import com.eldercare.backend.resident.web.response.ProfilePage;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Hồ sơ người cao tuổi: tạo, tra cứu, xem, cập nhật thông tin cá nhân, chuỗi hồ sơ trước (001 T020;
 * contracts/api-001.yaml, tag {@code profiles}). Lệnh trạng thái của hồ sơ thuộc 004.
 */
@RestController
@RequestMapping("/api/v1/residents")
class ResidentController {

    private static final String PROBLEM = "application/problem+json";
    private static final String UPDATE_PERSONAL_INFO = "UPDATE_PERSONAL_INFO";
    // Lệnh sức khỏe (US2): ghi mục và hồ sơ ban đầu cho Bác sĩ, Điều dưỡng (Hành chính khi Đang tiếp nhận); Q-476 bỏ
    // lệnh xác nhận hồ sơ, kiểm chứng mục, lập Nháp tự khai, ghi "Gia đình khai"
    private static final String RECORD_END_OF_LIFE_WISH = "RECORD_END_OF_LIFE_WISH";
    private static final String RECORD_TREATMENT_WISH = "RECORD_TREATMENT_WISH";
    private static final PermissionKey WRITE_HEALTH = new PermissionKey(Function.ALLERGY_CONDITION, Operation.UPDATE);
    private static final Map<String, PermissionKey> PROFILE_COMMANDS = Map.ofEntries(
            Map.entry(UPDATE_PERSONAL_INFO, new PermissionKey(Function.RESIDENT_PROFILE, Operation.UPDATE)),
            Map.entry("RECORD_HEALTH_ITEM", new PermissionKey(Function.ALLERGY_CONDITION, Operation.CREATE)),
            Map.entry("EXCLUDE_HEALTH_ITEM", WRITE_HEALTH),
            Map.entry("WRITE_INITIAL_HEALTH_RECORD", WRITE_HEALTH),
            // Đánh giá (US3): Bác sĩ, Điều dưỡng lập và sửa nháp; xác nhận chỉ Bác sĩ (quyền APPROVE, Phụ lục 27)
            Map.entry("CREATE_ASSESSMENT", new PermissionKey(Function.ASSESSMENT_CARE_LEVEL, Operation.CREATE)),
            Map.entry("CONFIRM_ASSESSMENT", new PermissionKey(Function.ASSESSMENT_CARE_LEVEL, Operation.APPROVE)),
            // Bản đồng ý (US5): Hành chính ghi nhận và rút lại (AC-09, Phụ lục 27)
            Map.entry("RECORD_CONSENT", new PermissionKey(Function.DATA_SHARING_CONSENT, Operation.CREATE)),
            Map.entry("WITHDRAW_CONSENT", new PermissionKey(Function.DATA_SHARING_CONSENT, Operation.UPDATE)),
            // Phiếu nguyện vọng (US7): Bác sĩ, Điều dưỡng ghi phiên bản mới; Hành chính khi Đang tiếp nhận (Phụ lục 27
            // T⁵²,
            // Q-476)
            Map.entry(RECORD_END_OF_LIFE_WISH, new PermissionKey(Function.END_OF_LIFE_WISHES, Operation.CREATE)),
            Map.entry(RECORD_TREATMENT_WISH, new PermissionKey(Function.ALLERGY_CONDITION, Operation.CREATE)));

    // Lệnh trạng thái (US4): khóa quyền theo data-model mục 2; hợp trạng thái hiện tại lọc thêm ở body()
    private static final Map<StatusCommand, PermissionKey> STATUS_COMMANDS = Map.of(
            StatusCommand.COMPLETE_ADMISSION,
            new PermissionKey(Function.ADMISSION_CONTRACT_DEPOSIT, Operation.CREATE),
            StatusCommand.CANCEL_ADMISSION,
            new PermissionKey(Function.ADMISSION_CONTRACT_DEPOSIT, Operation.CREATE),
            StatusCommand.GRANT_TEMPORARY_ABSENCE,
            new PermissionKey(Function.ABSENCE_RETURN, Operation.CREATE),
            StatusCommand.RECORD_RETURN,
            new PermissionKey(Function.ABSENCE_RETURN, Operation.CREATE),
            StatusCommand.TRANSFER_OUT,
            new PermissionKey(Function.TRANSFER_OUT, Operation.CREATE),
            StatusCommand.END_RESIDENCY,
            new PermissionKey(Function.RESIDENCY_END_DEATH, Operation.CREATE),
            StatusCommand.RECORD_DEATH,
            new PermissionKey(Function.RESIDENCY_END_DEATH, Operation.CREATE));

    private static final Map<String, PermissionKey> COMMANDS = allCommands();
    private static final PermissionKey SEE_TREATMENT_WISH =
            new PermissionKey(Function.ALLERGY_CONDITION, Operation.VIEW);
    private static final PermissionKey OFFICE_PROFILE = new PermissionKey(Function.RESIDENT_PROFILE, Operation.CREATE);

    private final ResidentProfileService profiles;
    private final PermissionApi permissions;
    private final CurrentUser currentUser;
    private final ConsentApi consents;
    private final EndOfLifeWishService endOfLifeWishes;
    private final TreatmentWishService treatmentWishes;
    private final HealthItemService healthItems;
    private final InitialHealthRecordService initialHealth;
    private final AssessmentApi assessments;
    private final org.springframework.beans.factory.ObjectProvider<com.eldercare.backend.resident.api.spi.ContractApi>
            contracts;
    private final com.eldercare.backend.common.time.BusinessTime time;

    ResidentController(
            ResidentProfileService profiles,
            PermissionApi permissions,
            CurrentUser currentUser,
            ConsentApi consents,
            EndOfLifeWishService endOfLifeWishes,
            TreatmentWishService treatmentWishes,
            HealthItemService healthItems,
            InitialHealthRecordService initialHealth,
            AssessmentApi assessments,
            org.springframework.beans.factory.ObjectProvider<com.eldercare.backend.resident.api.spi.ContractApi>
                    contracts,
            com.eldercare.backend.common.time.BusinessTime time) {
        this.contracts = contracts;
        this.time = time;
        this.healthItems = healthItems;
        this.initialHealth = initialHealth;
        this.assessments = assessments;
        this.profiles = profiles;
        this.permissions = permissions;
        this.currentUser = currentUser;
        this.consents = consents;
        this.endOfLifeWishes = endOfLifeWishes;
        this.treatmentWishes = treatmentWishes;
    }

    // Một transaction chỉ đọc cho cả danh sách: lời gọi từng hồ sơ dùng chung, không mở transaction riêng (đo
    // 2026-12-02)
    @Transactional(readOnly = true)
    @GetMapping
    @Tag(name = "profiles")
    @ProblemResponses.Forbidden
    @ApiResponse(responseCode = "200", description = "OK")
    ProfilePage search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) List<ResidentStatus> status,
            @RequestParam(required = false) String cursor) {
        SearchPage page = profiles.search(q, status == null ? Set.of() : EnumSet.copyOf(status), cursor, 20);
        // Cờ, loại lưu trú của cả trang đọc một lần, không đọc từng hồ sơ (đo 2026-12-03: 7 câu cho mỗi người)
        List<Long> ids = page.items().stream().map(ProfileView::id).toList();
        var flags = new ListFlags(
                consents.residentsWithCurrent(ids),
                endOfLifeWishes.residentsWithActive(ids),
                treatmentWishes.residentsWithActive(ids),
                isFamilyViewer() ? Set.of() : initialHealth.residentsWithRecord(ids));
        Map<Long, String> types = residenceTypes(ids);
        return new ProfilePage(
                page.items().stream()
                        .map(view -> body(view, flags).withResidenceType(types.get(view.id())))
                        .toList(),
                page.nextCursor());
    }

    /** Cờ của các hồ sơ trên một trang danh sách, đọc một lần. */
    private record ListFlags(
            Set<Long> consents, Set<Long> endOfLifeWishes, Set<Long> treatmentWishes, Set<Long> initialHealth) {}

    @PostMapping
    @Tag(name = "profiles")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Đã tạo, trạng thái ADMISSION_IN_PROGRESS"),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "422",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    ResponseEntity<CreateProfileResultBody> create(
            @RequestHeader(name = "Idempotency-Key", required = false) UUID idempotencyKey,
            @Valid @RequestBody CreateResidentBody body) {
        CreateResult created = profiles.create(body.personalInfo(), body.confirmed());
        return ResponseEntity.status(HttpStatus.CREATED)
                .eTag(VersionEtag.of(created.profile().version()))
                .body(new CreateProfileResultBody(body(created.profile()), created.warnings()));
    }

    @Transactional(readOnly = true)
    @GetMapping("/{id}")
    @Tag(name = "profiles")
    @ProblemResponses.NotFound
    @ApiResponse(responseCode = "200", description = "OK")
    ResponseEntity<ProfileBody> get(@PathVariable long id) {
        ProfileView view = profiles.view(ResidentProfileService.target(id));
        return ResponseEntity.ok().eTag(VersionEtag.of(view.version())).body(detail(view));
    }

    @PostMapping("/{id}/update-personal-info")
    @Tag(name = "profiles")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(
                responseCode = "409",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class))),
        @ApiResponse(
                responseCode = "412",
                content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemBody.class)))
    })
    ResponseEntity<ProfileBody> updatePersonalInfo(
            @PathVariable long id,
            @RequestHeader("If-Match") String ifMatch,
            @RequestHeader(name = "Idempotency-Key", required = false) UUID idempotencyKey,
            @Valid @RequestBody UpdatePersonalInfoBody body) {
        ProfileView updated = profiles.updatePersonalInfo(
                ResidentProfileService.target(id), ifMatch, body.personalInfo(), body.reason());
        return ResponseEntity.ok().eTag(VersionEtag.of(updated.version())).body(detail(updated));
    }

    @GetMapping("/{id}/linked-profiles")
    @Tag(name = "profiles")
    List<LinkedProfile> linkedProfiles(@PathVariable long id) {
        return profiles.linkedProfiles(ResidentProfileService.target(id));
    }

    /**
     * Lệnh tự khai của Hành chính (Q-476, sửa Q-412; BR-M01-18): Hành chính ghi hai phiếu nguyện vọng (có hiệu lực ngay)
     * chỉ khi người cao tuổi còn Đang tiếp nhận, không lập đánh giá (ô T⁵² của ma trận rộng hơn). Người khác giữ nguyên.
     */
    static void applySelfReportCommands(Set<String> commands, boolean officeOnly, ResidentStatus status) {
        if (!officeOnly) {
            return;
        }
        commands.remove("CREATE_ASSESSMENT");
        if (status != ResidentStatus.ADMISSION_IN_PROGRESS) {
            commands.removeAll(Set.of(RECORD_END_OF_LIFE_WISH, RECORD_TREATMENT_WISH));
        }
    }

    private static Map<String, PermissionKey> allCommands() {
        Map<String, PermissionKey> all = new HashMap<>(PROFILE_COMMANDS);
        STATUS_COMMANDS.forEach((command, key) -> all.put(command.name(), key));
        return Map.copyOf(all);
    }

    private ProfileBody body(ProfileView view) {
        return body(view, null);
    }

    /** {@code flags} rỗng thì đọc cờ của riêng hồ sơ (chi tiết, lệnh ghi). */
    private ProfileBody body(ProfileView view, ListFlags flags) {
        Set<String> commands = new HashSet<>(
                permissions.allowedCommands(currentUser, ResidentProfileService.target(view.id()), COMMANDS));
        // Hành chính chỉ ghi tự khai về sức khỏe khi Đang tiếp nhận (Q-400, BR-M01-17): không loại trừ mục
        if (SelfReportedHealth.isOfficeOnly(currentUser)) {
            commands.remove("EXCLUDE_HEALTH_ITEM");
            if (view.status() != ResidentStatus.ADMISSION_IN_PROGRESS) {
                commands.removeAll(Set.of("RECORD_HEALTH_ITEM", "WRITE_INITIAL_HEALTH_RECORD"));
            }
        }
        applySelfReportCommands(commands, SelfReportedHealth.isOfficeOnly(currentUser), view.status());
        // Trạng thái cuối: backend chặn 409 PROFILE_CLOSED nên không cho hiện nút (BUG-06). Lệnh ghi khác giữ nguyên vì
        // màn
        // còn dùng để hiện đính chính.
        if (ProfileOpenGuard.FINAL_STATUSES.contains(view.status())) {
            commands.remove(UPDATE_PERSONAL_INFO);
        }
        Set<String> statusCommands =
                ResidentStatusService.availableCommands(view.status(), currentUser.roles()).stream()
                        .map(Enum::name)
                        .collect(java.util.stream.Collectors.toSet());
        STATUS_COMMANDS.keySet().stream()
                .map(Enum::name)
                .filter(c -> !statusCommands.contains(c))
                .forEach(commands::remove);
        Target target = ResidentProfileService.target(view.id());
        // FR-023m: cờ phiếu nguyện vọng khi điều trị chỉ cho người đọc được nội dung hoặc Hành chính; Kế toán không có
        boolean sees = permissions
                        .hasPermission(currentUser, SEE_TREATMENT_WISH, target)
                        .allowed()
                || permissions
                        .hasPermission(currentUser, OFFICE_PROFILE, target)
                        .allowed();
        return ProfileBody.of(
                view,
                commands,
                flags != null
                        ? flags.consents().contains(view.id())
                        : consents.current(view.id()).isPresent(),
                flags != null ? flags.endOfLifeWishes().contains(view.id()) : endOfLifeWishes.hasActive(view.id()),
                sees
                        ? flags != null
                                ? flags.treatmentWishes().contains(view.id())
                                : treatmentWishes.hasActive(view.id())
                        : null,
                // Cờ có hồ sơ sức khỏe ban đầu cho nhân viên (Hành chính không đọc nội dung sau tiếp nhận, Q-400)
                isFamilyViewer()
                        ? null
                        : flags != null ? flags.initialHealth().contains(view.id()) : initialHealth.exists(view.id()),
                isFamilyViewer());
    }

    /**
     * Chi tiết hồ sơ (BUG-03; FR-008, FR-009, FR-022): mục sức khỏe chỉ nạp khi người xem có quyền; lưu ý và nhu cầu
     * không nạp cho người thân. Danh sách không nạp để tránh truy vấn theo từng dòng.
     */
    private ProfileBody detail(ProfileView view) {
        long id = view.id();
        Target target = ResidentProfileService.target(id);
        List<HealthItemBody> active = permissions
                        .hasPermission(currentUser, SEE_TREATMENT_WISH, target)
                        .allowed()
                ? healthItems.list(target, StatusFilter.ACTIVE).stream()
                        .map(HealthItemBody::of)
                        .toList()
                : List.of();
        if (isFamilyViewer()) {
            return body(view).withDetail(active, List.of(), null).withResidenceType(residenceType(id));
        }
        List<String> needs = assessments
                .latestConfirmed(id)
                .map(latest -> latest.careNeeds().stream()
                        .map(CareNeedView::name)
                        .sorted()
                        .toList())
                .orElse(List.of());
        String note = assessments.currentCareNote(List.of(id)).get(id).orElse(null);
        return body(view).withDetail(active, needs, note).withResidenceType(residenceType(id));
    }

    /** Loại lưu trú từ hợp đồng Hiệu lực hôm nay (004 cài {@code ContractApi}); dùng ở chi tiết và danh sách. */
    private String residenceType(long residentId) {
        var source = contracts.getIfAvailable();
        if (source == null) return null;
        return source.currentResidenceType(residentId, time.today())
                .map(Enum::name)
                .orElse(null);
    }

    /** Như {@link #residenceType} cho cả trang danh sách, một lần đọc. */
    private Map<Long, String> residenceTypes(List<Long> residentIds) {
        var source = contracts.getIfAvailable();
        Map<Long, String> result = new HashMap<>();
        if (source == null) return result;
        source.currentResidenceTypes(residentIds, time.today()).forEach((id, type) -> result.put(id, type.name()));
        return result;
    }

    private boolean isFamilyViewer() {
        return currentUser.type() == AccountType.FAMILY_MEMBER;
    }
}
