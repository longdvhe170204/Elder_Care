package com.eldercare.backend.admission.internal.death.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.ParameterCode;
import com.eldercare.backend.admission.api.dto.PostDeathItemCode;
import com.eldercare.backend.admission.api.dto.PostDeathItemStatus;
import com.eldercare.backend.admission.api.dto.PostDeathTaskView;
import com.eldercare.backend.admission.api.events.M02Reminder;
import com.eldercare.backend.admission.internal.death.domain.DeathRecord;
import com.eldercare.backend.admission.internal.death.persistence.DeathStore;
import com.eldercare.backend.admission.internal.persistence.M02RunStore;
import com.eldercare.backend.admission.internal.transition.service.ReminderLog;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * FR-072 (Q-542): nhắc Hành chính việc sau qua đời ghi rõ người cao tuổi và các mục chưa xong, gắn người cao tuổi để mở
 * thẳng màn Qua đời của người đó (trước đây chỉ có câu chung "Có việc cần Hành chính xử lý (POST_DEATH_TASKS)").
 */
class PostDeathRemindersTest {

    @Test
    void FR_072_reminderNamesResidentAndUnfinishedItems() {
        Instant now = Instant.parse("2026-12-15T17:15:00Z");
        LocalDate day = LocalDate.parse("2026-12-16");
        var record = new DeathRecord(21, 9041, now, "Phòng 201", "Hà", 5, null, null, 1, 1, now);
        var store = mock(DeathStore.class);
        when(store.open()).thenReturn(List.of(record));
        var tasks = mock(PostDeathTaskService.class);
        when(tasks.recalculate(record))
                .thenReturn(new PostDeathTaskView(
                        List.of(
                                new PostDeathTaskView.Item(
                                        PostDeathItemCode.BELONGINGS, PostDeathItemStatus.NOT_COMPLETED, null),
                                new PostDeathTaskView.Item(
                                        PostDeathItemCode.STORED_MEDICATION, PostDeathItemStatus.NOT_APPLICABLE, null),
                                new PostDeathTaskView.Item(
                                        PostDeathItemCode.FINAL_PERIOD_COSTS, PostDeathItemStatus.NOT_COMPLETED, null),
                                new PostDeathTaskView.Item(
                                        PostDeathItemCode.SETTLEMENT, PostDeathItemStatus.COMPLETED, null)),
                        null));
        var parameters = mock(ParameterApi.class, RETURNS_DEEP_STUBS);
        when(parameters.read(ParameterCode.CFG_M02_09).asDuration()).thenReturn(Duration.ofDays(1));
        var log = mock(ReminderLog.class);
        var runs = mock(M02RunStore.class);
        when(runs.lastReminded(PostDeathReminders.TYPE, 9041L)).thenReturn(Optional.empty());
        var time = mock(BusinessTime.class);
        when(time.now()).thenReturn(now);
        var residents = mock(ResidentApi.class);
        when(residents.identity(9041L))
                .thenReturn(new IdentityView(9041L, "NCT-2026-009041", "Trịnh Văn Giáp", Optional.empty()));

        int sent = new PostDeathReminders(store, tasks, parameters, log, runs, time, residents).remind(day);

        assertThat(sent).isEqualTo(1);
        var reminder = ArgumentCaptor.forClass(M02Reminder.class);
        verify(log).send(reminder.capture());
        assertThat(reminder.getValue().type()).isEqualTo("POST_DEATH_TASKS");
        assertThat(reminder.getValue().subjectId()).isEqualTo(9041L);
        assertThat(reminder.getValue().residentId()).isEqualTo(9041L);
        assertThat(reminder.getValue().detail())
                .isEqualTo("Trịnh Văn Giáp (NCT-2026-009041) đã mất, còn việc sau qua đời chưa xong: Đồ gửi, Chi phí"
                        + " kỳ cuối. Mở màn Qua đời để xử lý.");
        assertThat(reminder.getValue().familyText()).isNull();
    }
}
