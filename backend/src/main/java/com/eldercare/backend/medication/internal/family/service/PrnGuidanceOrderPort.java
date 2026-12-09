package com.eldercare.backend.medication.internal.family.service;

import com.eldercare.backend.medication.internal.prescription.domain.CreatePrescriptionBody;

/**
 * Cổng lập đơn dùng khi cần theo hướng dẫn của gia đình cùng lệnh tiếp nhận lô thuốc (Q-512, BR-M07-33): kiểm thuốc
 * không kê đơn, trùng hoạt chất, dị ứng như lệnh Nhập đơn; trả mã đơn vừa lập.
 */
public interface PrnGuidanceOrderPort {

    long createFamilyGuidancePrn(long residentId, CreatePrescriptionBody order, long recorderId);
}
