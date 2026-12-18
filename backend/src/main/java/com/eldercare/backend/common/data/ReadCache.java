package com.eldercare.backend.common.data;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Bộ nhớ đọc dùng chung cho các module (mỗi module đặt khóa riêng): trong yêu cầu đọc (GET, gồm nhiều transaction chỉ đọc nhỏ và phần ghi JSON kiểm quyền xem
 * trường ngoài transaction) thì giữ đến hết yêu cầu, như kiểm quyền và phân công (FR-027, FR-033 áp từ thao tác kế
 * tiếp); ngoài yêu cầu, trong transaction chỉ đọc (MySQL REPEATABLE READ trả cùng kết quả khi đọc lại) thì giữ đến hết
 * transaction. Transaction ghi thì không có bộ nhớ, đọc mỗi lần.
 */
public final class ReadCache {
    private static final String IN_REQUEST = ReadCache.class.getName();

    private ReadCache() {}

    /** Bộ nhớ hiện hành; {@code null} khi phải đọc mỗi lần. */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> rows() {
        boolean inTransaction = TransactionSynchronizationManager.isActualTransactionActive();
        boolean readOnly = TransactionSynchronizationManager.isCurrentTransactionReadOnly();
        if (inTransaction && !readOnly) return null;
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes request
                && "GET".equals(request.getRequest().getMethod())) {
            Object rows = request.getAttribute(IN_REQUEST, RequestAttributes.SCOPE_REQUEST);
            if (rows == null) {
                rows = new HashMap<String, Object>();
                request.setAttribute(IN_REQUEST, rows, RequestAttributes.SCOPE_REQUEST);
            }
            return (Map<String, Object>) rows;
        }
        if (!inTransaction || !TransactionSynchronizationManager.isSynchronizationActive()) return null;
        return TransactionSynchronizationManager.getSynchronizations().stream()
                .filter(InTransaction.class::isInstance)
                .map(InTransaction.class::cast)
                .findFirst()
                .orElseGet(() -> {
                    var created = new InTransaction();
                    TransactionSynchronizationManager.registerSynchronization(created);
                    return created;
                })
                .rows;
    }

    /**
     * Đọc một lần cho mỗi khóa khi có bộ nhớ, không có thì đọc mỗi lần. Giá trị dùng chung cho mọi nơi gọi trong yêu cầu
     * nên phải là bản ghi hoặc danh sách không sửa được.
     */
    @SuppressWarnings("unchecked")
    public static <T> T once(String key, Supplier<T> read) {
        Map<String, Object> rows = rows();
        if (rows == null) return read.get();
        // Không dùng computeIfAbsent: read có thể tự ghi thêm khóa khác vào cùng bộ nhớ
        if (rows.containsKey(key)) return (T) rows.get(key);
        T value = read.get();
        rows.put(key, value);
        return value;
    }

    private static final class InTransaction implements TransactionSynchronization {
        private final Map<String, Object> rows = new HashMap<>();
    }
}
