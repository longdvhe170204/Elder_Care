package com.eldercare.backend.admission.internal.application.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.admission.internal.application.persistence.AdmissionApplicationStore;
import com.eldercare.backend.common.file.FilePermissionProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Quyền tải tệp bằng chứng của ý kiến về việc vào ở (Q-475; research H-13 của 001, NFR-08): chủ sở hữu {@code
 * M02.ADMISSION_OPINION_EVIDENCE} là ý kiến; tải được khi người xem có quyền xem lượt đăng ký của người cao tuổi đó (Phụ lục
 * 27, dòng "Tiếp nhận, hợp đồng, đặt cọc"). Ý kiến hoặc lượt không còn thì không tải được.
 */
@Component
class OpinionEvidenceFilePermission implements FilePermissionProvider {

    private static final PermissionKey VIEW = new PermissionKey(Function.ADMISSION_CONTRACT_DEPOSIT, Operation.VIEW);

    private final AdmissionApplicationStore store;
    private final PermissionApi permissions;
    private final ObjectProvider<CurrentUser> currentUser;

    OpinionEvidenceFilePermission(
            AdmissionApplicationStore store, PermissionApi permissions, ObjectProvider<CurrentUser> currentUser) {
        this.store = store;
        this.permissions = permissions;
        this.currentUser = currentUser;
    }

    @Override
    public String ownerType() {
        return AdmissionOpinionService.EVIDENCE_OWNER_TYPE;
    }

    @Override
    public boolean canDownload(long ownerId) {
        return store.findOpinion(ownerId)
                .flatMap(opinion -> store.find(opinion.applicationId()))
                .map(application -> permissions
                        .hasPermission(
                                currentUser.getObject(),
                                VIEW,
                                AdmissionApplicationService.target(application.id(), application.residentId()))
                        .allowed())
                .orElse(false);
    }
}
