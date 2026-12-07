package com.eldercare.backend.family;

import com.eldercare.backend.support.EndpointPermissionHttpITBase;
import org.junit.jupiter.api.Test;

/** GET /pickup-exceptions: nhân viên bếp và người cao tuổi bị từ chối; Quản lý viện không bị từ chối. */
class GetPickupExceptionsPermissionHttpIT extends EndpointPermissionHttpITBase {

    private static final String PATH = "/api/v1/pickup-exceptions";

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
