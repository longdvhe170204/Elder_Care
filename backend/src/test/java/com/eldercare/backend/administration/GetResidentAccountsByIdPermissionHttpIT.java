package com.eldercare.backend.administration;

import com.eldercare.backend.support.EndpointPermissionHttpITBase;
import org.junit.jupiter.api.Test;

/** GET /resident-accounts/{id}: nhân viên bếp và người cao tuổi bị từ chối; Quản lý viện không bị từ chối. */
class GetResidentAccountsByIdPermissionHttpIT extends EndpointPermissionHttpITBase {

    private static final String PATH = "/api/v1/resident-accounts/999999999";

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
