package com.eldercare.backend.roombedallocation;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** POST /api/v1/bed-transfer-reasons: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class PostBedTransferReasonsHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/bed-transfer-reasons";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.POST, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.POST, PATH);
    }
}
