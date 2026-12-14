package com.eldercare.backend.medication.internal.family.service;

import com.eldercare.backend.administration.account.api.spi.BedAllocationApi;
import com.eldercare.backend.medication.internal.family.persistence.FamilyMedicationBatchRepository;
import com.eldercare.backend.medication.internal.handover.persistence.MedicationHandoverRepository;
import com.eldercare.backend.medication.internal.status.service.StoredMedicationPostDeathItem;
import com.eldercare.backend.resident.api.ResidentApi;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

/**
 * Thuốc gia đình gửi, thuốc mang theo còn lại của người đã ở trạng thái cuối (Q-536): người đó không còn giường nên ngoài
 * phạm vi theo phân công; việc hoàn trả, nhận lại giao theo tầng của giường gần nhất.
 */
@Service
public class LeftoverMedications {

    private final FamilyMedicationBatchRepository batches;
    private final MedicationHandoverRepository handovers;
    private final ObjectProvider<ResidentApi> residents;
    private final ObjectProvider<BedAllocationApi> beds;

    public LeftoverMedications(
            FamilyMedicationBatchRepository batches,
            MedicationHandoverRepository handovers,
            ObjectProvider<ResidentApi> residents,
            ObjectProvider<BedAllocationApi> beds) {
        this.batches = batches;
        this.handovers = handovers;
        this.residents = residents;
        this.beds = beds;
    }

    /** Tầng nhận việc; rỗng khi người này chưa ở trạng thái cuối, không còn thuốc hoặc chưa từng có giường. */
    public Optional<Long> formerFloor(long residentId) {
        boolean held = !batches.findByResidentIdAndStatusIn(residentId, StoredMedicationPostDeathItem.HELD_BATCHES)
                        .isEmpty()
                || !handovers
                        .findByResidentIdAndStatusIn(residentId, StoredMedicationPostDeathItem.OPEN_HANDOVERS)
                        .isEmpty();
        ResidentApi resident = residents.getIfAvailable();
        BedAllocationApi bed = beds.getIfAvailable();
        if (!held || resident == null || bed == null || !resident.isFinalStatus(residentId)) {
            return Optional.empty();
        }
        return bed.lastFloorOf(residentId);
    }

    /** Người đã ở trạng thái cuối còn thuốc, chưa xét phạm vi. */
    public List<Long> residentIds() {
        ResidentApi resident = residents.getIfAvailable();
        if (resident == null) {
            return List.of();
        }
        return Stream.concat(
                        batches.residentIdsWithStatusIn(StoredMedicationPostDeathItem.HELD_BATCHES).stream(),
                        handovers.residentIdsWithStatusIn(StoredMedicationPostDeathItem.OPEN_HANDOVERS).stream())
                .distinct()
                .filter(resident::isFinalStatus)
                .sorted()
                .toList();
    }
}
