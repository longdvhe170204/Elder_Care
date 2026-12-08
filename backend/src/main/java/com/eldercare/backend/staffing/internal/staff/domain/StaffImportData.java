package com.eldercare.backend.staffing.internal.staff.domain;

import java.time.LocalDate;
import java.util.List;

/** Nội dung import đã kiểm, không giữ file gốc. */
public final class StaffImportData {
    private StaffImportData() {}

    public record Row(
            int rowNumber,
            String fullName,
            String position,
            String phoneNumber,
            LocalDate startDate,
            String specialty,
            String email,
            String department,
            Long departmentId,
            boolean createsAccount) {
        /** Q-473: id bộ phận tra theo tên ở bước kiểm của service. */
        public Row withDepartmentId(Long id) {
            return new Row(
                    rowNumber,
                    fullName,
                    position,
                    phoneNumber,
                    startDate,
                    specialty,
                    email,
                    department,
                    id,
                    createsAccount);
        }
    }

    public enum ErrorCode {
        REQUIRED_CELL_MISSING,
        INVALID_DATE_FORMAT,
        INVALID_PHONE_NUMBER_FORMAT,
        INVALID_EMAIL_FORMAT,
        DUPLICATE_STAFF_PROFILE,
        DUPLICATE_FILE_ROW,
        DEPARTMENT_REQUIRED,
        DEPARTMENT_NOT_FOUND,
        DEPARTMENT_NOT_ALLOWED
    }

    public record Error(
            int rowNumber,
            String column,
            ErrorCode errorCode,
            String reason,
            Long duplicateStaffId,
            Integer duplicateRowNumber) {}

    public record Preview(String fileName, int rowCount, List<Row> rows, List<Error> errors, boolean canConfirm) {}

    /** Q-473: tài khoản vừa tạo kèm mật khẩu tạm; chỉ ở phản hồi xác nhận, không lưu. */
    public record Account(
            int rowNumber,
            long staffId,
            long accountId,
            String fullName,
            String position,
            String username,
            String temporaryPassword,
            boolean smsSent) {
        /** Q-474: kết quả gửi tin tài khoản sau khi lần import đã lưu. */
        public Account withSmsSent(boolean sent) {
            return new Account(rowNumber, staffId, accountId, fullName, position, username, temporaryPassword, sent);
        }
    }

    /** {@code accountsFile}: file .xlsx của {@link StaffImportAccountsFile}, {@code null} khi không tạo tài khoản nào. */
    public record Result(
            long importBatchId,
            int createdProfileCount,
            List<Long> staffIds,
            List<Account> accounts,
            byte[] accountsFile) {
        public Result withAccounts(List<Account> next, byte[] file) {
            return new Result(importBatchId, createdProfileCount, staffIds, next, file);
        }
    }
}
