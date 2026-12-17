package com.eldercare.backend.billing.internal.period.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.billing.internal.period.domain.AwaitingStatement;
import com.eldercare.backend.billing.internal.period.persistence.CostStatementStore;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-075b (BF-09, BF-10; Q-542): bảng chi phí Chờ chốt vào "Việc của tôi" của người chốt được (Quản lý viện, quyền
 * PERIOD_CLOSING FINALIZE). Bảng kỳ cuối, bảng bổ sung (kết thúc lưu trú, qua đời) mỗi bảng một việc mở thẳng bảng đó;
 * bảng tháng thường gộp một việc cho mỗi tháng để kỳ chốt tháng không làm ngập danh sách. Chỉ đọc.
 */
@Component
class CostClosingWorkItems implements WorkItemSource {

    private static final PermissionKey FINALIZE = new PermissionKey(Function.PERIOD_CLOSING, Operation.FINALIZE);

    private final CostStatementStore store;
    private final ResidentApi residents;
    private final PermissionApi permissions;
    private final ObjectProvider<CurrentUser> currentUser;

    CostClosingWorkItems(
            CostStatementStore store,
            ResidentApi residents,
            PermissionApi permissions,
            ObjectProvider<CurrentUser> currentUser) {
        this.store = store;
        this.residents = residents;
        this.permissions = permissions;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        if (user.type() != AccountType.STAFF
                || !user.roles().contains(Role.NURSING_HOME_MANAGER)
                || !permissions.permissions(user).contains(FINALIZE)) return List.of();
        var result = new ArrayList<WorkItem>();
        Map<Long, List<AwaitingStatement>> regular = new LinkedHashMap<>();
        for (AwaitingStatement s : store.awaitingFinalization()) {
            boolean ending = s.finalPeriod() || !"REGULAR".equals(s.statementType());
            if (!ending) {
                regular.computeIfAbsent(s.periodId(), k -> new ArrayList<>()).add(s);
                continue;
            }
            IdentityView identity = residents.identity(s.residentId());
            String kind = s.finalPeriod() ? "Bảng kỳ cuối" : "Bảng bổ sung";
            result.add(new WorkItem(
                    WorkFlow.COST_CLOSING,
                    new WorkSubject(WorkSubjectType.COST_STATEMENT, s.id()),
                    s.residentId(),
                    identity.fullName() + " · " + identity.profileCode() + " · " + kind + " " + month(s),
                    List.of(WorkStep.FINALIZE_STATEMENT),
                    s.submittedAt()));
        }
        regular.forEach((periodId, list) -> result.add(new WorkItem(
                WorkFlow.COST_CLOSING,
                new WorkSubject(WorkSubjectType.COST_PERIOD, periodId),
                null,
                "Bảng chi phí " + month(list.getFirst()) + " · " + list.size() + " bảng",
                List.of(WorkStep.FINALIZE_STATEMENT),
                list.getFirst().submittedAt())));
        return result;
    }

    private static String month(AwaitingStatement s) {
        return "tháng "
                + String.format("%02d/%d", s.month().getMonthValue(), s.month().getYear());
    }
}
