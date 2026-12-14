package com.eldercare.backend.admission.internal.registration.service;

import com.eldercare.backend.admission.api.ContractReadApi;
import com.eldercare.backend.admission.api.dto.ContractStatus;
import com.eldercare.backend.admission.api.dto.ContractView;
import com.eldercare.backend.admission.api.events.AddendumApplied;
import com.eldercare.backend.admission.api.events.AdmissionCompleted;
import com.eldercare.backend.admission.api.events.ContractStatusChanged;
import com.eldercare.backend.admission.api.events.ResidenceRegistrationReminder;
import com.eldercare.backend.admission.api.events.ResidenceRegistrationReminder.Kind;
import com.eldercare.backend.admission.internal.registration.domain.ObligationTrigger;
import com.eldercare.backend.admission.internal.registration.domain.RegistrationStatus;
import com.eldercare.backend.admission.internal.registration.domain.RegistrationType;
import com.eldercare.backend.admission.internal.registration.domain.ReminderType;
import com.eldercare.backend.admission.internal.registration.domain.ResidenceRegistration;
import com.eldercare.backend.admission.internal.registration.persistence.RegistrationObligationStore;
import com.eldercare.backend.admission.internal.registration.persistence.RegistrationReminderStore;
import com.eldercare.backend.admission.internal.registration.persistence.ResidenceRegistrationStore;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.ResidenceType;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Mốc nghĩa vụ khai báo từ sự kiện của 004 (018 T007, T012; FR-001, FR-001a, FR-007, BR-M02-14, Q-286, Q-336): nghe sau commit, transaction riêng,
 * giao lại khi khởi động lại (NFR-05); khóa {@code (người, loại mốc, nguồn)} làm lần giao lại không ghi trùng. Lỗi ở đây
 * không làm hỏng lệnh nguồn (Q-215: khai báo không chặn Hoàn tất tiếp nhận).
 */
@Component
class RegistrationObligationListeners {

    private static final Set<ContractStatus> SIGNED =
            Set.of(ContractStatus.ACTIVE, ContractStatus.ENDED, ContractStatus.TERMINATED);
    private static final Set<ResidentStatus> NOT_RESIDING = Set.of(
            ResidentStatus.ADMISSION_IN_PROGRESS,
            ResidentStatus.RESIDENCY_ENDED,
            ResidentStatus.DECEASED,
            ResidentStatus.ADMISSION_CANCELLED);

    private final RegistrationObligations obligations;
    private final ResidenceRegistrationStore registrations;
    private final ContractReadApi contracts;
    private final ResidentApi residents;
    private final BusinessTime time;
    private final RegistrationObligationStore openObligations;
    private final RegistrationReminderStore reminders;
    private final ApplicationEventPublisher events;

    RegistrationObligationListeners(
            RegistrationObligations obligations,
            ResidenceRegistrationStore registrations,
            ContractReadApi contracts,
            ResidentApi residents,
            BusinessTime time,
            RegistrationObligationStore openObligations,
            RegistrationReminderStore reminders,
            ApplicationEventPublisher events) {
        this.obligations = obligations;
        this.registrations = registrations;
        this.contracts = contracts;
        this.residents = residents;
        this.time = time;
        this.openObligations = openObligations;
        this.reminders = reminders;
        this.events = events;
    }

    /**
     * Hoàn tất tiếp nhận người nội trú: mốc là thời điểm Hoàn tất tiếp nhận (FR-002). Sự kiện không mang thời điểm nên lấy
     * lúc nghe, ngay sau commit; chỉ lệch khi sự kiện được giao lại sau khởi động lại (plan "Phase 3 hoàn thành").
     */
    @ApplicationModuleListener
    void on(AdmissionCompleted event) {
        if (event.residenceType() == ResidenceType.DAY_CARE) {
            return;
        }
        obligations.record(event.residentId(), ObligationTrigger.ADMISSION_COMPLETED, time.now(), event.contractId());
    }

    /**
     * Hợp đồng nội trú mới của người đang lưu trú bán trú vào Hiệu lực (FR-001a): mốc là ngày bắt đầu hợp đồng, kể cả ở
     * tương lai (Q-336). Người chưa Hoàn tất tiếp nhận nhận mốc từ {@link AdmissionCompleted}; người đã nội trú (hợp đồng
     * liền trước không phải bán trú) không có mốc mới ở đây.
     */
    @ApplicationModuleListener
    void on(ContractStatusChanged event) {
        if (event.to() != ContractStatus.ACTIVE) {
            return;
        }
        ContractView contract = contracts.contract(event.contractId()).orElse(null);
        if (contract == null
                || contract.residenceType() == ResidenceType.DAY_CARE
                || NOT_RESIDING.contains(residents.status(event.residentId()))) {
            return;
        }
        if (dayCareBefore(contract)) {
            obligations.record(
                    event.residentId(),
                    ObligationTrigger.RESIDENTIAL_EFFECTIVE,
                    contract.startDate().atStartOfDay(BusinessTime.ZONE).toInstant(),
                    contract.id());
        } else if (followsResidential(contract) && onlyStayNotification(event.residentId())) {
            // Hợp đồng nội trú mới nối tiếp hợp đồng nội trú coi như gia hạn (BR-M02-14, Q-241)
            obligations.record(event.residentId(), ObligationTrigger.RENEWAL_ADDENDUM, time.now(), contract.id());
        }
    }

    /**
     * Phụ lục đã áp dụng (T012), nguồn mốc là mã phụ lục:
     *
     * <ul>
     *   <li>đổi loại lưu trú từ bán trú sang nội trú (FR-001a, Q-336): mốc {@code RESIDENTIAL_EFFECTIVE} là ngày hiệu lực
     *       của phụ lục, kể cả ở tương lai; loại trước, sau đọc theo phiên bản nội dung hợp đồng tại ngày;
     *   <li>gia hạn hợp đồng nội trú khi người đó chỉ có Thông báo lưu trú (FR-007, BR-M02-14): mốc {@code
     *       RENEWAL_ADDENDUM} là lúc phụ lục được áp dụng (sự kiện không mang thời điểm, lấy lúc nghe như {@link
     *       AdmissionCompleted}). Người có Đăng ký tạm trú Đã xác nhận được nhắc gia hạn theo ngày hết hạn (FR-006); người
     *       chưa có khai báo nào đã có nghĩa vụ đang mở, loại tính theo hợp đồng lúc lập.
     * </ul>
     */
    @ApplicationModuleListener
    void on(AddendumApplied event) {
        if (NOT_RESIDING.contains(residents.status(event.residentId()))) {
            return;
        }
        if (event.changeTypes().contains("RESIDENCE_TYPE")
                && typeAt(event.residentId(), event.effectiveDate().minusDays(1)) == ResidenceType.DAY_CARE
                && residential(typeAt(event.residentId(), event.effectiveDate()))) {
            obligations.record(
                    event.residentId(),
                    ObligationTrigger.RESIDENTIAL_EFFECTIVE,
                    event.effectiveDate().atStartOfDay(BusinessTime.ZONE).toInstant(),
                    event.addendumId());
            return;
        }
        // Q-527 (bổ sung 2026-12-14): nội trú sang bán trú thì nghĩa vụ khai báo đang mở hủy; còn khai báo Đã xác nhận,
        // Hết
        // hạn thì nhắc Hành chính khai báo xóa như BF-10 bước 6b; không chặn áp dụng
        if (event.changeTypes().contains("RESIDENCE_TYPE")
                && residential(typeAt(event.residentId(), event.effectiveDate().minusDays(1)))
                && typeAt(event.residentId(), event.effectiveDate()) == ResidenceType.DAY_CARE) {
            openObligations.cancelOpen(event.residentId(), time.now());
            if (registrations.hasConfirmedOrExpired(event.residentId())
                    && reminders.claim(ReminderType.DEREGISTER, event.residentId(), time.today())) {
                events.publishEvent(new ResidenceRegistrationReminder(
                        Kind.DEREGISTER, event.residentId(), time.today(), time.now()));
            }
            return;
        }
        if (event.changeTypes().contains("DURATION")
                && residential(typeAt(event.residentId(), event.effectiveDate()))
                && onlyStayNotification(event.residentId())) {
            obligations.record(event.residentId(), ObligationTrigger.RENEWAL_ADDENDUM, time.now(), event.addendumId());
        }
    }

    /** Loại lưu trú theo nội dung hợp đồng hiệu lực tại ngày; không có thì theo hợp đồng của sự kiện đã ghi. */
    private ResidenceType typeAt(long residentId, LocalDate date) {
        return contracts
                .contentAtDate(residentId, date)
                .map(content -> content.content().get("residenceType"))
                .filter(node -> node != null && !node.isNull())
                .map(node -> ResidenceType.valueOf(node.asString()))
                .orElseGet(() -> contracts.ofResident(residentId).stream()
                        .filter(c -> SIGNED.contains(c.status()))
                        .filter(c -> !c.startDate().isAfter(date))
                        .max(Comparator.comparing(ContractView::startDate))
                        .map(ContractView::residenceType)
                        .orElse(null));
    }

    private static boolean residential(ResidenceType type) {
        return type != null && type != ResidenceType.DAY_CARE;
    }

    /** Có khai báo Thông báo lưu trú (Đã xác nhận hoặc đang xử lý) và không có Đăng ký tạm trú Đã xác nhận. */
    private boolean onlyStayNotification(long residentId) {
        List<ResidenceRegistration> list = registrations.ofResident(residentId);
        boolean confirmedTemporary = list.stream()
                .anyMatch(r -> r.status() == RegistrationStatus.CONFIRMED
                        && r.type() == RegistrationType.TEMPORARY_RESIDENCE_REGISTRATION);
        boolean stayNotification = list.stream()
                .anyMatch(r -> r.type() == RegistrationType.STAY_NOTIFICATION
                        && Set.of(
                                        RegistrationStatus.CONFIRMED,
                                        RegistrationStatus.TO_SUBMIT,
                                        RegistrationStatus.SUBMITTED)
                                .contains(r.status()));
        return stayNotification && !confirmedTemporary;
    }

    /** Hợp đồng đã ký liền trước là nội trú và kết thúc ngay ngày hôm trước ngày bắt đầu (chuỗi không gián đoạn). */
    private boolean followsResidential(ContractView contract) {
        return contracts.ofResident(contract.residentId()).stream()
                .filter(other -> other.id() != contract.id() && SIGNED.contains(other.status()))
                .filter(other -> other.startDate().isBefore(contract.startDate()))
                .max(Comparator.comparing(ContractView::startDate))
                .map(previous -> residential(previous.residenceType())
                        && previous.currentEndDate() != null
                        && previous.currentEndDate().plusDays(1).equals(contract.startDate()))
                .orElse(false);
    }

    /** Hợp đồng đã ký liền trước (bắt đầu muộn nhất trước {@code contract}) là bán trú. */
    private boolean dayCareBefore(ContractView contract) {
        return contracts.ofResident(contract.residentId()).stream()
                .filter(other -> other.id() != contract.id() && SIGNED.contains(other.status()))
                .filter(other -> other.startDate().isBefore(contract.startDate()))
                .max(Comparator.comparing(ContractView::startDate))
                .map(previous -> previous.residenceType() == ResidenceType.DAY_CARE)
                .orElse(false);
    }
}
