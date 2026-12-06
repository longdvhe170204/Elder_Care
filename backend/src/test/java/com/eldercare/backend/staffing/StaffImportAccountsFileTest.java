package com.eldercare.backend.staffing;

import static org.assertj.core.api.Assertions.*;

import com.eldercare.backend.common.document.ExcelDocument;
import com.eldercare.backend.staffing.internal.staff.domain.StaffImportAccountsFile;
import com.eldercare.backend.staffing.internal.staff.domain.StaffImportData;
import java.util.List;
import org.junit.jupiter.api.Test;

/** T130 (Q-473, Q-474, FR-001b): file .xlsx tài khoản và mật khẩu tạm của lần import. */
class StaffImportAccountsFileTest {
    private static final List<String> HEADERS = List.of("Dòng", "Họ tên", "Chức danh", "Tên đăng nhập", "Mật khẩu tạm");

    private static StaffImportData.Account account(int row, String username, String password, boolean smsSent) {
        return new StaffImportData.Account(row, 9, 4, "Trần Thu Hà", "Điều dưỡng", username, password, smsSent);
    }

    @Test
    void Q_473_usernameKeepsLeadingZeroAndPasswordIsText() {
        // mật khẩu dạng 12E4… không được thành số
        var file = StaffImportAccountsFile.of(List.of(account(2, "0901234567", "123456789E12", false)), false);
        var row = ExcelDocument.read(file, HEADERS, 10).getFirst();
        assertThat(row.text("Dòng")).isEqualTo("2");
        assertThat(row.text("Họ tên")).isEqualTo("Trần Thu Hà");
        assertThat(row.text("Chức danh")).isEqualTo("Điều dưỡng");
        assertThat(row.text("Tên đăng nhập")).isEqualTo("0901234567");
        assertThat(row.text("Mật khẩu tạm")).isEqualTo("123456789E12");
        assertThatThrownBy(() -> row.number("Tên đăng nhập")).isInstanceOf(RuntimeException.class);
    }

    @Test
    void Q_474_smsColumnOnlyWhenSendingWasChosen() {
        var accounts = List.of(account(2, "0901234567", "Tam1", true), account(3, "0901234568", "Tam2", false));
        var rows = ExcelDocument.read(StaffImportAccountsFile.of(accounts, true), List.of("Tin nhắn"), 10);
        assertThat(rows).extracting(r -> r.text("Tin nhắn")).containsExactly("Đã gửi", "Chưa gửi được");
        assertThatThrownBy(
                        () -> ExcelDocument.read(StaffImportAccountsFile.of(accounts, false), List.of("Tin nhắn"), 10))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void Q_462_linkedAccountSaysUseCurrentPassword() {
        var file = StaffImportAccountsFile.of(List.of(account(2, "0901234567", null, false)), true);
        var row = ExcelDocument.read(file, List.of("Mật khẩu tạm", "Tin nhắn"), 10)
                .getFirst();
        assertThat(row.text("Mật khẩu tạm")).isEqualTo("Tài khoản có sẵn, dùng mật khẩu đang có");
        assertThat(row.text("Tin nhắn")).isEqualTo("Không gửi");
    }

    @Test
    void Q_473_noAccountNoFile() {
        assertThat(StaffImportAccountsFile.of(List.of(), true)).isNull();
    }
}
