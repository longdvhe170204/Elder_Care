package com.eldercare.backend.care.internal.task.service;

import com.eldercare.backend.administration.shared.api.dto.CatalogItem;
import com.eldercare.backend.admission.api.ContractReadApi;
import com.eldercare.backend.care.api.spi.TaskSourcePort;
import com.eldercare.backend.care.internal.catalog.domain.CareCatalogKinds;
import com.eldercare.backend.care.internal.catalog.domain.TaskTypeAttributes;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.common.data.CatalogStatus;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Q-508 (2026-12-10): loại công việc gắn dịch vụ phụ phí chăm sóc (cho ăn qua sonde, thay băng, oxy…) và có giờ làm hằng
 * ngày là việc của mọi người cao tuổi có dịch vụ đó trong nội dung hợp đồng vào ngày đó, kể cả người đã có kế hoạch chăm
 * sóc. Căn cứ {@code CARE_SUPPLEMENT} là mã loại công việc. Chỉ trả căn cứ; công việc do Trưởng tầng lập khi gửi việc
 * của ca (Q-306, Q-478).
 */
@Component
public class CareSupplementTaskSource implements TaskSourcePort {
    private final CareCatalogStore catalogs;
    private final ContractReadApi contracts;

    public CareSupplementTaskSource(CareCatalogStore catalogs, ContractReadApi contracts) {
        this.catalogs = catalogs;
        this.contracts = contracts;
    }

    @Override
    public Set<SourceType> managedTypes() {
        return EnumSet.of(SourceType.CARE_SUPPLEMENT);
    }

    @Override
    public SourceValidation validate(SourceType type, long sourceId, long residentId, Instant plannedAt) {
        if (type != SourceType.CARE_SUPPLEMENT) return new SourceValidation(false, false, false, false);
        var date = LocalDate.ofInstant(plannedAt, BusinessTime.ZONE);
        var row = types().stream().filter(t -> t.id() == sourceId).findFirst();
        if (row.isEmpty()) return new SourceValidation(false, true, false, false);
        var attributes = row.get().attributes();
        return new SourceValidation(
                true,
                services(residentId, date).contains(attributes.serviceId()),
                attributes.serviceTimes().stream().anyMatch(t -> at(date, t).equals(plannedAt)),
                false);
    }

    @Override
    public List<SourceView> sources(long residentId, Instant from, Instant to) {
        var out = new ArrayList<SourceView>();
        var types = types();
        if (types.isEmpty()) return out;
        var last = LocalDate.ofInstant(to, BusinessTime.ZONE);
        for (var date = LocalDate.ofInstant(from, BusinessTime.ZONE); !date.isAfter(last); date = date.plusDays(1)) {
            var services = services(residentId, date);
            if (services.isEmpty()) continue;
            for (var type : types) {
                if (!services.contains(type.attributes().serviceId())) continue;
                for (var time : type.attributes().serviceTimes()) {
                    var at = at(date, time);
                    if (!at.isBefore(from) && at.isBefore(to))
                        out.add(new SourceView(SourceType.CARE_SUPPLEMENT, type.id(), at, type.name()));
                }
            }
        }
        return out;
    }

    /** Loại công việc hiệu lực có dịch vụ và giờ làm hằng ngày. */
    private List<CatalogItem<TaskTypeAttributes>> types() {
        return catalogs.list(CareCatalogKinds.TASK_TYPES).stream()
                .filter(t -> t.status() == CatalogStatus.ACTIVE
                        && t.attributes().serviceId() != null
                        && !t.attributes().serviceTimes().isEmpty())
                .toList();
    }

    /** Mã dịch vụ trong nội dung hợp đồng có hiệu lực của người cao tuổi vào ngày đó. */
    private Set<Long> services(long residentId, LocalDate date) {
        var ids = new HashSet<Long>();
        contracts.contentAtDate(residentId, date).ifPresent(c -> {
            for (var line : c.content().path("services"))
                ids.add(line.path("serviceId").asLong());
        });
        return ids;
    }

    private static Instant at(LocalDate date, String time) {
        return date.atTime(LocalTime.parse(time)).atZone(BusinessTime.ZONE).toInstant();
    }
}
