package com.eldercare.backend.administration.account.internal.permission.domain;

import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;

/** Danh sách đóng các thao tác quản lý được phép ủy quyền. */
public enum Delegation {
    CARE_CREATE(Function.CARE_TASK_CATALOG, Operation.CREATE),
    CARE_UPDATE(Function.CARE_TASK_CATALOG, Operation.UPDATE),
    ACTIVITY_MANAGE(Function.ACTIVITY_CATALOG, Operation.CREATE);

    private final PermissionKey key;

    Delegation(Function function, Operation operation) {
        key = new PermissionKey(function, operation);
    }

    public PermissionKey key() {
        return key;
    }

    public static boolean supports(PermissionKey key) {
        for (Delegation item : values()) {
            if (item.key.equals(key)) return true;
        }
        return false;
    }
}
