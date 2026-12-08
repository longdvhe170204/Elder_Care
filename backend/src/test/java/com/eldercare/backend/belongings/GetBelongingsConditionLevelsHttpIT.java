package com.eldercare.backend.belongings;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** GET /api/v1/belongings/condition-levels: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class GetBelongingsConditionLevelsHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/belongings/condition-levels";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.GET, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.GET, PATH);
    }
}
