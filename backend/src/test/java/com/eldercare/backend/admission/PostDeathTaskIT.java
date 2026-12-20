package com.eldercare.backend.admission;

import static org.assertj.core.api.Assertions.assertThat;

import com.eldercare.backend.admission.api.PostDeathTaskApi;
import com.eldercare.backend.admission.api.dto.PostDeathItemCode;
import com.eldercare.backend.admission.api.dto.PostDeathItemStatus;
import com.eldercare.backend.admission.internal.death.persistence.DeathStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 004 T062 (US8; FR-071, FR-072, FR-073): danh sách việc sau qua đời. Trạng thái từng mục lấy từ module sở hữu (bản giả) tại
 * lúc xem, khi module sở hữu gọi {@code refresh} và khi job nhắc chạy; mọi mục xong thì hồ sơ lưu trú Đã đóng và dấu không gỡ
 * được; nhắc Hành chính theo chu kỳ CFG-M02-09 tới khi hoàn thành.
 */
@AutoConfigureMockMvc
@WithMockUser
class PostDeathTaskIT extends DeathTestBase {

    @Autowired
    private PostDeathTaskApi postDeathTasks;

    @Autowired
    private DeathStore deaths;

    @Autowired
    private TransactionTemplate transactions;

    private long deadWithOpenBelongings() throws Exception {
        long residentId = inResidence();
        item(PostDeathItemCode.BELONGINGS).status(residentId, PostDeathItemStatus.NOT_COMPLETED);
        item(PostDeathItemCode.SETTLEMENT).status(residentId, PostDeathItemStatus.NOT_COMPLETED);
        doctorRecordsDeath(residentId, null);
        return residentId;
    }

    /** Nhóm chốt 2026-12-19: cảnh báo, sự cố không là việc sau qua đời; kết quả ghi trước đó không giữ hồ sơ mở. */
    @Test
    void oldAlertItem_isHidden_andDoesNotKeepTheRecordOpen() throws Exception {
        long residentId = deadWithOpenBelongings();
        long recordId = recordIdOf(residentId);
        transactions.executeWithoutResult(tx -> deaths.upsertTask(
                recordId, PostDeathItemCode.ALERTS_INCIDENTS, PostDeathItemStatus.NOT_COMPLETED, "M05", time.now()));
        allItems(residentId, PostDeathItemStatus.COMPLETED);

        var view = postDeathTasks.view(residentId);

        assertThat(view.items()).hasSize(4).noneMatch(i -> i.code() == PostDeathItemCode.ALERTS_INCIDENTS);
        assertThat(view.closedAt()).isNotNull();
    }

    private long recordIdOf(long residentId) {
        return jdbc.queryForObject(
                "SELECT id FROM residency_ending WHERE kind = 'DEATH' AND resident_id = ?", Long.class, residentId);
    }

    /**
     * FR-072 (quickstart 004 Q35, Q39): việc REMINDERS của job hằng ngày tính lại danh sách khi một mục đổi trạng thái;
     * Bộ lập lịch ghi nhật ký kèm căn cứ (000 FR-045), không làm lỗi cả việc nhắc.
     */
    @Test
    void FR_072_dailyJobRecordsChangedItemWithBasis() throws Exception {
        long residentId = deadWithOpenBelongings();
        long recordId = recordIdOf(residentId);
        runJobOn(d0);
        item(PostDeathItemCode.BELONGINGS).status(residentId, PostDeathItemStatus.COMPLETED);
        runJobOn(d0.plusDays(1));

        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM audit_log WHERE action = 'M02_POST_DEATH_ITEM_CHANGED' AND entity_id = ?"
                                + " AND actor_type = 'SCHEDULER' AND basis IS NOT NULL",
                        Integer.class,
                        Long.toString(recordId)))
                .isEqualTo(1);
    }
}
