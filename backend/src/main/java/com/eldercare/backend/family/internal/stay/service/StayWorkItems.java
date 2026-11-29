package com.eldercare.backend.family.internal.stay.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.shared.api.dto.SimpleRecord;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.family.internal.stay.domain.FamilyStay;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 000 FR-075b (BF-12 bước 12): lượt ở lại Chờ xác nhận vào "Việc của tôi" của người xác nhận (Trưởng tầng được giao của
 * tầng, không có thì Quản lý viện; chú thích 20 Phụ lục 27). Chỉ đọc.
 */
@Component
class StayWorkItems implements WorkItemSource {

    private final FamilyStayService stays;
    private final ResidentApi residents;
    private final ObjectProvider<CurrentUser> currentUser;

    StayWorkItems(FamilyStayService stays, ResidentApi residents, ObjectProvider<CurrentUser> currentUser) {
        this.stays = stays;
        this.residents = residents;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        if (user.type() != AccountType.STAFF
                || !(user.roles().contains(Role.FLOOR_MANAGER) || user.roles().contains(Role.NURSING_HOME_MANAGER)))
            return List.of();
        var result = new ArrayList<WorkItem>();
        for (SimpleRecord<FamilyStay> s : stays.awaitingMyConfirmation()) {
            IdentityView identity = residents.identity(s.residentId());
            result.add(new WorkItem(
                    WorkFlow.FAMILY_STAY,
                    new WorkSubject(WorkSubjectType.FAMILY_STAY, s.id()),
                    s.residentId(),
                    identity.fullName() + " · " + identity.profileCode(),
                    List.of(WorkStep.CONFIRM_STAY),
                    s.createdAt()));
        }
        return result;
    }
}
