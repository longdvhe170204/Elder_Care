package com.eldercare.backend.resident.internal.health.domain;

/**
 * Nội dung hồ sơ sức khỏe ban đầu (FR-017); mọi trường tùy chọn. {@code initialNeedsNote} là ghi chú nhu cầu chăm sóc, phục
 * hồi ban đầu: Q-476 (2026-11-30) gộp ô nhu cầu phục hồi chức năng vào đây.
 */
public record InitialHealthRecordContent(
        String bloodType,
        String mobility,
        String selfCareAbility,
        String cognition,
        String initialNeedsNote,
        String nutritionNeeds,
        String currentMedications) {}
