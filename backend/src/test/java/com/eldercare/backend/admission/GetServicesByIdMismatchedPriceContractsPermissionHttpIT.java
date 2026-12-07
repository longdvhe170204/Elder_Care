package com.eldercare.backend.admission;

import com.eldercare.backend.support.EndpointPermissionHttpITBase;
import org.junit.jupiter.api.Test;

/** GET /services/{id}/mismatched-price-contracts: nhân viên bếp và người cao tuổi bị từ chối; Quản lý viện không bị từ chối. */
class GetServicesByIdMismatchedPriceContractsPermissionHttpIT extends EndpointPermissionHttpITBase {

    private static final String PATH = "/api/v1/services/999999999/mismatched-price-contracts";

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
