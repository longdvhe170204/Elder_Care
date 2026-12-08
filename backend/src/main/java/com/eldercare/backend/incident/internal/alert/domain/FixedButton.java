package com.eldercare.backend.incident.internal.alert.domain;

/** Một nút bấm cố định đang dùng. */
public record FixedButton(long id, long floorAreaId, String locationLabel, String lastPressKey, Long lastAlertId) {}
