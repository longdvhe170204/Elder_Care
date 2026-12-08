package com.eldercare.backend.family;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** GET /api/v1/resident-channel/daily-care-schedule: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class GetResidentChannelDailyCareScheduleHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/resident-channel/daily-care-schedule";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.GET, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.GET, PATH);
    }
}
