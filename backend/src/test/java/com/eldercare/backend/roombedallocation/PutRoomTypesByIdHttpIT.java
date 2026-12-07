package com.eldercare.backend.roombedallocation;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** PUT /api/v1/room-types/{}: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class PutRoomTypesByIdHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/room-types/999999999";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.PUT, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.PUT, PATH);
    }
}
