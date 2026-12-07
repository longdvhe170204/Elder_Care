package com.eldercare.backend.staffing;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** GET /api/v1/shifts/{}/staffing-ratios: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class GetShiftsByIdStaffingRatiosHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/shifts/999999999/staffing-ratios";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.GET, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.GET, PATH);
    }
}
