package com.eldercare.backend.staffing;

import static org.assertj.core.api.Assertions.*;

import com.eldercare.backend.common.document.ExcelDocument;
import com.eldercare.backend.staffing.internal.staff.domain.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class StaffImportRowValidatorTest {
    private List<StaffImportData.Error> errors(String phone, String date, String email) {
        var bytes = StaffImportIT.file(
                List.of(Arrays.asList("[Nhân viên]", "Điều dưỡng", phone, date, null, email, "Y tế")));
        var errors = new ArrayList<StaffImportData.Error>();
        StaffImportRowValidator.validate(
                ExcelDocument.read(bytes, StaffImportIT.HEADERS, 5).getFirst(), errors);
        return errors;
    }

    private StaffImportData.Row row(String position, String department, List<String> codes) {
        var bytes = StaffImportIT.file(
                List.of(Arrays.asList("[Nhân viên]", position, "0901234567", "25/10/2026", null, null, department)));
        var errors = new ArrayList<StaffImportData.Error>();
        var row = StaffImportRowValidator.validate(
                ExcelDocument.read(bytes, StaffImportIT.HEADERS, 5).getFirst(), errors);
        errors.forEach(e -> codes.add(e.column() + ":" + e.errorCode()));
        return row;
    }

    @Test
    void Q_473_systemPositionCreatesAccount() {
        var codes = new ArrayList<String>();
        var r = row("Điều dưỡng", "Y tế", codes);
        assertThat(codes).isEmpty();
        assertThat(r.createsAccount()).isTrue();
        assertThat(r.department()).isEqualTo("Y tế");
    }

    @Test
    void Q_473_positionWithoutSystemRoleHasNoAccount() {
        var codes = new ArrayList<String>();
        var r = row("Lái xe", null, codes);
        assertThat(codes).isEmpty();
        assertThat(r.createsAccount()).isFalse();
    }

    @Test
    void Q_473_departmentRequiredExceptManager() {
        var codes = new ArrayList<String>();
        row("Điều dưỡng", null, codes);
        row("Quản lý viện", null, codes);
        row("Quản lý viện", "Y tế", codes);
        assertThat(codes).containsExactly("department:DEPARTMENT_REQUIRED", "department:DEPARTMENT_NOT_ALLOWED");
    }

    @ParameterizedTest
    @ValueSource(strings = {"31/02/2026", "25-10-2026", "2026-10-25", "29/02/2025"})
    void FR_001b_invalidCalendarDatesIdentifyStartDateColumn(String date) {
        assertThat(errors("0901234567", date, null)).anySatisfy(e -> {
            assertThat(e.column()).isEqualTo("startDate");
            assertThat(e.errorCode()).isEqualTo(StaffImportData.ErrorCode.INVALID_DATE_FORMAT);
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"901234567", "1901234567", "09012345678", "09012abc67"})
    void FR_001b_phoneMustHaveTenDigitsStartingZero(String phone) {
        assertThat(errors(phone, "25/10/2026", null)).anySatisfy(e -> {
            assertThat(e.column()).isEqualTo("phoneNumber");
            assertThat(e.errorCode()).isEqualTo(StaffImportData.ErrorCode.INVALID_PHONE_NUMBER_FORMAT);
        });
    }
}
