package com.eldercare.backend.roombedallocation;

import com.eldercare.backend.support.EndpointPermissionHttpITBase;
import org.junit.jupiter.api.Test;

/** GET /rooms/{id}/isolation-history: nhân viên bếp và người cao tuổi bị từ chối; Quản lý viện không bị từ chối. */
class GetRoomsByIdIsolationHistoryPermissionHttpIT extends EndpointPermissionHttpITBase {

    private static final String PATH = "/api/v1/rooms/999999999/isolation-history";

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
