package com.eldercare.backend.common.work;

/** Bước của việc, theo thứ tự của luồng (000 FR-075). */
public enum WorkStep {
    CONTACTS,
    ASSESSMENT,
    BED,
    CONTRACT,
    DEPOSIT,
    COMPLETE_ADMISSION,
    APPROVE
}
