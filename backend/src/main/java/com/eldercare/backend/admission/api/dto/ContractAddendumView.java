package com.eldercare.backend.admission.api.dto;

import java.time.LocalDate;

/** Một phụ lục của hợp đồng cho người đại diện xem (012 FR-046). */
public record ContractAddendumView(int addendumNo, String status, LocalDate effectiveDate, LocalDate signedDate) {}
