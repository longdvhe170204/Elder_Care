package com.eldercare.backend.belongings;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** GET /api/v1/staff/{}/held-belongings: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class GetStaffByIdHeldBelongingsHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/staff/999999999/held-belongings";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.GET, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.GET, PATH);
    }
}
