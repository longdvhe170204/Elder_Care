package com.eldercare.backend.billing;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** GET /api/v1/costs/post-finalization-changes: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class GetCostsPostFinalizationChangesHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/costs/post-finalization-changes";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.GET, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.GET, PATH);
    }
}
