package com.eldercare.backend.care;

import com.eldercare.backend.support.EndpointPermissionHttpITBase;
import org.junit.jupiter.api.Test;

/** GET /non-performance-reason-types: nhân viên bếp và người cao tuổi bị từ chối; Quản lý viện không bị từ chối. */
class GetNonPerformanceReasonTypesPermissionHttpIT extends EndpointPermissionHttpITBase {

    private static final String PATH = "/api/v1/non-performance-reason-types";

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
