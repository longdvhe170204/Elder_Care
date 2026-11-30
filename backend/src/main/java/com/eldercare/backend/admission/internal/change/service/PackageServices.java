package com.eldercare.backend.admission.internal.change.service;

import tools.jackson.databind.JsonNode;

/**
 * Dịch vụ thuộc gói của hợp đồng hiện hành (R19, sửa 2026-11-20): dòng dịch vụ trong hợp đồng mang dấu thuộc gói, dịch vụ
 * chưa có trong hợp đồng thì không thuộc gói. Dùng để tính ảnh hưởng chi phí (dịch vụ thuộc gói không tính tiền riêng) và
 * dựng phụ lục. Không còn khái niệm "thay đổi nhỏ" (Q-492).
 */
public final class PackageServices {

    private PackageServices() {}

    static boolean inPackage(JsonNode currentContent, long serviceId) {
        for (JsonNode line : currentContent.path("services")) {
            if (line.path("serviceId").asLong() == serviceId) {
                return line.path("inPackage").asBoolean(false);
            }
        }
        return false;
    }
}
