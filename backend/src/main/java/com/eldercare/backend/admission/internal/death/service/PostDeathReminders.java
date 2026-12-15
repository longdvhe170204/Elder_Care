package com.eldercare.backend.admission.internal.death.service;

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
import com.eldercare.backend.admission.internal.transition.service.ReminderRule;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Nhắc Hành chính khi danh sách việc sau qua đời còn mục Chưa hoàn thành (FR-072; loại nhắc {@code POST_DEATH_TASKS}, mức
 * Nhẹ), theo chu kỳ CFG-M02-09 (mặc định 1 ngày), tới khi mọi mục xong. Mỗi lần nhắc tính lại danh sách từ module sở hữu
 * trước (research T-13) nên danh sách xong giữa hai lần nhắc thì đóng hồ sơ và không nhắc nữa. Nhắc không tạo bản ghi nghiệp
 * vụ nào (000 FR-010a).
 *
 * <p>Q-542 (2026-12-15): nội dung ghi tên người cao tuổi và các mục chưa xong; đối tượng nhắc là mã người cao tuổi (một người
 * một bản ghi qua đời) để thông báo mở thẳng màn Qua đời của người đó.
 */
@Component
class PostDeathReminders implements ReminderRule {

    static final String TYPE = "POST_DEATH_TASKS";

    private static final Map<PostDeathItemCode, String> LABELS = new EnumMap<>(Map.of(
            PostDeathItemCode.BELONGINGS, "Đồ gửi",
            PostDeathItemCode.STORED_MEDICATION, "Thuốc gia đình gửi",
            PostDeathItemCode.FINAL_PERIOD_COSTS, "Chi phí kỳ cuối",
            PostDeathItemCode.ALERTS_INCIDENTS, "Cảnh báo, sự cố",
            PostDeathItemCode.SETTLEMENT, "Quyết toán số dư và tiền cọc"));

    private final DeathStore store;
    private final PostDeathTaskService tasks;
    private final ParameterApi parameters;
    private final ReminderLog log;
    private final M02RunStore runs;
    private final BusinessTime time;
    private final ResidentApi residents;

    PostDeathReminders(
            DeathStore store,
            PostDeathTaskService tasks,
            ParameterApi parameters,
            ReminderLog log,
            M02RunStore runs,
            BusinessTime time,
            ResidentApi residents) {
        this.store = store;
        this.tasks = tasks;
        this.parameters = parameters;
        this.log = log;
        this.runs = runs;
        this.time = time;
        this.residents = residents;
    }

    @Override
    public int remind(LocalDate day) {
        long cycleDays = Math.max(
                1, parameters.read(ParameterCode.CFG_M02_09).asDuration().toDays());
        Instant now = time.now();
        int sent = 0;
        for (DeathRecord record : store.open()) {
            PostDeathTaskView view = tasks.recalculate(record);
            if (view.closedAt() != null) {
                continue;
            }
            long residentId = record.residentId();
            LocalDate last = runs.lastReminded(TYPE, residentId).orElse(null);
            if (last == null || !last.plusDays(cycleDays).isAfter(day)) {
                log.send(new M02Reminder(TYPE, residentId, day, now, residentId, detail(residentId, view), null));
                sent++;
            }
        }
        return sent;
    }

    private String detail(long residentId, PostDeathTaskView view) {
        IdentityView identity = residents.identity(residentId);
        String open = view.items().stream()
                .filter(item -> item.status() == PostDeathItemStatus.NOT_COMPLETED)
                .map(item -> LABELS.get(item.code()))
                .collect(Collectors.joining(", "));
        return identity.fullName() + " (" + identity.profileCode() + ") đã mất, còn việc sau qua đời chưa xong: " + open
                + ". Mở màn Qua đời để xử lý.";
    }
}
