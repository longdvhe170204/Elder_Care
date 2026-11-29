package com.eldercare.backend.billing.internal.procurement.domain;

/**
 * Mục của bảng Hàng được phép mua gấp của một bộ phận (019 FR-008e, BR-M11-24, Q-469): tên, loại (không có tài sản),
 * hạn mức mỗi lần mua (đồng), trạng thái Hiệu lực hoặc Ngừng hiệu lực. Bảng do Quản lý viện lập.
 */
public record UrgentItem(
        long id, long departmentId, String name, Type type, long maxAmount, String note, Status status, int version) {
    public enum Type {
        INGREDIENT,
        SERVICE,
        OTHER
    }

    public enum Status {
        ACTIVE,
        INACTIVE
    }

    public boolean active() {
        return status == Status.ACTIVE;
    }
}
