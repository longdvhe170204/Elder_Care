package com.eldercare.backend.common.document;

import com.eldercare.backend.common.error.BusinessException;
import java.io.IOException;
import java.util.Locale;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipFile;
import org.apache.commons.compress.utils.SeekableInMemoryByteChannel;
import org.springframework.http.HttpStatus;

/**
 * Kiểm tra file {@code .xlsx} tải lên để import (008: hồ sơ nhân viên, lịch ca) trước khi đọc workbook: tên, kiểu nội
 * dung, kích thước, và chặn file nén phình. Sai thì 422 {@code INVALID_IMPORT_TEMPLATE}.
 */
public final class XlsxUpload {
    public static final String MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private XlsxUpload() {}

    /** Đuôi .xlsx, kiểu nội dung đúng, từ 1 byte tới 5 MB, và vỏ nén an toàn. */
    public static void requireSafe(String name, String mime, byte[] bytes) {
        if (name == null
                || name.length() > 255
                || !name.toLowerCase(Locale.ROOT).endsWith(".xlsx")
                || !MIME.equals(mime)
                || bytes == null
                || bytes.length == 0
                || bytes.length > 5 * 1024 * 1024) throw invalid();
        checkArchive(bytes);
    }

    public static BusinessException invalid() {
        return new BusinessException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "INVALID_IMPORT_TEMPLATE",
                "File cần đúng mẫu .xlsx, tối đa 5 MB và giữ nguyên các cột");
    }

    /**
     * Giới hạn kỹ thuật giải nén/ô, không phải giá trị nghiệp vụ: tối đa 1024 mục, tổng giải nén 64 MB, không macro, có
     * {@code [Content_Types].xml}.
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
    private static long uncompressedSize(ZipFile zip, ZipArchiveEntry entry, byte[] buffer, long before)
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
}
