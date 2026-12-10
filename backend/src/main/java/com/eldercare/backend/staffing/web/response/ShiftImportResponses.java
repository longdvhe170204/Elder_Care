package com.eldercare.backend.staffing.web.response;

import com.eldercare.backend.staffing.internal.shift.service.ShiftImportService;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

public final class ShiftImportResponses {
    private ShiftImportResponses() {}

    @Schema(name = "ShiftImportCellError")
    public record Error(int rowNumber, String column, String reason) {}

    @Schema(name = "ShiftImportWarning")
    public record Warning(
            String code,
            String description,
            LocalDate date,
            @Schema(nullable = true) Long staffId) {}

    @Schema(name = "ShiftImportPreview")
    public record Preview(
            String fileName,
            int rowCount,
            int assignmentCount,
            int newShiftCount,
            int updatedShiftCount,
            int removedStaffCount,
            int removedShiftCount,
            boolean reasonRequired,
            List<Error> errors,
            List<Warning> warnings,
            boolean canConfirm) {
        public static Preview of(ShiftImportService.Preview p) {
            return new Preview(
                    p.fileName(),
                    p.rowCount(),
                    p.assignmentCount(),
                    p.newShiftCount(),
                    p.updatedShiftCount(),
                    p.removedStaffCount(),
                    p.removedShiftCount(),
                    p.reasonRequired(),
                    p.errors().stream()
                            .map(e -> new Error(e.rowNumber(), e.column(), e.reason()))
                            .toList(),
                    p.warnings().stream()
                            .map(w -> new Warning(w.code(), w.description(), w.date(), w.staffId()))
                            .toList(),
                    p.canConfirm());
        }
    }

    @Schema(name = "ShiftImportResult")
    public record Result(
            int assignmentCount,
            int newShiftCount,
            int updatedShiftCount,
            int removedStaffCount,
            int removedShiftCount,
            List<Long> shiftIds) {
        public static Result of(ShiftImportService.Result r) {
            return new Result(
                    r.assignmentCount(),
                    r.newShiftCount(),
                    r.updatedShiftCount(),
                    r.removedStaffCount(),
                    r.removedShiftCount(),
                    r.shiftIds());
        }
    }
}
