package com.eldercare.backend.reporting;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.administration.account.api.dto.MetricGroupRestrictions;
import com.eldercare.backend.administration.account.api.dto.MetricGroupRestrictions.Kind;
import com.eldercare.backend.administration.account.api.dto.MetricGroupRestrictions.Restriction;
import com.eldercare.backend.administration.account.api.dto.ReportChannel;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.document.FacilityInfo;
import com.eldercare.backend.reporting.internal.export.domain.ExportContent;
import com.eldercare.backend.reporting.internal.export.domain.ExportContent.DetailLine;
import com.eldercare.backend.reporting.internal.export.domain.ExportContent.SummaryRow;
import com.eldercare.backend.reporting.internal.export.domain.ExportWorkbook;
import com.eldercare.backend.reporting.internal.export.domain.ExportWorkbook.Header;
import com.eldercare.backend.reporting.internal.metric.domain.DetailRow;
import com.eldercare.backend.reporting.internal.metric.domain.GroupScope;
import com.eldercare.backend.reporting.internal.metric.domain.Metric;
import com.eldercare.backend.reporting.internal.metric.domain.Metric.Computation;
import com.eldercare.backend.reporting.internal.metric.domain.MetricGroup;
import com.eldercare.backend.reporting.internal.metric.domain.MetricGroupAccess;
import com.eldercare.backend.reporting.internal.metric.domain.MetricRecord;
import com.eldercare.backend.reporting.internal.metric.domain.ValueLabel;
import com.eldercare.backend.reporting.internal.scope.domain.ReportScope;
import com.eldercare.backend.reporting.internal.scope.domain.ReportScope.Grant;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** FR-007, FR-010a, FR-061 (016): các nhánh còn lại của lớp domain module Báo cáo. */
class ReportingRemainingDomainBranchTest {
    private static final Instant T0 = Instant.parse("2026-11-04T08:00:00Z");

    // ---- Metric
    // ------------------------------------------------------------------------------------------------------

    record Rec(String sourceKey, Long floorAreaId, Long residentId, boolean voided) implements MetricRecord {
        @Override
        public Instant referenceTime() {
            return T0;
        }
    }

    private static DetailRow detail(Rec r) {
        return new DetailRow(
                r.sourceKey(),
                "005",
                "TASK",
                "OK",
                T0,
                r.floorAreaId(),
                "Tầng",
                r.residentId(),
                null,
                null,
                Map.of(),
                null,
                Map.of(),
                false,
                false,
                true);
    }

    private static final Metric<Rec> COUNT = new Metric<>(
            "X.COUNT",
            MetricGroup.RESIDENTS,
            "Đếm",
            "định nghĩa",
            "005",
            new Computation.Count<>(r -> true),
            r -> "T" + r.floorAreaId(),
            MetricRemain::detail);

    private static final Metric<Rec> WITHOUT_BREAKDOWN = new Metric<>(
            "X.PLAIN",
            MetricGroup.RESIDENTS,
            "Đếm",
            "định nghĩa",
            "005",
            new Computation.Count<>(r -> true),
            null,
            MetricRemain::detail);

    /** Lớp trợ giúp để tham chiếu phương thức tĩnh của lớp ngoài trong khởi tạo hằng. */
    private static final class MetricRemain {
        static DetailRow detail(Rec r) {
            return ReportingRemainingDomainBranchTest.detail(r);
        }
    }

    private static final List<Rec> RECORDS =
            List.of(new Rec("a", 1L, 10L, false), new Rec("b", 1L, null, false), new Rec("c", 2L, 20L, false));

    @Test
    void included_aVoidedRecordIsLeftOutAndEachSourceKeyCountsOnce() {
        var all = Stream.of(
                new Rec("a", 1L, 10L, false),
                new Rec("a", 1L, 10L, false),
                new Rec("b", 1L, 11L, true),
                new Rec("c", 2L, 12L, false));

        var included = COUNT.included(all, r -> true);

        assertThat(included).extracting(Rec::sourceKey).containsExactly("a", "c");
    }

    @Test
    void residents_withoutAKeyEveryResidentOfTheContributingRecordsIsListed() {
        assertThat(COUNT.residents(RECORDS, null)).containsExactlyInAnyOrder(10L, 20L);
    }

    @Test
    void residents_withAKeyOnlyTheResidentsOfThatBreakdownAreListed() {
        assertThat(COUNT.residents(RECORDS, "T1")).containsExactly(10L);
        assertThat(COUNT.residents(RECORDS, "T2")).containsExactly(20L);
        assertThat(COUNT.residents(RECORDS, "T3")).isEmpty();
    }

    @Test
    void residents_aMetricWithoutABreakdownHasNoResidentsForAnyKey() {
        assertThat(WITHOUT_BREAKDOWN.residents(RECORDS, "T1")).isEmpty();
        assertThat(WITHOUT_BREAKDOWN.residents(RECORDS, null)).containsExactlyInAnyOrder(10L, 20L);
        assertThat(WITHOUT_BREAKDOWN.details(RECORDS, "T1")).isEmpty();
    }

    // ---- MetricGroupAccess
    // ----------------------------------------------------------------------------------------------

    @Test
    void visibleGroups_listsTheGroupsWhereTheRolesHaveAnyScope() {
        var accountant = MetricGroupAccess.visibleGroups(Set.of(Role.ACCOUNTANT));
        var manager = MetricGroupAccess.visibleGroups(Set.of(Role.NURSING_HOME_MANAGER));

        assertThat(accountant).containsExactlyInAnyOrder(MetricGroup.INCURRED_COSTS, MetricGroup.BALANCES);
        assertThat(manager).containsExactlyInAnyOrder(MetricGroup.values());
        assertThat(MetricGroupAccess.visibleGroups(Set.of(Role.CAREGIVER))).isEmpty();
    }

    @Test
    void visibleGroups_aRestrictionRemovingTheOperationHidesTheGroupOnThatChannel() {
        var remove = new Restriction("BALANCES", ReportChannel.DASHBOARD, Kind.REMOVE_OPERATION);
        var restrictions = new MetricGroupRestrictions(Map.of(Role.ACCOUNTANT, List.of(remove)), List.of());

        assertThat(MetricGroupAccess.visibleGroups(Set.of(Role.ACCOUNTANT), ReportChannel.DASHBOARD, restrictions))
                .containsExactly(MetricGroup.INCURRED_COSTS);
        assertThat(MetricGroupAccess.visibleGroups(Set.of(Role.ACCOUNTANT), ReportChannel.REPORT, restrictions))
                .hasSize(2);
    }

    @Test
    void scopes_lowerScopeTurnsFacilityWideIntoAssignmentAndLeavesOtherScopesAlone() {
        var lower = new Restriction(null, null, Kind.LOWER_SCOPE);
        var restrictions = new MetricGroupRestrictions(Map.of(), List.of(lower));

        assertThat(MetricGroupAccess.scopes(
                        Set.of(Role.OFFICE_STAFF), MetricGroup.BEDS, ReportChannel.REPORT, restrictions))
                .containsExactly(GroupScope.ASSIGNMENT);
        assertThat(MetricGroupAccess.scopes(
                        Set.of(Role.FLOOR_MANAGER), MetricGroup.BEDS, ReportChannel.REPORT, restrictions))
                .containsExactly(GroupScope.ASSIGNED_FLOORS);
        assertThat(MetricGroupAccess.scopes(
                        Set.of(Role.CAREGIVER), MetricGroup.BEDS, ReportChannel.REPORT, restrictions))
                .isEmpty();
    }

    // ---- ReportScope
    // -------------------------------------------------------------------------------------------------------

    private static Grant grant(Set<Long> floors, Set<Long> rooms, Set<Long> residents, Set<Long> common) {
        return new Grant(floors, rooms, residents, common, null, null);
    }

    @Test
    void isEmpty_aScopeIsEmptyOnlyWhenEveryGrantListsNothing() {
        var none = Set.<Long>of();
        var some = Set.of(1L);

        assertThat(ReportScope.of(List.of()).isEmpty()).isTrue();
        assertThat(ReportScope.of(List.of(grant(none, none, none, none))).isEmpty())
                .isTrue();
        assertThat(ReportScope.of(List.of(grant(some, none, none, none))).isEmpty())
                .isFalse();
        assertThat(ReportScope.of(List.of(grant(none, some, none, none))).isEmpty())
                .isFalse();
        assertThat(ReportScope.of(List.of(grant(none, none, some, none))).isEmpty())
                .isFalse();
        assertThat(ReportScope.of(List.of(grant(none, none, none, some))).isEmpty())
                .isFalse();
        assertThat(ReportScope.FACILITY.isEmpty()).isFalse();
    }

    // ---- ExportWorkbook
    // -----------------------------------------------------------------------------------------------

    private static SummaryRow summary(String key, Set<ValueLabel> labels, int pending, List<String> purged) {
        return new SummaryRow("X.COUNT", "Đếm", key, BigDecimal.TEN, null, null, labels, pending, purged);
    }

    private static Header header(Map<String, Object> filters, String costMode, String purpose) {
        return new Header(
                "Báo cáo",
                "Quản lý A",
                T0,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30),
                filters,
                costMode,
                purpose);
    }

    private static final FacilityInfo FACILITY = new FacilityInfo("Viện A", "Địa chỉ", "123", "0900", null);

    private static DetailLine line(DetailRow row) {
        return new DetailLine("X.COUNT", row);
    }

    private static DetailRow detailRow(Instant at, Map<String, Object> result, boolean pending) {
        return new DetailRow(
                "k",
                "005",
                "TASK",
                "OK",
                at,
                1L,
                "Tầng 1",
                2L,
                "Bà A",
                "Nhân viên",
                result,
                null,
                Map.of(),
                pending,
                false,
                true);
    }

    @Test
    void build_aSummaryOnlyWorkbookIsProducedWithoutTheOptionalHeaderLines() {
        var content = new ExportContent(false, List.of(summary(null, Set.of(), 0, List.of())), List.of());

        var bytes = ExportWorkbook.build(FACILITY, header(Map.of(), null, null), content);

        assertThat(bytes).isNotEmpty();
        assertThat(new String(bytes, 0, 2)).isEqualTo("PK");
    }

    @Test
    void build_theFiltersCostModePurposeAndIdentityDetailsAreAllWrittenWhenGiven() {
        var rows = List.of(
                line(detailRow(T0, Map.of("k", "v"), true)),
                line(detailRow(null, null, false)),
                line(detailRow(T0, Map.of(), false)));
        var content = new ExportContent(
                true,
                List.of(summary("Tầng 1", EnumSet.of(ValueLabel.PENDING_REVIEW, ValueLabel.NO_DATA), 2, List.of())),
                rows);

        var plain = ExportWorkbook.build(FACILITY, header(Map.of(), null, null), content);
        var full = ExportWorkbook.build(FACILITY, header(Map.of("tầng", 1), "ACTUAL", "kiểm tra"), content);

        assertThat(full.length).isGreaterThan(plain.length);
    }

    @Test
    void notes_joinsTheLabelsAndAddsCountsAndPurgedTypes() {
        var pending = summary(null, Set.of(ValueLabel.PENDING_REVIEW), 3, List.of());
        var purgedNone = summary(null, Set.of(ValueLabel.PURGED_BY_RETENTION), 0, List.of());
        var purgedTypes = summary(null, Set.of(ValueLabel.PURGED_BY_RETENTION), 0, List.of("A", "B"));
        var plain = summary(null, Set.of(ValueLabel.PROVISIONAL), 0, List.of());

        assertThat(ExportWorkbook.notes(pending)).isEqualTo("có bản ghi chờ xem lại (3)");
        assertThat(ExportWorkbook.notes(purgedNone)).isEqualTo("số liệu không đầy đủ do đã loại bỏ theo lưu trữ");
        assertThat(ExportWorkbook.notes(purgedTypes)).endsWith("(A, B)");
        assertThat(ExportWorkbook.notes(plain)).isEqualTo("tạm tính");
        assertThat(ExportWorkbook.notes(summary(null, Set.of(), 0, List.of()))).isEmpty();
    }
}
