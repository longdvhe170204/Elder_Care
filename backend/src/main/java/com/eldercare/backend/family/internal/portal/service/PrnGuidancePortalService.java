package com.eldercare.backend.family.internal.portal.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.family.api.FamilyRightsApi;
import com.eldercare.backend.medication.api.PrnGuidanceApi;
import com.eldercare.backend.medication.api.dto.PrnGuidanceView;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

/**
 * Cổng người thân: hướng dẫn dùng thuốc khi cần viện ghi theo lời gia đình (006 Q-512). Chỉ người đại diện hiện tại xem
 * và cho ý kiến (xác nhận hoặc báo sai); người thân khác 403.
 */
@Service
public class PrnGuidancePortalService {

    private final ObjectProvider<CurrentUser> users;
    private final FamilyRightsApi rights;
    private final ObjectProvider<PrnGuidanceApi> guidance;
    private final BusinessTime time;

    public PrnGuidancePortalService(
            ObjectProvider<CurrentUser> users,
            FamilyRightsApi rights,
            ObjectProvider<PrnGuidanceApi> guidance,
            BusinessTime time) {
        this.users = users;
        this.rights = rights;
        this.guidance = guidance;
        this.time = time;
    }

    public List<PrnGuidanceView> list(long residentId) {
        representative(residentId);
        PrnGuidanceApi api = guidance.getIfAvailable();
        return api == null ? List.of() : api.guidance(residentId);
    }

    public void decide(long residentId, long prescriptionId, boolean agree, String note) {
        long self = representative(residentId);
        PrnGuidanceApi api = guidance.getIfAvailable();
        if (api != null) {
            api.decide(residentId, prescriptionId, self, agree, note);
        }
    }

    private long representative(long residentId) {
        CurrentUser user = users.getObject();
        if (user.type() != AccountType.FAMILY_MEMBER || user.familyMemberId().isEmpty()) {
            throw new PermissionDeniedException("Chỉ tài khoản người thân dùng cổng");
        }
        long self = user.familyMemberId().get();
        if (!rights.isRepresentative(self, residentId, time.now())) {
            throw new PermissionDeniedException("Chỉ người đại diện hiện tại xác nhận hướng dẫn dùng thuốc (Q-512)");
        }
        return self;
    }
}
