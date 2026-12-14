package com.eldercare.backend.admission.web.response;

import com.eldercare.backend.admission.internal.change.service.RepresentativeChangeConfirmationService.PortalView;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import tools.jackson.databind.JsonNode;

/**
 * Đề nghị xác nhận thay đổi lưu trú đang chờ người đại diện (FR-043c; api-004 schema {@code ResidencyChangeConfirmation}):
 * nội dung thay đổi, giá trị trước, ảnh hưởng chi phí và ngày hiệu lực mong muốn.
 */
@Schema(name = "ResidencyChangeConfirmation")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ResidencyChangeConfirmationBody(
        long id,
        long approvalRequestId,
        long residentId,
        String status,
        Instant sentAt,
        List<String> changeTypes,
        JsonNode previousValue,
        JsonNode newValue,
        List<ResidencyChangeRequestBody.CostImpactItem> costImpact,
        LocalDate requestedEffectiveDate,
        String reason,
        Map<String, String> serviceNames) {

    /** Không kèm tên dịch vụ. */
    public static ResidencyChangeConfirmationBody of(PortalView view) {
        return of(view, Map.of());
    }

    /**
     * {@code serviceNames}: tên dịch vụ theo mã cho mọi dịch vụ trong nội dung và ảnh hưởng chi phí, để người đại diện đọc
     * được dịch vụ nào thay vì mã (kiểm thử BF-08 2026-12-14).
     */
    public static ResidencyChangeConfirmationBody of(PortalView view, Map<String, String> serviceNames) {
        List<String> types = new java.util.ArrayList<>();
        if (view.changeTypes() != null) {
            view.changeTypes().forEach(t -> types.add(t.asString()));
        }
        return new ResidencyChangeConfirmationBody(
                view.id(),
                view.approvalRequestId(),
                view.residentId(),
                view.status(),
                view.sentAt(),
                types,
                view.previousValue(),
                view.newValue(),
                ResidencyChangeRequestBody.CostImpactItem.of(view.costImpact()),
                view.requestedEffectiveDate(),
                view.reason(),
                serviceNames.isEmpty() ? null : serviceNames);
    }

    /** Mã dịch vụ trong {@code previousValue}, {@code newValue} ({@code services[].serviceId}) và khoản {@code SERVICE:id}. */
    public static Set<Long> serviceIds(PortalView view) {
        Set<Long> ids = new TreeSet<>();
        for (JsonNode value : List.of(nullToMissing(view.previousValue()), nullToMissing(view.newValue()))) {
            value.path("services").forEach(line -> {
                if (line.path("serviceId").isNumber())
                    ids.add(line.get("serviceId").asLong());
            });
        }
        if (view.costImpact() != null) {
            view.costImpact().forEach(item -> {
                String code = item.path("item").asString("");
                if (code.startsWith("SERVICE:")) {
                    try {
                        ids.add(Long.parseLong(code.substring("SERVICE:".length())));
                    } catch (NumberFormatException ignored) {
                        // khoản không theo mẫu SERVICE:<mã> thì bỏ qua
                    }
                }
            });
        }
        return ids;
    }

    private static JsonNode nullToMissing(JsonNode node) {
        return node == null ? tools.jackson.databind.node.MissingNode.getInstance() : node;
    }
}
