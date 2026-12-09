package com.eldercare.backend.health;

import com.eldercare.backend.support.EndpointPermissionHttpITBase;
import org.junit.jupiter.api.Test;

/** GET /vital-sign-catalog: nhân viên bếp và người cao tuổi bị từ chối; Quản lý viện không bị từ chối. */
class GetVitalSignCatalogPermissionHttpIT extends EndpointPermissionHttpITBase {

    private static final String PATH = "/api/v1/vital-sign-catalog";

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
