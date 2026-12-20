package com.eldercare.backend.care.api.spi;

import java.time.Instant;
import java.util.*;

/** Liều thuốc chỉ để hiển thị, không là căn cứ lập công việc (006 mục 1.3, 005 FR-029). */
public interface MedicationChecklistPort {
    List<DoseView> inRange(Collection<Long> residentIds, Instant from, Instant to);

    /**
     * Người cao tuổi trong danh sách đang có đơn thuốc chưa kết thúc (Hiệu lực, Tạm dừng, Chờ hiệu lực); checklist dùng để
     * ẩn nhãn "Đang theo dõi" của cảnh báo chưa đối chiếu thuốc khi không có đơn nào (005 FR-057, sửa 2026-12-08). Mặc
     * định coi như ai cũng có đơn (giữ nhãn).
     */
    default Set<Long> withMedication(Collection<Long> residentIds) {
        return Set.copyOf(residentIds);
    }
    /** Giữ đủ các trường của LieuHienThiView 006; mã danh mục do nguồn 006 quyết định. */
    record DoseView(
            String doseKey,
            long residentId,
            long prescriptionId,
            Instant plannedAt,
            Instant windowFrom,
            Instant windowTo,
            String status,
            boolean sharedOnFloor,
            boolean awaitingHandoverConfirmation,
            boolean awaitingRecordingAfterReturn,
            boolean onlineRequired,
            String medicationSource,
            Optional<Long> deliveryId,
            Optional<MedicationSummary> medication,
            boolean previousShift) {
        public DoseView asPreviousShift() {
            return new DoseView(
                    doseKey,
                    residentId,
                    prescriptionId,
                    plannedAt,
                    windowFrom,
                    windowTo,
                    status,
                    sharedOnFloor,
                    awaitingHandoverConfirmation,
                    awaitingRecordingAfterReturn,
                    onlineRequired,
                    medicationSource,
                    deliveryId,
                    medication,
                    true);
        }
    }

    record MedicationSummary(String description) {}
}
