package com.eldercare.backend.medication;

import com.eldercare.backend.support.EndpointPermissionHttpITBase;
import org.junit.jupiter.api.Test;

/** GET /medication-reconciliations/{id}: nhân viên bếp và người cao tuổi bị từ chối; Quản lý viện không bị từ chối. */
class GetMedicationReconciliationsByIdPermissionHttpIT extends EndpointPermissionHttpITBase {

    private static final String PATH = "/api/v1/medication-reconciliations/999999999";

    @Test
    void kitchenStaffIsForbidden() throws Exception {
        assertKitchenStaffForbidden(PATH);
    }

    @Test
    void aResidentIsForbidden() throws Exception {
        assertResidentForbidden(PATH);
    }

    @Test
    void theManagerIsNotForbidden() throws Exception {
        assertManagerNotForbidden(PATH);
    }
}
