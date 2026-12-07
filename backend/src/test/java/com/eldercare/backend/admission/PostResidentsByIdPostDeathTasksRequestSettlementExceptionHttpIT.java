package com.eldercare.backend.admission;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** POST /api/v1/residents/{}/post-death-tasks/request-settlement-exception: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class PostResidentsByIdPostDeathTasksRequestSettlementExceptionHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/residents/999999999/post-death-tasks/request-settlement-exception";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.POST, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.POST, PATH);
    }
}
