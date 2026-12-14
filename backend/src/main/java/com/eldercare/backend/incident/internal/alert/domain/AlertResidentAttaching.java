package com.eldercare.backend.incident.internal.alert.domain;

/** Sắp gắn người cao tuổi vào cảnh báo lúc đóng; người nghe chạy đồng bộ trong cùng transaction và chặn được. */
public record AlertResidentAttaching(long alertId, long residentId) {}
