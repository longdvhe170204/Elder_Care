package com.eldercare.backend.nutrition;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** POST /api/v1/daily-meals/{}/extra-portions: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class PostDailyMealsByIdExtraPortionsHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/daily-meals/999999999/extra-portions";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.POST, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.POST, PATH);
    }
}
