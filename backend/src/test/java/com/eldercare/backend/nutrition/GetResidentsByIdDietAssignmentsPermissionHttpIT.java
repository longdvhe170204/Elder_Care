package com.eldercare.backend.nutrition;

import com.eldercare.backend.support.EndpointPermissionHttpITBase;
import org.junit.jupiter.api.Test;

/** GET /residents/{id}/diet-assignments: nhân viên bếp và người cao tuổi bị từ chối; Quản lý viện không bị từ chối. */
class GetResidentsByIdDietAssignmentsPermissionHttpIT extends EndpointPermissionHttpITBase {

    private static final String PATH = "/api/v1/residents/999999999/diet-assignments";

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
