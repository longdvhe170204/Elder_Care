package com.eldercare.backend.staffing;

import com.eldercare.backend.support.EndpointPermissionHttpITBase;
import org.junit.jupiter.api.Test;

/** GET /shift-schedules/{id}/publication-preview: nhân viên bếp và người cao tuổi bị từ chối; Quản lý viện không bị từ chối. */
class GetShiftSchedulesByIdPublicationPreviewPermissionHttpIT extends EndpointPermissionHttpITBase {

    private static final String PATH = "/api/v1/shift-schedules/999999999/publication-preview";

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
