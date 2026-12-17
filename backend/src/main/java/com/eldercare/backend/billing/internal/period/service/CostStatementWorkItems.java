package com.eldercare.backend.billing.internal.period.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.billing.internal.period.persistence.CostStatementStore;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-073 (BF-09 bước 7; kiểm thử 2026-12-15): bảng chi phí Hành chính đã gửi chốt vào "Việc của tôi" của Quản lý
 * viện. Cuối tháng mọi người cao tuổi đều có bảng nên gộp mỗi kỳ một việc, nêu số bảng. Chỉ đọc.
 */
@Component
class CostStatementWorkItems implements WorkItemSource {

    private static final PermissionKey FINALIZE = new PermissionKey(Function.PERIOD_CLOSING, Operation.FINALIZE);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MM/yyyy");

    private final CostStatementStore statements;
    private final PermissionApi permissions;
    private final ObjectProvider<CurrentUser> currentUser;

    CostStatementWorkItems(
            CostStatementStore statements, PermissionApi permissions, ObjectProvider<CurrentUser> currentUser) {
        this.statements = statements;
        this.permissions = permissions;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        if (!user.roles().contains(Role.NURSING_HOME_MANAGER)
                || !permissions.permissions(user).contains(FINALIZE)) return List.of();
        return statements.awaitingFinalization().stream()
                .map(p -> new WorkItem(
                        WorkFlow.COST_STATEMENT,
                        new WorkSubject(WorkSubjectType.COST_PERIOD, p.periodId()),
                        null,
                        "Tháng " + MONTH.format(p.month()) + ": " + p.statements() + " bảng chi phí chờ chốt",
                        List.of(WorkStep.FINALIZE_STATEMENTS),
                        p.submittedAt()))
                .toList();
    }
}
