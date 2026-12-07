package com.eldercare.backend.staffing;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** GET /api/v1/shift-schedules/{}/publication-preview: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class GetShiftSchedulesByIdPublicationPreviewHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/shift-schedules/999999999/publication-preview";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.GET, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.GET, PATH);
    }
}
