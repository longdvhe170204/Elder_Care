package com.eldercare.backend.billing.balance.internal.ledger.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.billing.balance.internal.ledger.domain.BalanceTypes;
import com.eldercare.backend.billing.balance.internal.ledger.persistence.BalanceTransactionStore;
import com.eldercare.backend.common.file.FilePermissionProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Quyền tải bill chuyển khoản (Q-483; {@link PaymentService#BILL_OWNER_TYPE}): chủ sở hữu là giao dịch đầu của lệnh ghi
 * chuyển khoản, tải được khi người xem có quyền xem sổ số dư của người cao tuổi đó (Kế toán, Quản lý viện, Hành chính).
 */
@Component
class TransferBillFiles implements FilePermissionProvider {

    private static final PermissionKey VIEW = new PermissionKey(Function.BALANCE_LEDGER, Operation.VIEW);

    private final BalanceTransactionStore transactions;
    private final PermissionApi permissions;
    private final ObjectProvider<CurrentUser> user;

    TransferBillFiles(
            BalanceTransactionStore transactions, PermissionApi permissions, ObjectProvider<CurrentUser> user) {
        this.transactions = transactions;
        this.permissions = permissions;
        this.user = user;
    }

    @Override
    public String ownerType() {
        return PaymentService.BILL_OWNER_TYPE;
    }

    @Override
    public String recordType() {
        return BalanceTypes.TRANSACTION;
    }

    @Override
    public boolean canDownload(long ownerId) {
        return transactions
                .find(ownerId)
                .map(t -> permissions
                        .hasPermission(user.getObject(), VIEW, BalanceQueries.target(t.residentId()))
                        .allowed())
                .orElse(false);
    }
}
