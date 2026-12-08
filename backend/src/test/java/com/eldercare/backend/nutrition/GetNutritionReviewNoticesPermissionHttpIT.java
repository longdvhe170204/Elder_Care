package com.eldercare.backend.nutrition;

import com.eldercare.backend.support.EndpointPermissionHttpITBase;
import org.junit.jupiter.api.Test;

/** GET /nutrition/review-notices: nhân viên bếp và người cao tuổi bị từ chối; Quản lý viện không bị từ chối. */
class GetNutritionReviewNoticesPermissionHttpIT extends EndpointPermissionHttpITBase {

    private static final String PATH = "/api/v1/nutrition/review-notices";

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
