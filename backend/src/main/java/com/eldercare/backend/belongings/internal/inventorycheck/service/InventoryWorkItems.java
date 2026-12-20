package com.eldercare.backend.belongings.internal.inventorycheck.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.shared.api.SimpleRecordApi;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.belongings.internal.inventorycheck.domain.InventoryCheck;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkPriority;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-075b (BF-14 bước 7): phiếu kiểm kê Chờ kiểm kê vào "Việc của tôi" của Hành chính (chỉ Hành chính hoàn thành phiếu,
 * FR-028a, FR-029). Chỉ đọc.
 */
@Component
class InventoryWorkItems implements WorkItemSource {

    private final SimpleRecordApi records;
    private final ObjectProvider<CurrentUser> currentUser;

    private final BusinessTime time;

    InventoryWorkItems(SimpleRecordApi records, ObjectProvider<CurrentUser> currentUser, BusinessTime time) {
        this.time = time;
        this.records = records;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        if (user.type() != AccountType.STAFF || !user.roles().contains(Role.OFFICE_STAFF)) return List.of();
        var result = new ArrayList<WorkItem>();
        for (SimpleRecord<InventoryCheck> r :
                records.listByStatus(InventoryCheck.KIND, Set.of(InventoryCheck.WAITING))) {
            result.add(new WorkItem(
                    WorkFlow.INVENTORY_CHECK,
                    new WorkSubject(WorkSubjectType.INVENTORY_CHECK, r.id()),
                    null,
                    "Phiếu kiểm kê kỳ " + r.content().periodCode() + ", hạn "
                            + java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")
                                    .format(r.content().dueDate()),
                    List.of(WorkStep.COUNT_INVENTORY),
                    r.createdAt(),
                    r.content().late() || time.today().isAfter(r.content().dueDate())
                            ? WorkPriority.HIGH
                            : WorkPriority.NORMAL));
        }
        return result;
    }
}
