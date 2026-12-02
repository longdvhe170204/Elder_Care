package com.eldercare.backend.administration.account.internal.scope.service;

import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.spi.AssignmentApi;
import com.eldercare.backend.administration.account.api.spi.AssignmentView;
import com.eldercare.backend.administration.account.api.spi.BedAllocationApi;
import com.eldercare.backend.administration.account.api.spi.BedAllocationView;
import com.eldercare.backend.administration.account.api.spi.InvalidPermissionDataException;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Phân công góp vào phạm vi tại một thời điểm (002 T052; FR-032, research A-07), dùng chung cho phạm vi và quyền theo
 * nhiệm vụ (T053): phân công gắn ca góp trong {@code [bắt đầu ca − CFG-M15-07, kết thúc ca + CFG-M15-07)}; phân công
 * không gắn ca góp trong thời gian hiệu lực. Không đệm giữa các yêu cầu (FR-033): trong một yêu cầu đọc (GET) chỉ đọc
 * phân công của người xem một lần, vì danh sách kiểm phạm vi cho từng dòng (đo 2026-12-02).
 */
@Component
public class ActiveAssignments {
    private static final String READ_IN_REQUEST = ActiveAssignments.class.getName() + ".read";
    // Đọc dư hai bên (giây) để các lần gọi sau trong cùng yêu cầu (thời điểm lệch vài mili giây) dùng lại; covers vẫn
    // lọc
    // đúng. Là khoảng đọc kỹ thuật, không phải mốc nghiệp vụ nên không đặt kiểu Duration (TimeArchTest, constitution
    // XIII)
    private static final long REQUEST_PAD_SECONDS = 60;

    // ObjectProvider: 008, 003 đã cài; context không có bean (test không nạp module đó) thì dùng mặc định an toàn
    private final ObjectProvider<AssignmentApi> assignments;
    private final ObjectProvider<BedAllocationApi> bedAllocations;
    private final ParameterApi parameters;

    ActiveAssignments(
            ObjectProvider<AssignmentApi> assignments,
            ObjectProvider<BedAllocationApi> bedAllocations,
            ParameterApi parameters) {
        this.assignments = assignments;
        this.bedAllocations = bedAllocations;
        this.parameters = parameters;
    }

    /** Khoảng CFG-M15-07 trước và sau giờ ca. */
    public Duration margin() {
        return parameters.read(ParameterCode.CFG_M15_07).asDuration();
    }

    /** Phân công của nhân viên góp vào phạm vi tại {@code at}. */
    public List<AssignmentView> at(long staffId, Instant at) {
        Duration margin = margin();
        // DATETIME(6): lấy dư một microgiây để không mất đầu biên; covers vẫn kiểm đúng thời điểm.
        return historyInRequest(staffId, at.minus(margin), at.plus(margin).plusNanos(1000)).stream()
                .filter(a -> covers(a, at, margin))
                .toList();
    }

    /** Phân công có khoảng góp giao với {@code [from, to)} (FR-035a). */
    public List<AssignmentView> during(long staffId, Instant from, Instant to) {
        Duration margin = margin();
        return history(staffId, from.minus(margin), to.plus(margin)).stream()
                .filter(a -> {
                    Duration m = a.shiftId() != null ? margin : Duration.ZERO;
                    return a.from().minus(m).isBefore(to)
                            && (a.to() == null || a.to().plus(m).isAfter(from))
                            && (a.scopeEndsAt() == null || a.scopeEndsAt().isAfter(from));
                })
                .toList();
    }

    private record Read(Instant from, Instant to, List<AssignmentView> rows) {}

    private List<AssignmentView> historyInRequest(long staffId, Instant from, Instant to) {
        Map<Long, Read> reads = readsInReadRequest();
        if (reads == null) return history(staffId, from, to);
        Read read = reads.get(staffId);
        if (read == null || from.isBefore(read.from()) || to.isAfter(read.to())) {
            Instant wideFrom = from.minusSeconds(REQUEST_PAD_SECONDS), wideTo = to.plusSeconds(REQUEST_PAD_SECONDS);
            read = new Read(wideFrom, wideTo, history(staffId, wideFrom, wideTo));
            reads.put(staffId, read);
        }
        return read.rows();
    }

    @SuppressWarnings("unchecked")
    private static Map<Long, Read> readsInReadRequest() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes request)
                || !"GET".equals(request.getRequest().getMethod())) return null;
        Object reads = request.getAttribute(READ_IN_REQUEST, RequestAttributes.SCOPE_REQUEST);
        if (reads == null) {
            reads = new HashMap<Long, Read>();
            request.setAttribute(READ_IN_REQUEST, reads, RequestAttributes.SCOPE_REQUEST);
        }
        return (Map<Long, Read>) reads;
    }

    // Không có bean AssignmentApi thì không có phân công nào góp vào phạm vi (mặc định an toàn, như bedOf), không ném
    // lỗi
    private List<AssignmentView> history(long staffId, Instant from, Instant to) {
        AssignmentApi api = assignments.getIfAvailable();
        return api == null ? List.of() : api.history(staffId, from, to);
    }

    /** Phân bổ giường đang mở của người cao tuổi tại {@code at}. */
    public Optional<BedAllocationView> bedOf(long residentId, Instant at) {
        BedAllocationApi api = bedAllocations.getIfAvailable();
        return api == null ? Optional.empty() : api.openAt(residentId, at);
    }

    /**
     * Tầng/khu vực của đối tượng: tầng ghi trên đối tượng, không có thì tầng của phân bổ giường đang mở của người cao tuổi
     * tại {@code at}, người không có giường thì tầng của khu nghỉ bán trú (Q-403); rỗng khi không xác định được.
     */
    public Optional<Long> floorOf(Target target, Instant at) {
        if (target.floorAreaId() != null) {
            return Optional.of(target.floorAreaId());
        }
        return target.residentId() == null
                ? Optional.empty()
                : bedOf(target.residentId(), at)
                        .map(BedAllocationView::floorAreaId)
                        .or(() -> dayCareFloorOf(target.residentId(), at));
    }

    /** Tầng của khu nghỉ bán trú của người cao tuổi không có giường tại {@code at} (Q-403). */
    public Optional<Long> dayCareFloorOf(long residentId, Instant at) {
        BedAllocationApi api = bedAllocations.getIfAvailable();
        return api == null ? Optional.empty() : api.dayCareFloorAt(residentId, at);
    }

    /** Như {@link #floorOf} nhưng dữ liệu nguồn lỗi thì coi như không gắn tầng (chỉ để chọn người nhận báo). */
    public Optional<Long> floorOrEmpty(Target target, Instant at) {
        try {
            return floorOf(target, at);
        } catch (InvalidPermissionDataException e) {
            return Optional.empty();
        }
    }

    static boolean covers(AssignmentView a, Instant at, Duration margin) {
        Duration m = a.shiftId() != null ? margin : Duration.ZERO;
        return !at.isBefore(a.from().minus(m))
                && (a.to() == null || at.isBefore(a.to().plus(m)))
                && (a.scopeEndsAt() == null || at.isBefore(a.scopeEndsAt()));
    }
}
