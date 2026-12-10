package com.eldercare.backend.medication.internal.prescription.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.common.file.FilePermissionProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Q-520: ảnh hoặc PDF đơn thuốc của nơi kê bên ngoài, tải lên khi Nhập đơn thuốc mới. Chủ sở hữu là y lệnh đầu tiên của
 * đơn (các y lệnh khác của đơn ghi cùng mã tệp); tải được khi người xem có quyền xem đơn thuốc của người cao tuổi đó.
 */
@Component
class PrescriptionDocumentFilePermission implements FilePermissionProvider {

    static final String OWNER_TYPE = PrescriptionService.DOCUMENT_OWNER_TYPE;

    private static final PermissionKey VIEW = new PermissionKey(Function.PRESCRIPTION, Operation.VIEW);

    private final PrescriptionService prescriptions;
    private final PermissionApi permissions;
    private final ObjectProvider<CurrentUser> currentUser;

    PrescriptionDocumentFilePermission(
            PrescriptionService prescriptions, PermissionApi permissions, ObjectProvider<CurrentUser> currentUser) {
        this.prescriptions = prescriptions;
        this.permissions = permissions;
        this.currentUser = currentUser;
    }

    @Override
    public String ownerType() {
        return OWNER_TYPE;
    }

    @Override
    public boolean canDownload(long ownerId) {
        return permissions
                .hasPermission(currentUser.getObject(), VIEW, prescriptions.targetOf(ownerId))
                .allowed();
    }
}
