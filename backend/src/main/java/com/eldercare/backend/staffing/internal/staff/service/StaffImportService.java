package com.eldercare.backend.staffing.internal.staff.service;

import com.eldercare.backend.administration.account.api.*;
import com.eldercare.backend.administration.account.api.dto.*;
import com.eldercare.backend.administration.auditlog.api.*;
import com.eldercare.backend.administration.auditlog.api.dto.*;
import com.eldercare.backend.administration.parameter.api.*;
import com.eldercare.backend.administration.parameter.api.dto.*;
import com.eldercare.backend.common.document.*;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.staffing.internal.duty.service.DepartmentDutyService;
import com.eldercare.backend.staffing.internal.staff.domain.*;
import com.eldercare.backend.staffing.internal.staff.persistence.StaffImportStore;
import com.eldercare.backend.staffing.internal.staff.persistence.StaffStore;
import java.io.*;
import java.util.*;
import org.apache.commons.compress.archivers.zip.ZipFile;
import org.apache.commons.compress.utils.SeekableInMemoryByteChannel;
import org.dhatim.fastexcel.reader.ReadableWorkbook;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.*;
import org.springframework.transaction.support.TransactionTemplate;

/** T047: file chỉ ở bộ nhớ; xác nhận kiểm lại và chèn toàn bộ cùng nhật ký trong một transaction. */
@Service
public class StaffImportService {
    public static final String MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    public static final List<String> HEADERS = List.of(
            "Họ tên",
            "Chức danh",
            "Số điện thoại",
            "Ngày bắt đầu làm việc",
            "Chuyên môn",
            "Email",
            "Tên đăng nhập",
            "Bộ phận");
    private final StaffImportStore store;
    private final ParameterApi parameters;
    private final ObjectProvider<CurrentUser> users;
    private final BusinessTime time;
    private final AuditLogApi audit;
    private final TransactionTemplate tx;
    private final AccountApi accounts;
    private final DepartmentDutyService departments;
    private final StaffStore staff;

    public StaffImportService(
            StaffImportStore store,
            ParameterApi parameters,
            ObjectProvider<CurrentUser> users,
            BusinessTime time,
            AuditLogApi audit,
            PlatformTransactionManager transactions,
            AccountApi accounts,
            DepartmentDutyService departments,
            StaffStore staff) {
        this.store = store;
        this.accounts = accounts;
        this.departments = departments;
        this.staff = staff;
        this.parameters = parameters;
        this.users = users;
        this.time = time;
        this.audit = audit;
        tx = new TransactionTemplate(transactions);
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
    }

    @RequiresPermission(function = Function.STAFF_PROFILE, operation = Operation.CREATE)
    public byte[] template() {
        var x = new ExcelDocument();
        x.sheet("NhanVien")
                .table(
                        HEADERS.stream()
                                .map(h -> new ExcelDocument.Column(h, ExcelDocument.Format.TEXT))
                                .toList(),
                        List.of());
        x.sheet("HuongDan")
                .line(
                        "Bốn cột đầu bắt buộc. Ngày: ô ngày Excel hoặc dd/MM/yyyy. Số điện thoại: ô chữ, 10 chữ số bắt đầu bằng 0.")
                .line("Chuyên môn và Email không bắt buộc. Không đổi thứ tự hoặc tên cột ở dòng 1.")
                .line("Chức danh có dùng hệ thống (Quản lý viện, Trưởng tầng, Bác sĩ, Điều dưỡng, Nhân viên chăm sóc,"
                        + " Nhân viên bếp, Hành chính, Kế toán) được tạo luôn tài khoản: Tên đăng nhập trống thì lấy số"
                        + " điện thoại; Bộ phận (tên bộ phận đang hiệu lực) bắt buộc, trừ Quản lý viện.")
                .line("Chức danh khác (ví dụ Bảo vệ, Lái xe) không có tài khoản: để trống Tên đăng nhập; Bộ phận có"
                        + " ghi thì được gán.");
        return x.toBytes();
    }

    @RequiresPermission(function = Function.STAFF_PROFILE, operation = Operation.CREATE)
    public StaffImportData.Preview preview(String name, String mime, byte[] file) {
        return check(name, read(name, mime, file), false);
    }

    @RequiresPermission(function = Function.STAFF_PROFILE, operation = Operation.CREATE)
    public StaffImportData.Result confirm(String name, String mime, byte[] file, boolean sendSms) {
        var saved = save(name, read(name, mime, file));
        if (!sendSms) return saved;
        // Q-466 (FR-001e): lần import đã commit mới gửi tin; gửi không được không làm hỏng kết quả
        return saved.withAccounts(saved.accounts().stream()
                .map(a -> a.withSmsSent(accounts.sendStaffCredentials(a.accountId(), a.temporaryPassword())))
                .toList());
    }

    private StaffImportData.Result save(String name, List<ExcelRow> rows) {
        for (int attempt = 0; ; attempt++)
            try {
                return tx.execute(status -> {
                    var p = check(name, rows, true);
                    if (!p.canConfirm()) throw new StaffImportRejected(p);
                    long actor = users.getObject().accountId();
                    var at = time.now();
                    long batch = store.batch(name, p.rowCount(), actor, at);
                    var ids = store.insert(batch, p.rows(), actor, at);
                    // Q-465: bộ phận, tài khoản trong cùng transaction; mật khẩu tạm chỉ ở kết quả, không ghi nhật ký
                    var created = new ArrayList<StaffImportData.Account>();
                    for (int i = 0; i < ids.size(); i++) {
                        var r = p.rows().get(i);
                        long id = ids.get(i);
                        if (r.departmentId() != null)
                            staff.changeDepartment(id, r.departmentId(), at, actor, "Import hồ sơ nhân viên");
                        if (r.createsAccount()) {
                            String password = accounts.createStaffAccount(id, r.username());
                            created.add(new StaffImportData.Account(
                                    r.rowNumber(),
                                    id,
                                    accounts.byStaff(id).orElseThrow().accountId(),
                                    r.fullName(),
                                    r.username(),
                                    password,
                                    false));
                        }
                    }
                    audit.write(AuditLogEntry.builder()
                            .action(new AuditAction("STAFF_IMPORTED", false))
                            .entity("M09.STAFF_IMPORT_BATCH", batch)
                            .after(Map.of(
                                    "fileName",
                                    name,
                                    "rowCount",
                                    p.rowCount(),
                                    "staffIds",
                                    ids,
                                    "accountCount",
                                    created.size()))
                            .build());
                    return new StaffImportData.Result(batch, ids.size(), ids, List.copyOf(created));
                });
            } catch (PessimisticLockingFailureException ex) {
                if (attempt >= 2) throw ex;
            }
    }

    private StaffImportData.Preview check(String name, List<ExcelRow> raw, boolean lock) {
        var errors = new ArrayList<StaffImportData.Error>();
        var rows = withDepartments(
                raw.stream()
                        .map(r -> StaffImportRowValidator.validate(r, errors))
                        .toList(),
                errors);
        checkUsernames(rows, errors);
        var phones = rows.stream()
                .map(StaffImportData.Row::phoneNumber)
                .filter(Objects::nonNull)
                .filter(p -> p.matches("0[0-9]{9}"))
                .distinct()
                .sorted()
                .toList();
        var duplicates = store.duplicates(phones, lock);
        var seen = new HashMap<String, Integer>();
        for (var r : rows) {
            String phone = r.phoneNumber();
            if (phone == null || !phone.matches("0[0-9]{9}")) continue;
            Integer first = seen.putIfAbsent(phone, r.rowNumber());
            if (first != null)
                errors.add(new StaffImportData.Error(
                        r.rowNumber(),
                        "phoneNumber",
                        StaffImportData.ErrorCode.DUPLICATE_FILE_ROW,
                        "Trùng số điện thoại với dòng " + first,
                        null,
                        first));
            Long existing = duplicates.get(phone);
            if (existing != null)
                errors.add(new StaffImportData.Error(
                        r.rowNumber(),
                        "phoneNumber",
                        StaffImportData.ErrorCode.DUPLICATE_STAFF_PROFILE,
                        "Trùng số điện thoại với hồ sơ đã có",
                        existing,
                        null));
        }
        // lỗi kiểm ô, trùng, tên đăng nhập, bộ phận được ghép ở các bước khác nhau: trả theo thứ tự dòng của file
        errors.sort(Comparator.comparingInt(StaffImportData.Error::rowNumber));
        return new StaffImportData.Preview(
                name, rows.size(), rows, List.copyOf(errors), !rows.isEmpty() && errors.isEmpty());
    }

    /** Q-465: bộ phận theo tên (không phân biệt hoa thường), chỉ bộ phận đang hiệu lực. */
    private List<StaffImportData.Row> withDepartments(
            List<StaffImportData.Row> rows, List<StaffImportData.Error> errors) {
        if (rows.stream().allMatch(r -> r.department() == null)) return rows;
        var active = new HashMap<String, Long>();
        departments.list().stream()
                .filter(d -> d.active())
                .forEach(d -> active.putIfAbsent(d.name().strip().toLowerCase(Locale.ROOT), d.id()));
        return rows.stream()
                .map(r -> {
                    if (r.department() == null) return r;
                    Long id = active.get(r.department().toLowerCase(Locale.ROOT));
                    if (id == null)
                        errors.add(new StaffImportData.Error(
                                r.rowNumber(),
                                "department",
                                StaffImportData.ErrorCode.DEPARTMENT_NOT_FOUND,
                                "Không có bộ phận đang hiệu lực tên này",
                                null,
                                null));
                    return r.withDepartmentId(id);
                })
                .toList();
    }

    /** Q-465: tên đăng nhập không trùng dòng khác trong file, không trùng tài khoản đã có. */
    private void checkUsernames(List<StaffImportData.Row> rows, List<StaffImportData.Error> errors) {
        var names = rows.stream()
                .map(StaffImportData.Row::username)
                .filter(Objects::nonNull)
                .toList();
        if (names.isEmpty()) return;
        var taken = new HashSet<String>();
        accounts.usernamesTaken(names).forEach(u -> taken.add(u.toLowerCase(Locale.ROOT)));
        var seen = new HashMap<String, Integer>();
        for (var r : rows) {
            if (r.username() == null) continue;
            String key = r.username().toLowerCase(Locale.ROOT);
            Integer first = seen.putIfAbsent(key, r.rowNumber());
            if (first != null)
                errors.add(new StaffImportData.Error(
                        r.rowNumber(),
                        "username",
                        StaffImportData.ErrorCode.DUPLICATE_FILE_USERNAME,
                        "Trùng tên đăng nhập với dòng " + first,
                        null,
                        first));
            else if (taken.contains(key))
                errors.add(new StaffImportData.Error(
                        r.rowNumber(),
                        "username",
                        StaffImportData.ErrorCode.USERNAME_TAKEN,
                        "Tên đăng nhập đã được dùng",
                        null,
                        null));
        }
    }

    private List<ExcelRow> read(String name, String mime, byte[] bytes) {
        requireUploadShape(name, mime, bytes);
        int limit = parameters.read(ParameterCode.CFG_M09_13).asInt();
        checkArchive(bytes);
        checkSheet(bytes, limit);
        return ExcelDocument.read(bytes, HEADERS, limit);
    }

    /** Tên đuôi .xlsx, kiểu nội dung đúng, kích thước từ 1 byte tới 5 MB. */
    private static void requireUploadShape(String name, String mime, byte[] bytes) {
        if (name == null
                || name.length() > 255
                || !name.toLowerCase(Locale.ROOT).endsWith(".xlsx")
                || !MIME.equals(mime)
                || bytes == null
                || bytes.length == 0
                || bytes.length > 5 * 1024 * 1024) throw invalid();
    }

    /**
     * Giới hạn kỹ thuật giải nén/ô, không phải giá trị nghiệp vụ; chặn file nén phình trước khi đọc workbook: tối đa 1024
     * mục, tổng giải nén 64 MB, không macro, có {@code [Content_Types].xml}.
     */
    private static void checkArchive(byte[] bytes) {
        try (var zip = ZipFile.builder()
                .setSeekableByteChannel(new SeekableInMemoryByteChannel(bytes))
                .get()) {
            long total = 0;
            int entries = 0;
            boolean content = false;
            byte[] buffer = new byte[8192];
            var iterator = zip.getEntries();
            while (iterator.hasMoreElements()) {
                var entry = iterator.nextElement();
                if (++entries > 1024 || entry.getName().contains("vbaProject") || !zip.canReadEntryData(entry))
                    throw invalid();
                if (entry.getName().equals("[Content_Types].xml")) content = true;
                total += uncompressedSize(zip, entry, buffer, total);
            }
            if (!content) throw invalid();
        } catch (IOException ex) {
            var failure = invalid();
            failure.initCause(ex);
            throw failure;
        }
    }

    /** Đọc hết một mục để đếm số byte giải nén; vượt 64 MB tính cả các mục trước ({@code before}) thì từ chối. */
    private static long uncompressedSize(
            ZipFile zip, org.apache.commons.compress.archivers.zip.ZipArchiveEntry entry, byte[] buffer, long before)
            throws IOException {
        long size = 0;
        try (var stream = zip.getInputStream(entry)) {
            int n;
            while ((n = stream.read(buffer)) != -1) {
                size += n;
                if (before + size > 64L * 1024 * 1024) throw invalid();
            }
        }
        return size;
    }

    /**
     * Trang đầu tên "NhanVien", dòng tiêu đề đúng các cột của mẫu (tám cột từ Q-465); số ô và số dòng có dữ liệu không vượt giới hạn
     * (CFG-M09-13).
     */
    private static void checkSheet(byte[] bytes, int limit) {
        try (var workbook = new ReadableWorkbook(new ByteArrayInputStream(bytes));
                var stream = workbook.getFirstSheet().openStream()) {
            if (!"NhanVien".equals(workbook.getFirstSheet().getName())) throw invalid();
            var it = stream.iterator();
            if (!it.hasNext()) throw invalid();
            var header = it.next();
            if (header.getRowNum() != 1 || header.getCellCount() != HEADERS.size()) throw invalid();
            for (int n = 0; n < HEADERS.size(); n++) if (!HEADERS.get(n).equals(header.getCellText(n))) throw invalid();
            int count = 0, cells = 0;
            while (it.hasNext()) {
                var r = it.next();
                cells += r.getCellCount();
                if (cells > Math.max(10000, (long) (limit + 1) * 12) || r.getCellCount() > HEADERS.size())
                    throw invalid();
                if (r.stream().anyMatch(c -> c != null && !c.getText().isBlank()) && ++count > limit) throw rowLimit();
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            throw invalid();
        }
    }

    private static BusinessException invalid() {
        return new BusinessException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "INVALID_IMPORT_TEMPLATE",
                "File cần đúng mẫu .xlsx, tối đa 5 MB và giữ nguyên các cột");
    }

    private static BusinessException rowLimit() {
        return new BusinessException(
                HttpStatus.UNPROCESSABLE_ENTITY, "IMPORT_ROW_LIMIT_EXCEEDED", "File vượt số dòng được viện cấu hình");
    }
}
