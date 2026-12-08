package com.eldercare.backend.roombedallocation;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** POST /api/v1/bed-allocations/{}/confirm-isolated-stay: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class PostBedAllocationsByIdConfirmIsolatedStayHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/bed-allocations/999999999/confirm-isolated-stay";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.POST, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.POST, PATH);
    }
}
