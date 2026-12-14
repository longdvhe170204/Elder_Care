package com.eldercare.backend.nutrition.internal.menu.service;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.PermissionKey;
import com.eldercare.backend.common.work.WorkFlow;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import com.eldercare.backend.common.work.WorkStep;
import com.eldercare.backend.common.work.WorkSubject;
import com.eldercare.backend.common.work.WorkSubjectType;
import com.eldercare.backend.nutrition.internal.menu.domain.MenuStatus;
import com.eldercare.backend.nutrition.internal.menu.persistence.MenuStore;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** 000 FR-075b (BF-03): thực đơn tuần Chờ công bố vào "Việc của tôi" của người có quyền duyệt thực đơn (Q-521). */
@Component
class MenuWorkItems implements WorkItemSource {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final MenuStore menus;
    private final PermissionApi permissions;
    private final ObjectProvider<CurrentUser> currentUser;

    MenuWorkItems(MenuStore menus, PermissionApi permissions, ObjectProvider<CurrentUser> currentUser) {
        this.menus = menus;
        this.permissions = permissions;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItem> items() {
        CurrentUser user = currentUser.getObject();
        if (user.type() != AccountType.STAFF
                || !permissions.permissions(user).contains(new PermissionKey(Function.DISH_MENU, Operation.APPROVE))) {
            return List.of();
        }
        return menus.list(null).stream()
                .filter(m -> m.status() == MenuStatus.PENDING_PUBLICATION)
                .map(m -> new WorkItem(
                        WorkFlow.WEEKLY_MENU,
                        new WorkSubject(WorkSubjectType.WEEKLY_MENU, m.id()),
                        null,
                        "Thực đơn tuần " + DATE.format(m.weekStart()),
                        List.of(WorkStep.PUBLISH_MENU),
                        m.submittedAt()))
                .toList();
    }
}
