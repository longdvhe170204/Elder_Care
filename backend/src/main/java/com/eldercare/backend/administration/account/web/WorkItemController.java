package com.eldercare.backend.administration.account.web;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.AccountType;
import com.eldercare.backend.administration.account.web.response.WorkItemList;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.error.web.ProblemBody;
import com.eldercare.backend.common.work.WorkItem;
import com.eldercare.backend.common.work.WorkItemSource;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 000 T116 (FR-073 → FR-076; api-000 {@code GET /me/work-items}): gộp việc của mọi {@link WorkItemSource}, sắp theo mức
 * ưu tiên rồi thời điểm bắt đầu chờ (cũ trước). Nguồn lỗi bị bỏ qua và ghi log, không làm hỏng cả danh sách. Chỉ tài khoản nhân viên.
 */
@RestController
class WorkItemController {

    private static final Logger LOG = LoggerFactory.getLogger(WorkItemController.class);

    private final ObjectProvider<CurrentUser> currentUser;
    private final List<WorkItemSource> sources;

    WorkItemController(ObjectProvider<CurrentUser> currentUser, List<WorkItemSource> sources) {
        this.currentUser = currentUser;
        this.sources = sources;
    }

    @GetMapping("/api/v1/me/work-items")
    @Tag(name = "work-items")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(
                responseCode = "403",
                content =
                        @Content(
                                mediaType = "application/problem+json",
                                schema = @Schema(implementation = ProblemBody.class)))
    })
    WorkItemList workItems() {
        CurrentUser user = currentUser.getObject();
        if (user.type() != AccountType.STAFF) {
            throw new PermissionDeniedException("Việc của tôi chỉ dành cho tài khoản nhân viên");
        }
        List<WorkItem> items = new ArrayList<>();
        for (WorkItemSource source : sources) {
            try {
                items.addAll(source.items());
            } catch (RuntimeException e) {
                LOG.warn("Bỏ qua nguồn việc {} bị lỗi", source.getClass().getSimpleName(), e);
            }
        }
        items.sort(Comparator.comparing(WorkItem::priority)
                .thenComparing(WorkItem::since)
                .thenComparing(WorkItem::flow)
                .thenComparingLong(i -> i.subject().id()));
        return WorkItemList.of(items);
    }
}
