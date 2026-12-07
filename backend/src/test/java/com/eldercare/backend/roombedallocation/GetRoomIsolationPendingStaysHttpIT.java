package com.eldercare.backend.roombedallocation;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** GET /api/v1/room-isolation/pending-stays: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class GetRoomIsolationPendingStaysHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/room-isolation/pending-stays";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.GET, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.GET, PATH);
    }
}
