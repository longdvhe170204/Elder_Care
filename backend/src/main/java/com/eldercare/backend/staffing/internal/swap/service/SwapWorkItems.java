package com.eldercare.backend.staffing.internal.swap.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.staffing.internal.swap.domain.SwapDetail;
import com.eldercare.backend.staffing.internal.swap.domain.SwapStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-075b (BF-13 bước 5): yêu cầu đổi ca Chờ người nhận đồng ý vào "Việc của tôi" của chính người nhận. Bước duyệt sau
 * đó đi qua hộp yêu cầu phê duyệt (FR-075a). Chỉ đọc.
 */
@Component
class SwapWorkItems implements WorkItemSource {

    private final SwapRecords records;
    private final ObjectProvider<CurrentUser> currentUser;

    SwapWorkItems(SwapRecords records, ObjectProvider<CurrentUser> currentUser) {
        this.records = records;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        Long me = user.type() == AccountType.STAFF ? user.staffId().orElse(null) : null;
        if (me == null) return List.of();
        var result = new ArrayList<WorkItem>();
        for (SimpleRecord<SwapDetail> row : records.swaps(Set.of(SwapStatus.AWAITING_RECIPIENT))) {
            if (row.content().recipientStaffId() != me) continue;
            result.add(new WorkItem(
                    WorkFlow.SHIFT_SWAP,
                    new WorkSubject(WorkSubjectType.SHIFT_SWAP, row.id()),
                    null,
                    "Yêu cầu đổi ca số " + row.id(),
                    List.of(WorkStep.ACCEPT_SWAP),
                    row.createdAt()));
        }
        return result;
    }
}
