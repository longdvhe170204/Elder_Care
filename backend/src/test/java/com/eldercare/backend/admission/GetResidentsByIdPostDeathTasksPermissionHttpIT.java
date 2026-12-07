package com.eldercare.backend.admission;

import com.eldercare.backend.support.EndpointPermissionHttpITBase;
import org.junit.jupiter.api.Test;

/** GET /residents/{id}/post-death-tasks: nhân viên bếp và người cao tuổi bị từ chối; Quản lý viện không bị từ chối. */
class GetResidentsByIdPostDeathTasksPermissionHttpIT extends EndpointPermissionHttpITBase {

    private static final String PATH = "/api/v1/residents/999999999/post-death-tasks";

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
