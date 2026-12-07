package com.eldercare.backend.administration;

import com.eldercare.backend.support.EndpointGuardHttpITBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** POST /api/v1/approval-requests/{}/edit-content: không có phiên đăng nhập bị từ chối; người đăng nhập không gây lỗi máy chủ. */
class PostApprovalRequestsByIdEditContentHttpIT extends EndpointGuardHttpITBase {

    private static final String PATH = "/api/v1/approval-requests/999999999/edit-content";

    @Test
    void withoutASessionTheCallIsUnauthorized() throws Exception {
        assertUnauthorizedWithoutSession(HttpMethod.POST, PATH);
    }

    @Test
    void anUnknownResourceNeverCausesAServerError() throws Exception {
        assertNoServerError(HttpMethod.POST, PATH);
    }
}
