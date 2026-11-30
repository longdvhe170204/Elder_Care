package com.eldercare.backend.billing.balance.internal.ledger.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.administration.auditlog.api.dto.AuditAction;
import com.eldercare.backend.administration.auditlog.api.dto.AuditLogEntry;
import com.eldercare.backend.billing.balance.internal.ledger.domain.BalanceTransactionRow;
import com.eldercare.backend.billing.balance.internal.ledger.domain.BalanceTransactionView;
import com.eldercare.backend.billing.balance.internal.ledger.domain.BalanceTypes;
import com.eldercare.backend.billing.balance.internal.ledger.domain.ConfirmedEntry;
import com.eldercare.backend.billing.balance.internal.ledger.domain.Payments;
import com.eldercare.backend.billing.balance.internal.ledger.persistence.LedgerStore;
import com.eldercare.backend.billing.balance.internal.transaction.domain.Ledger;
import com.eldercare.backend.billing.balance.internal.transaction.domain.PaymentMethod;
import com.eldercare.backend.billing.balance.internal.transaction.domain.TransactionType;
import com.eldercare.backend.common.data.BusinessCommand;
import com.eldercare.backend.common.error.InvalidValueException;
import com.eldercare.backend.common.file.FileApi;
import com.eldercare.backend.common.time.BusinessTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Kế toán ghi nhận tiền nộp (017 T014; FR-005 → FR-007, BR-M11-12, 16; research E-05): tiền mặt, chuyển khoản Đã xác nhận
 * ngay, không cấp số phiếu; chuyển khoản kèm bill (Q-483, bỏ mã giao dịch ngân hàng và cảnh báo trùng), nhiều dòng
 * (khác sổ) cùng bill trong một lệnh, bill gắn với giao dịch đầu ({@link #BILL_OWNER_TYPE}). Sau khi ghi: tính lại trạng thái đặt
 * cọc (FR-006) và tình trạng số dư (FR-018, Q-252, Q-257).
 */
@Service
public class PaymentService {

    static final AuditAction RECORDED = new AuditAction("BALANCE_PAYMENT_RECORDED", false);

    /** Chủ sở hữu tệp bill chuyển khoản: mã giao dịch đầu của lệnh (Q-483). */
    public static final String BILL_OWNER_TYPE = "M11.TRANSFER_BILL";

    private final LedgerPosting posting;
    private final LedgerStore ledgers;
    private final DepositStatuses deposits;
    private final BalanceQueries queries;
    private final org.springframework.beans.factory.ObjectProvider<PaymentRecordedHook> hooks;
    private final AuditLogApi audit;
    private final CurrentUser user;
    private final BusinessTime time;
    private final TransactionFamilyNotices familyNotices;
    private final FileApi files;

    public PaymentService(
            LedgerPosting posting,
            LedgerStore ledgers,
            DepositStatuses deposits,
            BalanceQueries queries,
            org.springframework.beans.factory.ObjectProvider<PaymentRecordedHook> hooks,
            AuditLogApi audit,
            CurrentUser user,
            BusinessTime time,
            TransactionFamilyNotices familyNotices,
            FileApi files) {
        this.posting = posting;
        this.ledgers = ledgers;
        this.deposits = deposits;
        this.queries = queries;
        this.hooks = hooks;
        this.audit = audit;
        this.user = user;
        this.time = time;
        this.familyNotices = familyNotices;
        this.files = files;
    }

    @RequiresPermission(function = Function.BALANCE_LEDGER, operation = Operation.CREATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public Payments.Result recordCash(Target target, long residentId, Payments.Cash cash) {
        checkLines(cash.lines());
        posting.lock(residentId);
        List<BalanceTransactionRow> rows = new ArrayList<>();
        for (Payments.TransferLine line : cash.lines()) {
            rows.add(posting.postConfirmed(new ConfirmedEntry(
                    residentId,
                    line.ledger(),
                    line.ledger() == Ledger.BALANCE ? TransactionType.CASH_PAYMENT : TransactionType.DEPOSIT_RECEIPT,
                    line.amount(),
                    cash.receivedAt(),
                    PaymentMethod.CASH,
                    null,
                    null,
                    null,
                    cash.payerName(),
                    cash.note(),
                    false,
                    user.accountId())));
        }
        return after(residentId, rows);
    }

    /** Mỗi sổ một dòng, tối đa một dòng số dư và một dòng cọc; số tiền lớn hơn 0 (FR-005, FR-007, Q-484). */
    private static void checkLines(List<Payments.TransferLine> lines) {
        if (lines.isEmpty()
                || lines.stream().map(Payments.TransferLine::ledger).distinct().count() != lines.size()) {
            throw new InvalidValueException("Mỗi sổ một dòng; một lệnh có tối đa một dòng số dư và một dòng cọc");
        }
        lines.forEach(l -> positive(l.amount()));
    }

    @RequiresPermission(function = Function.BALANCE_LEDGER, operation = Operation.CREATE)
    @BusinessCommand(requiresReason = false)
    @Transactional
    public Payments.Result recordBankTransfer(Target target, long residentId, Payments.Transfer transfer) {
        checkLines(transfer.lines());
        posting.lock(residentId);
        var at = time.startOfDay(transfer.receivedOn());
        List<BalanceTransactionRow> rows = new ArrayList<>();
        for (Payments.TransferLine line : transfer.lines()) {
            rows.add(posting.postConfirmed(new ConfirmedEntry(
                    residentId,
                    line.ledger(),
                    line.ledger() == Ledger.BALANCE
                            ? TransactionType.BANK_TRANSFER_PAYMENT
                            : TransactionType.DEPOSIT_RECEIPT,
                    line.amount(),
                    at,
                    PaymentMethod.BANK_TRANSFER,
                    null,
                    transfer.billFileId(),
                    null,
                    transfer.payerName(),
                    transfer.note(),
                    false,
                    user.accountId())));
        }
        files.attach(transfer.billFileId(), BILL_OWNER_TYPE, rows.get(0).id());
        return after(residentId, rows);
    }

    private Payments.Result after(long residentId, List<BalanceTransactionRow> rows) {
        for (BalanceTransactionRow row : rows) {
            var data = new LinkedHashMap<String, Object>();
            data.put("residentId", residentId);
            data.put("ledger", row.ledger().name());
            data.put("type", row.type().name());
            data.put("amount", row.amount());
            data.put("method", row.method().name());
            if (row.bankTransactionCode() != null) data.put("bankTransactionCode", row.bankTransactionCode());
            if (row.billFileId() != null) data.put("billFileId", row.billFileId());
            audit.write(AuditLogEntry.builder()
                    .action(RECORDED)
                    .entity(BalanceTypes.TRANSACTION, row.id())
                    .resident(residentId)
                    .after(data)
                    .build());
        }
        rows.stream()
                .filter(r -> r.ledger() == Ledger.DEPOSIT)
                .reduce((first, second) -> second)
                .ifPresent(r -> deposits.recheck(residentId, r.id(), r.createdBy()));
        hooks.orderedStream().forEach(h -> h.paymentRecorded(residentId, rows));
        familyNotices.confirmed(residentId, rows);
        var ledger = ledgers.find(residentId).orElseThrow();
        return new Payments.Result(
                rows.stream()
                        .map(t -> BalanceTransactionView.of(t, queries.names()))
                        .toList(),
                queries.details(ledger));
    }

    private static void positive(long amount) {
        if (amount <= 0) throw new InvalidValueException("Số tiền phải lớn hơn 0");
    }

    /** Tình trạng số dư tính lại ngay sau giao dịch nộp tiền (FR-018, Q-252, Q-257); phần tình trạng cài. */
    public interface PaymentRecordedHook {
        void paymentRecorded(long residentId, List<BalanceTransactionRow> rows);
    }
}
