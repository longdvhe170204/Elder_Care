package com.eldercare.backend.belongings;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** POST /api/v1/belongings/handovers/{}/link-incident: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class PostBelongingsHandoversByIdLinkIncidentHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/belongings/handovers/999999999/link-incident";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.POST, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.POST, PATH);
    }
}
