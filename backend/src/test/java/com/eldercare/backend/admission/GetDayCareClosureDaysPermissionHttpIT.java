package com.eldercare.backend.admission;

import com.eldercare.backend.support.EndpointPermissionHttpITBase;
import org.junit.jupiter.api.Test;

/** GET /day-care-closure-days: nhân viên bếp và người cao tuổi bị từ chối; Quản lý viện không bị từ chối. */
class GetDayCareClosureDaysPermissionHttpIT extends EndpointPermissionHttpITBase {

    private static final String PATH = "/api/v1/day-care-closure-days";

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
