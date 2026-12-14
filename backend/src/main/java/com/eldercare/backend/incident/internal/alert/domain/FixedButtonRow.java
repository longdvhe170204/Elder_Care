package com.eldercare.backend.incident.internal.alert.domain;

/** Một nút trong danh sách quản lý; không kèm khóa. */
public record FixedButtonRow(long id, long floorAreaId, Long roomId, String locationLabel, boolean active) {}
