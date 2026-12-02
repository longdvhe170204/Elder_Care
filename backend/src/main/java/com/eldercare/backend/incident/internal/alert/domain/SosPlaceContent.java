package com.eldercare.backend.incident.internal.alert.domain;

/**
 * Nơi đang ở của một lần bấm (FR-047f): dòng con kind {@code M05.SOS_PLACE}, khóa duy nhất theo lần bấm nên đặt một lần.
 * {@code floorId} là tầng người cao tuổi chọn, {@code note} là tên tầng kèm tòa nhà để nhân viên đọc (không bắt buộc; bản
 * ghi cũ không có thì là null).
 */
public record SosPlaceContent(SosPlace place, String note, Long floorId, Long roomId) {}
