package com.eldercare.backend.admission;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** POST /api/v1/waiting-list-entries/{}/confirm-still-needed: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class PostWaitingListEntriesByIdConfirmStillNeededHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/waiting-list-entries/999999999/confirm-still-needed";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.POST, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.POST, PATH);
    }
}
