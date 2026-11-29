package com.eldercare.backend.admission.internal.change.service;

import com.eldercare.backend.admission.internal.change.domain.ChangeType;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent;
import com.eldercare.backend.admission.internal.change.domain.ResidencyChangeContent.ServiceChange;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * "Thay đổi nhỏ" (FR-043, Q-338; research T-06), hàm thuần: yêu cầu chỉ thuộc loại đổi dịch vụ, mọi dịch vụ đều là bớt dịch
 * vụ thuộc gói của hợp đồng (thêm dịch vụ luôn là thay đổi thường) và ảnh hưởng chi phí bằng 0 ở mọi khoản. Dấu thuộc gói do hệ thống xác định theo hợp đồng
 * hiện hành, không theo dấu người lập gửi (R19, sửa 2026-11-20): dịch vụ thuộc gói khi hợp đồng hiện hành có dòng dịch vụ
 * đó mang dấu thuộc gói; chưa có trong hợp đồng thì không thuộc gói. Tính lại ở mỗi lần đọc và lúc duyệt, không lưu.
 */
public final class IsMinorChange {

    private IsMinorChange() {}

    /**
     * @param costImpact mảng {@code {item, previousUnitPrice, newUnitPrice}} do hệ thống điền lúc lập yêu cầu
     * @param currentContent nội dung phiên bản mới nhất của hợp đồng hiện hành (có {@code services})
     */
    public static boolean test(ResidencyChangeContent change, JsonNode costImpact, JsonNode currentContent) {
        if (!change.changeTypes().equals(Set.of(ChangeType.SERVICE)) || change.changesDeposit()) {
            return false;
        }
        if (change.services().isEmpty()) {
            return false;
        }
        for (ServiceChange line : change.services()) {
            // Sửa 2026-11-27 (Q-338): chỉ bớt dịch vụ thuộc gói; thêm dịch vụ luôn là thay đổi thường
            if (line.action() != ServiceChange.Action.REMOVE || !inPackage(currentContent, line.serviceId())) {
                return false;
            }
        }
        return noCostImpact(costImpact);
    }

    /** Dịch vụ thuộc gói theo hợp đồng hiện hành (R19): có dòng dịch vụ đó mang dấu thuộc gói. */
    static boolean inPackage(JsonNode currentContent, long serviceId) {
        return currentLine(currentContent, serviceId)
                .map(current -> current.path("inPackage").asBoolean(false))
                .orElse(false);
    }

    private static java.util.Optional<JsonNode> currentLine(JsonNode currentContent, long serviceId) {
        for (JsonNode line : currentContent.path("services")) {
            if (line.path("serviceId").asLong() == serviceId) {
                return java.util.Optional.of(line);
            }
        }
        return java.util.Optional.empty();
    }

    private static boolean noCostImpact(JsonNode costImpact) {
        if (costImpact == null || !costImpact.isArray()) {
            return true;
        }
        for (JsonNode item : costImpact) {
            if (item.path("previousUnitPrice")
                            .decimalValue()
                            .compareTo(item.path("newUnitPrice").decimalValue())
                    != 0) {
                return false;
            }
        }
        return true;
    }
}
