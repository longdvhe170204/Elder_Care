package com.eldercare.backend.admission.internal.residencyday.service;

import com.eldercare.backend.administration.account.api.dto.ScopeFilter;
import com.eldercare.backend.admission.api.ResidencyStatisticsApi;
import com.eldercare.backend.admission.api.dto.ContractStatus;
import com.eldercare.backend.admission.api.dto.ResidenceTypeAtDateView;
import com.eldercare.backend.admission.api.dto.ResidenceTypeChangeView;
import com.eldercare.backend.admission.api.dto.WaitingEntryView;
import com.eldercare.backend.admission.internal.contract.domain.Contract;
import com.eldercare.backend.admission.internal.contract.domain.ContractVersion;
import com.eldercare.backend.admission.internal.contract.persistence.ContractStore;
import com.eldercare.backend.admission.internal.waitinglist.persistence.WaitingListStore;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Số liệu cho báo cáo 016 (tên logic {@code LuuTruThongKeApi}; research O-10): loại lưu trú tại ngày theo hợp đồng và hồ sơ
 * chờ trong khoảng. Chỉ đọc. M02 không giữ tầng, phòng của người cao tuổi nên phạm vi không phải toàn viện chỉ lọc theo
 * {@code residentIds}; người gọi cần đổi tầng, phòng thành danh sách người trước.
 */
@Service
class ResidencyStatisticsService implements ResidencyStatisticsApi {

    private static final Set<ContractStatus> SIGNED =
            Set.of(ContractStatus.ACTIVE, ContractStatus.ENDED, ContractStatus.TERMINATED);

    private final ContractStore contracts;
    private final WaitingListStore waitingList;

    ResidencyStatisticsService(ContractStore contracts, WaitingListStore waitingList) {
        this.contracts = contracts;
        this.waitingList = waitingList;
    }

    /**
     * Hợp đồng đã ký có khoảng chứa ngày (Hiệu lực kể cả quá hạn, hoặc Kết thúc, Chấm dứt tới ngày kết thúc); người chưa có hợp
     * đồng như vậy không có dòng (Q-482 bỏ Chờ ký).
     */
    @Override
    @Transactional(readOnly = true)
    public Stream<ResidenceTypeAtDateView> residenceTypeAtDate(ScopeFilter scope, LocalDate date) {
        Map<Long, List<Contract>> byResident = contracts.list(null, SIGNED, null).stream()
                .filter(c -> scope.facilityWide() || scope.residentIds().contains(c.residentId()))
                .collect(Collectors.groupingBy(Contract::residentId));
        Map<Long, Contract> covering = new TreeMap<>();
        byResident.forEach((resident, all) -> covering(all, date).ifPresent(c -> covering.put(resident, c)));
        // Phiên bản của mọi hợp đồng đọc một lần (đo 2026-12-02: mỗi hợp đồng một câu)
        Map<Long, ContractVersion> versions = contracts.versionsAt(
                covering.values().stream().map(Contract::id).toList(), date);
        return covering.entrySet().stream().map(e -> {
            Contract contract = e.getValue();
            ResidenceType type = Optional.ofNullable(versions.get(contract.id()))
                    .map(ContractVersion::content)
                    .map(content ->
                            ResidenceType.valueOf(content.get("residenceType").asString()))
                    .orElse(contract.content().residenceType());
            return new ResidenceTypeAtDateView(e.getKey(), type, contract.status());
        });
    }

    private Optional<Contract> covering(List<Contract> all, LocalDate date) {
        return all.stream()
                .filter(c -> SIGNED.contains(c.status()))
                .filter(c -> !c.content().startDate().isAfter(date))
                .filter(c -> c.status() == ContractStatus.ACTIVE || !date.isAfter(lastDay(c)))
                .max(Comparator.comparing((Contract c) -> c.content().startDate())
                        .thenComparing(Contract::id));
    }

    /** Phiên bản nội dung của hợp đồng đã ký có loại lưu trú khác phiên bản liền trước (theo số thứ tự). */
    @Override
    @Transactional(readOnly = true)
    public Stream<ResidenceTypeChangeView> residenceTypeChanges(ScopeFilter scope, LocalDate from, LocalDate to) {
        return contracts.residenceTypeChanges(from, to).stream()
                .filter(c -> scope.facilityWide() || scope.residentIds().contains(c.residentId()));
    }

    private LocalDate lastDay(Contract contract) {
        return contracts
                .terminatedOn(contract.id())
                .or(() -> Optional.ofNullable(contract.currentEndDate()))
                .orElse(LocalDate.MAX);
    }

    /** Hồ sơ chờ có ngày đăng ký trong khoảng; {@code leftOn} là ngày hồ sơ tới trạng thái cuối, hồ sơ còn chờ thì trống. */
    @Override
    @Transactional(readOnly = true)
    public Stream<WaitingEntryView> waitingList(LocalDate from, LocalDate to) {
        Map<Long, Instant> left = waitingList.leftAt();
        return waitingList.list(null).stream()
                .filter(e -> !e.applicationDate().isBefore(from)
                        && !e.applicationDate().isAfter(to))
                .map(e -> new WaitingEntryView(
                        e.id(),
                        e.status().name(),
                        e.residenceType(),
                        e.careLevel(),
                        e.applicationDate(),
                        left.containsKey(e.id()) ? LocalDate.ofInstant(left.get(e.id()), BusinessTime.ZONE) : null));
    }
}
