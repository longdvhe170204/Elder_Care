package com.eldercare.backend.incident.api;

/**
 * Lần cụ bấm SOS khi không ở viện (bản ghi nguồn của thông báo cho người liên hệ chính). Module thông báo hỏi qua đây
 * để đặt {@code sourceRecord.canOpen}; chỉ người liên hệ chính hiện tại của người cao tuổi mở được.
 */
public interface SosOutsideApi {

    /** Loại bản ghi nguồn của yêu cầu thông báo. */
    String SOURCE_TYPE = "M05.SOS_OUTSIDE";

    /** Người dùng hiện tại mở được bản ghi {@code sourceRecordId} theo quyền hiện hành. */
    boolean canOpen(String sourceRecordId);
}
