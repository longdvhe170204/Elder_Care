package com.eldercare.backend.admission.internal.death.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.admission.api.dto.PostDeathItemCode;
import com.eldercare.backend.admission.api.dto.PostDeathItemStatus;
import com.eldercare.backend.admission.api.dto.PostDeathItemStatusView;
import com.eldercare.backend.admission.internal.death.domain.DeathRecord;
import com.eldercare.backend.admission.internal.death.persistence.DeathStore;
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
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-075b (BF-10 qua đời, Q-542): danh sách việc sau qua đời còn mục Chưa hoàn thành vào "Việc của tôi" của vai trò làm
 * mục đó, như hồ sơ kết thúc (EndingWorkItems): chi phí kỳ cuối (Hành chính); đồ gửi, thuốc gia đình gửi (Hành chính, Điều
 * dưỡng trong phạm vi); quyết toán số dư, tiền cọc (Kế toán). Cảnh báo, sự cố do người xử lý từng bản ghi đóng nên không vào
 * đây. Trạng thái đọc thẳng từ module sở hữu, không ghi dữ liệu nghiệp vụ (khác lệnh xem danh sách, FR-072). Không dùng
 * giao dịch chỉ đọc vì mục chi phí kỳ cuối (010) lấy khóa kỹ thuật theo người cao tuổi khi tính trạng thái.
 */
@Component
class PostDeathWorkItems implements WorkItemSource {

    private static final PermissionKey VIEW_DEATH = new PermissionKey(Function.RESIDENCY_END_DEATH, Operation.VIEW);
    private static final PermissionKey BELONGINGS = new PermissionKey(Function.BELONGINGS, Operation.UPDATE);

    private final DeathStore store;
    private final PostDeathTaskService tasks;
    private final ResidentApi residents;
    private final PermissionApi permissions;
    private final ObjectProvider<CurrentUser> currentUser;

    PostDeathWorkItems(
            DeathStore store,
            PostDeathTaskService tasks,
            ResidentApi residents,
            PermissionApi permissions,
            ObjectProvider<CurrentUser> currentUser) {
        this.store = store;
        this.tasks = tasks;
        this.residents = residents;
        this.permissions = permissions;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        Set<Role> roles = user.roles();
        boolean office = roles.contains(Role.OFFICE_STAFF);
        boolean nurse = roles.contains(Role.NURSING_STAFF);
        boolean accountant = roles.contains(Role.ACCOUNTANT);
        if (user.type() != AccountType.STAFF || !(office || nurse || accountant)) return List.of();
        var result = new ArrayList<WorkItem>();
        for (DeathRecord record : store.open()) {
            long residentId = record.residentId();
            Target onRecord = DeathRecordService.target(record.id(), residentId);
            Target onResident = new Target("M01.RESIDENT", String.valueOf(residentId), residentId, null);
            boolean seesDeath = can(user, VIEW_DEATH, onRecord);
            boolean handlesBelongings = (office || nurse) && can(user, BELONGINGS, onResident);
            Map<PostDeathItemCode, PostDeathItemStatusView> current = tasks.current(residentId);
            var steps = new ArrayList<WorkStep>();
            if (office && seesDeath && open(current, PostDeathItemCode.FINAL_PERIOD_COSTS))
                steps.add(WorkStep.ENDING_COSTS);
            if (handlesBelongings && open(current, PostDeathItemCode.BELONGINGS)) steps.add(WorkStep.ENDING_BELONGINGS);
            if (handlesBelongings && open(current, PostDeathItemCode.STORED_MEDICATION))
                steps.add(WorkStep.ENDING_MEDICATION);
            if (accountant && seesDeath && open(current, PostDeathItemCode.SETTLEMENT))
                steps.add(WorkStep.ENDING_SETTLEMENT);
            if (steps.isEmpty()) continue;
            IdentityView identity = residents.identity(residentId);
            result.add(new WorkItem(
                    WorkFlow.POST_DEATH,
                    new WorkSubject(WorkSubjectType.DEATH_RECORD, record.id()),
                    residentId,
                    identity.fullName() + " · " + identity.profileCode(),
                    List.copyOf(steps),
                    record.deathAt()));
        }
        return result;
    }

    private static boolean open(Map<PostDeathItemCode, PostDeathItemStatusView> current, PostDeathItemCode code) {
        PostDeathItemStatusView view = current.get(code);
        return view != null && view.status() == PostDeathItemStatus.NOT_COMPLETED;
    }

    private boolean can(CurrentUser user, PermissionKey key, Target target) {
        return permissions.hasPermission(user, key, target).allowed();
    }
}
