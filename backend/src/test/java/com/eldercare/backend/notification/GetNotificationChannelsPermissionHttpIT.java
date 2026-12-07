package com.eldercare.backend.notification;

import com.eldercare.backend.support.EndpointPermissionHttpITBase;
import org.junit.jupiter.api.Test;

/** GET /notification-channels: nhân viên bếp và người cao tuổi bị từ chối; Quản lý viện không bị từ chối. */
class GetNotificationChannelsPermissionHttpIT extends EndpointPermissionHttpITBase {

    private static final String PATH = "/api/v1/notification-channels";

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
