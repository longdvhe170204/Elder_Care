package com.eldercare.backend.care;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.shared.api.dto.CatalogItem;
import com.eldercare.backend.admission.api.ContractReadApi;
import com.eldercare.backend.admission.api.dto.ContractContentView;
import com.eldercare.backend.care.api.spi.TaskSourcePort.SourceType;
import com.eldercare.backend.care.api.spi.TaskSourcePort.SourceView;
import com.eldercare.backend.care.internal.catalog.domain.CareCatalogKinds;
import com.eldercare.backend.care.internal.catalog.domain.TaskTypeAttributes;
import com.eldercare.backend.care.internal.catalog.persistence.CareCatalogStore;
import com.eldercare.backend.care.internal.task.service.CareSupplementTaskSource;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.data.CatalogStatus;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * Q-508: người cao tuổi có dịch vụ phụ phí chăm sóc (cho ăn qua sonde) trong hợp đồng có căn cứ việc ở mỗi giờ làm của
 * loại công việc gắn dịch vụ; không có dịch vụ thì không có căn cứ.
 */
class Q_508_CareSupplementTaskSourceTest {
    private static final long SONDE_SERVICE = 9331, SONDE_TYPE = 70, OTHER_TYPE = 71;
    private static final long WITH_SONDE = 1, WITHOUT = 2;
    private static final LocalDate DAY = LocalDate.of(2026, 12, 10);

    private final CareCatalogStore catalogs = mock(CareCatalogStore.class);
    private final ContractReadApi contracts = mock(ContractReadApi.class);
    private final CareSupplementTaskSource source = new CareSupplementTaskSource(catalogs, contracts);

    @BeforeEach
    void setUp() {
        when(catalogs.list(CareCatalogKinds.TASK_TYPES))
                .thenReturn(List.of(
                        type(SONDE_TYPE, "Cho ăn qua sonde", SONDE_SERVICE, List.of("17:00", "06:00", "11:00")),
                        // Loại có dịch vụ nhưng không có giờ làm: không phải việc của phụ phí
                        type(OTHER_TYPE, "Tập phục hồi chức năng", 9320L, List.of())));
        when(contracts.contentAtDate(anyLong(), eq(DAY))).thenReturn(Optional.empty());
        when(contracts.contentAtDate(WITH_SONDE, DAY)).thenReturn(Optional.of(contract(9301, SONDE_SERVICE)));
        when(contracts.contentAtDate(WITHOUT, DAY)).thenReturn(Optional.of(contract(9301)));
    }

    @Test
    void residentWithSondeServiceHasTaskAtEachServiceTimeInRange() {
        var views = source.sources(WITH_SONDE, at("05:00"), at("13:00"));

        assertThat(views)
                .containsExactly(
                        new SourceView(SourceType.CARE_SUPPLEMENT, SONDE_TYPE, at("06:00"), "Cho ăn qua sonde"),
                        new SourceView(SourceType.CARE_SUPPLEMENT, SONDE_TYPE, at("11:00"), "Cho ăn qua sonde"));
    }

    @Test
    void residentWithoutServiceHasNoTask() {
        assertThat(source.sources(WITHOUT, at("00:00"), at("23:59"))).isEmpty();
    }

    @Test
    void validateChecksContractServiceAndTime() {
        var ok = source.validate(SourceType.CARE_SUPPLEMENT, SONDE_TYPE, WITH_SONDE, at("17:00"));
        assertThat(ok.valid() && ok.residentMatches() && ok.timeMatches()).isTrue();

        assertThat(source.validate(SourceType.CARE_SUPPLEMENT, SONDE_TYPE, WITHOUT, at("17:00"))
                        .residentMatches())
                .isFalse();
        assertThat(source.validate(SourceType.CARE_SUPPLEMENT, SONDE_TYPE, WITH_SONDE, at("18:00"))
                        .timeMatches())
                .isFalse();
        assertThat(source.validate(SourceType.CARE_SUPPLEMENT, OTHER_TYPE, WITH_SONDE, at("17:00"))
                        .valid())
                .isFalse();
    }

    private static Instant at(String time) {
        return DAY.atTime(LocalTime.parse(time)).atZone(BusinessTime.ZONE).toInstant();
    }

    private static ContractContentView contract(long... serviceIds) {
        var mapper = JsonMapper.builder().build();
        var content = mapper.createObjectNode();
        var services = content.putArray("services");
        for (long id : serviceIds) services.addObject().put("serviceId", id);
        return new ContractContentView(1, 1, DAY, null, content, Map.of());
    }

    private static CatalogItem<TaskTypeAttributes> type(long id, String name, Long serviceId, List<String> times) {
        var attributes = new TaskTypeAttributes(
                "OTHER",
                true,
                "PERFORMED",
                Role.NURSING_STAFF,
                "MANDATORY",
                null,
                null,
                false,
                serviceId,
                null,
                null,
                Set.of(),
                20,
                times,
                null);
        return new CatalogItem<>(id, null, name, null, 0, CatalogStatus.ACTIVE, attributes, null, null, 0);
    }
}
