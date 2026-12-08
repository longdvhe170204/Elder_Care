package com.eldercare.backend.medication.internal.dose.domain;

import com.eldercare.backend.common.data.DataGroup;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Bác sĩ xác nhận lại lần dùng thuốc khi cần mà mình đã đồng ý (Q-504): phù hợp hướng dẫn của gia đình, không thấy
 * chống chỉ định. Không phải kê đơn. Chỉ thêm, mỗi lần dùng tối đa một dòng.
 */
@Entity
@Table(name = "prn_doctor_confirmation")
@DataGroup(DataGroup.Group.RECORD)
public class PrnDoctorConfirmation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dose_result_id", nullable = false, updatable = false)
    private Long doseResultId;

    @Column(name = "doctor_id", nullable = false, updatable = false)
    private Long doctorId;

    @Column(name = "note", updatable = false, length = 2000)
    private String note;

    @Column(name = "confirmed_at", nullable = false, updatable = false)
    private Instant confirmedAt;

    protected PrnDoctorConfirmation() {}

    public PrnDoctorConfirmation(Long doseResultId, Long doctorId, String note, Instant confirmedAt) {
        this.doseResultId = doseResultId;
        this.doctorId = doctorId;
        this.note = note;
        this.confirmedAt = confirmedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getDoseResultId() {
        return doseResultId;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public String getNote() {
        return note;
    }

    public Instant getConfirmedAt() {
        return confirmedAt;
    }
}
