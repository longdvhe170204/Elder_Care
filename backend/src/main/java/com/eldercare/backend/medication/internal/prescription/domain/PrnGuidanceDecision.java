package com.eldercare.backend.medication.internal.prescription.domain;

import com.eldercare.backend.common.data.DataGroup;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Ý kiến của người đại diện về hướng dẫn dùng thuốc khi cần viện đã ghi (Q-512); chỉ thêm, mỗi đơn một ý kiến. */
@Entity
@Table(name = "prn_guidance_decision")
@DataGroup(DataGroup.Group.RECORD)
public class PrnGuidanceDecision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "prescription_id", nullable = false, updatable = false)
    private Long prescriptionId;

    @Column(name = "family_member_id", nullable = false, updatable = false)
    private Long familyMemberId;

    @Column(name = "decision", nullable = false, updatable = false, length = 10)
    private String decision;

    @Column(name = "note", updatable = false, length = 2000)
    private String note;

    @Column(name = "decided_at", nullable = false, updatable = false)
    private Instant decidedAt;

    protected PrnGuidanceDecision() {}

    public PrnGuidanceDecision(
            Long prescriptionId, Long familyMemberId, String decision, String note, Instant decidedAt) {
        this.prescriptionId = prescriptionId;
        this.familyMemberId = familyMemberId;
        this.decision = decision;
        this.note = note;
        this.decidedAt = decidedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getPrescriptionId() {
        return prescriptionId;
    }

    public Long getFamilyMemberId() {
        return familyMemberId;
    }

    public String getDecision() {
        return decision;
    }

    public String getNote() {
        return note;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }
}
