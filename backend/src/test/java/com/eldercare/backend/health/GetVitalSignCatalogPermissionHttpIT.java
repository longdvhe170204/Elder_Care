package com.eldercare.backend.health;

import com.eldercare.backend.common.Role;
import com.eldercare.backend.support.EndpointPermissionHttpITBase;
import org.junit.jupiter.api.Test;

/** GET /vital-sign-catalog: nhân viên bếp và người cao tuổi bị từ chối; Quản lý viện không bị từ chối. */
class GetVitalSignCatalogPermissionHttpIT extends EndpointPermissionHttpITBase {

    private static final String PATH = "/api/v1/vital-sign-catalog";

    @Test
    void kitchenStaffIsForbidden() throws Exception {
        assertKitchenStaffForbidden(PATH);
    }

    @Test
    void aResidentIsForbidden() throws Exception {
        assertResidentForbidden(PATH);
    }

    /** Người ghi chỉ số (Phụ lục 27: xem trong phạm vi) phải đọc được danh mục để lập form ghi (007 T018). */
    @Test
    void nursingStaffAreNotForbidden() throws Exception {
        assertStaffNotForbidden(PATH, Role.NURSING_STAFF);
    }

    @Test
    void caregiversAreNotForbidden() throws Exception {
        assertStaffNotForbidden(PATH, Role.CAREGIVER);
    }

    @Test
    void theManagerIsNotForbidden() throws Exception {
        assertManagerNotForbidden(PATH);
    }
}
