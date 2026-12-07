package com.eldercare.backend.belongings;

import com.eldercare.backend.support.EndpointPermissionHttpITBase;
import org.junit.jupiter.api.Test;

/** GET /belongings/storage-locations: nhân viên bếp và người cao tuổi bị từ chối; Quản lý viện không bị từ chối. */
class GetBelongingsStorageLocationsPermissionHttpIT extends EndpointPermissionHttpITBase {

    private static final String PATH = "/api/v1/belongings/storage-locations";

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
