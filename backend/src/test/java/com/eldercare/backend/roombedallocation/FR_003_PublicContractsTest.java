package com.eldercare.backend.roombedallocation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** T003: đối chiếu số thao tác và transaction với hợp đồng module 003 mục 1.2–1.9. */
class FR_003_PublicContractsTest {
    @Test
    void FR_018_availabilityUsesResidentGenderRatherThanRoomPolicy() throws Exception {
        String name = "com.eldercare.backend.roombedallocation.api.dto.ResidentGender";
        assertThat(getClass().getClassLoader().getResource(name.replace('.', '/') + ".class"))
                .isNotNull();
        Class<?> gender = Class.forName(name);
        assertThat(gender.getEnumConstants()).extracting(Object::toString).containsExactly("MALE", "FEMALE");
        assertThat(Class.forName("com.eldercare.backend.roombedallocation.api.BedStatusApi")
                        .getMethod(
                                "countAvailable",
                                com.eldercare.backend.administration.account.api.dto.ScopeFilter.class,
                                com.eldercare.backend.roombedallocation.api.spi.CareLevelCode.class,
                                gender,
                                com.eldercare.backend.roombedallocation.api.spi.ResidencyType.class,
                                java.time.Instant.class))
                .isNotNull();
    }

    @Test
    void FR_003_allPublicInterfacesExposeTheContractOperations() throws Exception {
        Map<String, Integer> contracts = Map.of(
                "ResidentLocationApi",
                8, // 2026-11-12: hasAllocationStartingBy (004 FR-021); 2026-12-02: floorOn theo lô (đọc gộp báo cáo)
                "LocationHistoryApi",
                4,
                "BedAllocationCommandApi",
                18, // 2026-11-17: checkFirstAllocationReservation, reserveFirstAllocation (mục 1.4a); 2026-12-14:
                // releaseForDayCare (Q-529); 2026-12-19: checkScheduledReservation, reserveScheduledTransfer theo mức
                // mới
                // (assumedLevel, 004 Q-546)
                "DayCareCapacityApi",
                3,
                "LocationStructureApi",
                12, // 2026-11-30: activeFloors, activeRooms (007 FR-047f: người cao tuổi chọn tầng, phòng sau khi bấm
                // SOS); 2026-12-18: roomType, activeRoomTypes (004 Q-548: người thân đề nghị loại phòng)
                "RoomPolicyApi",
                2,
                "BedStatusApi",
                6,
                "BedStatisticsApi",
                4,
                "BedHandoverAlertApi",
                1);
        for (var contract : contracts.entrySet()) {
            String name = "com.eldercare.backend.roombedallocation.api." + contract.getKey();
            assertThat(getClass().getClassLoader().getResource(name.replace('.', '/') + ".class"))
                    .as("Hợp đồng %s", name)
                    .isNotNull();
            Class<?> type = Class.forName(name);
            assertThat(type.isInterface()).isTrue();
            assertThat(type.getDeclaredMethods()).hasSize(contract.getValue());
        }
    }

    @Test
    void FR_029_allAllocationCommandsParticipateInTheCallingTransaction() throws Exception {
        String name = "com.eldercare.backend.roombedallocation.api.BedAllocationCommandApi";
        assertThat(getClass().getClassLoader().getResource(name.replace('.', '/') + ".class"))
                .isNotNull();
        for (var method : Class.forName(name).getDeclaredMethods()) {
            assertThat(method.getAnnotation(Transactional.class))
                    .as(method.getName())
                    .isNotNull();
            assertThat(method.getAnnotation(Transactional.class).propagation()).isEqualTo(Propagation.MANDATORY);
        }
    }
}
