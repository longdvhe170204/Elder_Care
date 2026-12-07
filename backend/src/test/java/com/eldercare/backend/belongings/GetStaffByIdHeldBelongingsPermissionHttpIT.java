package com.eldercare.backend.belongings;

import com.eldercare.backend.support.EndpointPermissionHttpITBase;
import org.junit.jupiter.api.Test;

/** GET /staff/{id}/held-belongings: nhân viên bếp và người cao tuổi bị từ chối; Quản lý viện không bị từ chối. */
class GetStaffByIdHeldBelongingsPermissionHttpIT extends EndpointPermissionHttpITBase {

    private static final String PATH = "/api/v1/staff/999999999/held-belongings";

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
