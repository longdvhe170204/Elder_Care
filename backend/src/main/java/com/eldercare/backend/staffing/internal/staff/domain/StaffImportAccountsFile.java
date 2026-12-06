package com.eldercare.backend.staffing.internal.staff.domain;

import com.eldercare.backend.common.document.ExcelDocument;
import java.util.ArrayList;
import java.util.List;

/**
 * File .xlsx tài khoản và mật khẩu tạm của lần import (Q-473), chỉ đi trong phản hồi xác nhận, không lưu. Mọi ô là chữ để
 * tên đăng nhập là số điện thoại không mất số 0 đầu.
 */
public final class StaffImportAccountsFile {
    private StaffImportAccountsFile() {}

    /** Cột Tin nhắn chỉ có khi đã chọn gửi (Q-474); không có tài khoản nào thì {@code null}. */
    public static byte[] of(List<StaffImportData.Account> accounts, boolean withSms) {
        if (accounts.isEmpty()) return null;
        var headers = new ArrayList<>(List.of("Dòng", "Họ tên", "Chức danh", "Tên đăng nhập", "Mật khẩu tạm"));
        if (withSms) headers.add("Tin nhắn");
        var excel = new ExcelDocument();
        excel.sheet("TaiKhoan")
                .table(
                        headers.stream()
                                .map(h -> new ExcelDocument.Column(h, ExcelDocument.Format.TEXT))
                                .toList(),
                        accounts.stream().map(a -> row(a, withSms)).toList());
        return excel.toBytes();
    }

    private static List<String> row(StaffImportData.Account a, boolean withSms) {
        var cells = new ArrayList<String>();
        cells.add(String.valueOf(a.rowNumber()));
        cells.add(a.fullName());
        cells.add(a.position());
        cells.add(a.username());
        // Q-462: trùng số với tài khoản người thân thì hồ sơ gắn vào tài khoản đó, không có mật khẩu tạm
        boolean linked = a.temporaryPassword() == null;
        cells.add(linked ? "Tài khoản có sẵn, dùng mật khẩu đang có" : a.temporaryPassword());
        if (withSms) cells.add(linked ? "Không gửi" : a.smsSent() ? "Đã gửi" : "Chưa gửi được");
        return cells;
    }
}
