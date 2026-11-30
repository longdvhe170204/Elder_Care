package com.eldercare.backend.admission.internal.change.service;

import com.eldercare.backend.common.file.FilePermissionProvider;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Quyền tải tệp bằng chứng của ý kiến người cao tuổi về yêu cầu điều chỉnh hợp đồng (Q-475, 004 FR-043h; research H-13 của
 * 001): chủ sở hữu {@link ResidencyChangeService#OPINION_EVIDENCE_OWNER_TYPE} là ý kiến; tải được khi người xem xem được ý
 * kiến của yêu cầu đó. Ý kiến không còn thì không tải được.
 */
@Component
class ResidencyChangeOpinionFilePermission implements FilePermissionProvider {

    private final ResidencyChangeService changes;

    ResidencyChangeOpinionFilePermission(@Lazy ResidencyChangeService changes) {
        this.changes = changes;
    }

    @Override
    public String ownerType() {
        return ResidencyChangeService.OPINION_EVIDENCE_OWNER_TYPE;
    }

    @Override
    public boolean canDownload(long ownerId) {
        return changes.mayViewOpinion(ownerId);
    }
}
