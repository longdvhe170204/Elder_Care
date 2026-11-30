package com.eldercare.backend.care.web.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Q-477: lệnh Lưu kế hoạch. {@code basePlanId} là kế hoạch đang mở để sửa (null khi chưa có); mục giữ id của kế hoạch đó
 * thì giữ gốc so sánh, id null là mục mới.
 */
@Schema(
        name = "CarePlanSave",
        requiredProperties = {"items"})
public record CarePlanSaveWrite(Long basePlanId, List<CarePlanItemWrite> items) {}
