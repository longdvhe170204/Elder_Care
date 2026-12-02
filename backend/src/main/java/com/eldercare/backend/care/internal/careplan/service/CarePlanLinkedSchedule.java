package com.eldercare.backend.care.internal.careplan.service;

import com.eldercare.backend.administration.account.api.*;
import com.eldercare.backend.administration.account.api.dto.*;
import com.eldercare.backend.care.api.spi.DailyMealPort;
import com.eldercare.backend.care.api.spi.MedicationChecklistPort;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Q-475: thuốc (liều của đơn định kỳ Hiệu lực, 007) và bữa (011) của người cao tuổi trong ngày, hiện chỉ xem cạnh danh
 * sách việc. Bác sĩ không nhập tay hai loại này vào kế hoạch; liều thuốc không sinh công việc.
 */
@Service
@Transactional(readOnly = true)
public class CarePlanLinkedSchedule {
    private final ObjectProvider<MedicationChecklistPort> medications;
    private final ObjectProvider<DailyMealPort> meals;

    public CarePlanLinkedSchedule(
            ObjectProvider<MedicationChecklistPort> medications, ObjectProvider<DailyMealPort> meals) {
        this.medications = medications;
        this.meals = meals;
    }

    public record Entry(Instant at, String name) {}

    public record Schedule(List<Entry> medications, List<Entry> meals) {}

    @RequiresPermission(function = Function.CARE_PLAN, operation = Operation.VIEW)
    public Schedule on(Target target, long residentId, LocalDate date) {
        var from = date.atStartOfDay(BusinessTime.ZONE).toInstant();
        var to = date.plusDays(1).atStartOfDay(BusinessTime.ZONE).toInstant();
        var medicationPort = medications.getIfAvailable();
        var mealPort = meals.getIfAvailable();
        var doses = medicationPort == null
                ? List.<Entry>of()
                : medicationPort.inRange(List.of(residentId), from, to).stream()
                        .map(dose -> new Entry(
                                dose.plannedAt(),
                                dose.medication()
                                        .map(MedicationChecklistPort.MedicationSummary::description)
                                        .orElse("")))
                        .distinct()
                        .sorted(ORDER)
                        .toList();
        var slots = mealPort == null
                ? List.<Entry>of()
                : mealPort.mealsOf(residentId, date).stream()
                        .map(slot -> new Entry(slot.at(), slot.name()))
                        .sorted(ORDER)
                        .toList();
        return new Schedule(doses, slots);
    }

    private static final Comparator<Entry> ORDER = Comparator.comparing(Entry::at)
            .thenComparing(Entry::name, Comparator.nullsFirst(Comparator.naturalOrder()));
}
