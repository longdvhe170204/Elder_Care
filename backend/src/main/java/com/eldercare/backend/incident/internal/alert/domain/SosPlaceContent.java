package com.eldercare.backend.incident.internal.alert.domain;

/** Nơi đang ở của một lần bấm (FR-047f): dòng con kind {@code M05.SOS_PLACE}, khóa duy nhất theo lần bấm nên đặt một lần.
 * {@code note} là tầng, phòng hoặc ghi chú đi kèm (không bắt buộc; bản ghi cũ không có thì là null).
 */
public record SosPlaceContent(SosPlace place, String note) {}
