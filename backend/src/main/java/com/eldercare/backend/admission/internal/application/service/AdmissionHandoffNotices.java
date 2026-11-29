package com.eldercare.backend.admission.internal.application.service;

import com.eldercare.backend.admission.api.dto.DepositStatus;
import com.eldercare.backend.admission.api.events.AdmissionHandoffNotice;
import com.eldercare.backend.admission.api.events.AdmissionHandoffNotice.Kind;
import com.eldercare.backend.admission.api.events.ContractSentForSignature;
import com.eldercare.backend.admission.api.events.DepositStatusChanged;
import com.eldercare.backend.admission.internal.application.domain.AdmissionApplication;
import com.eldercare.backend.admission.internal.application.persistence.AdmissionApplicationStore;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import com.eldercare.backend.resident.api.dto.ResidentStatus;
import com.eldercare.backend.resident.api.events.InitialAssessmentConfirmed;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Q-466 (004 FR-004c): thông báo tới lượt của BF-01 sau lệnh của vai trò trước. Chỉ khi người cao tuổi còn Đang tiếp nhận
 * và có lượt đăng ký mở (hợp đồng, phụ lục của người đang lưu trú không báo). Bước lập lượt đăng ký báo ngay trong lệnh
 * ({@link AdmissionApplicationService#create}).
 */
@Component
class AdmissionHandoffNotices {

    private final AdmissionApplicationStore store;
    private final ResidentApi residents;
    private final ApplicationEventPublisher events;
    private final BusinessTime time;

    AdmissionHandoffNotices(
            AdmissionApplicationStore store,
            ResidentApi residents,
            ApplicationEventPublisher events,
            BusinessTime time) {
        this.store = store;
        this.residents = residents;
        this.events = events;
        this.time = time;
    }

    @ApplicationModuleListener
    void onSent(ContractSentForSignature event) {
        if (event.depositRequired()) notify(Kind.DEPOSIT_NEEDED, event.residentId());
    }

    @ApplicationModuleListener
    void onAssessment(InitialAssessmentConfirmed event) {
        notify(Kind.ASSESSMENT_CONFIRMED, event.residentId());
    }

    @ApplicationModuleListener
    void onDeposit(DepositStatusChanged event) {
        if (event.status() == DepositStatus.SATISFIED) notify(Kind.DEPOSIT_SATISFIED, event.residentId());
    }

    private void notify(Kind kind, long residentId) {
        if (residents.status(residentId) != ResidentStatus.ADMISSION_IN_PROGRESS) return;
        store.findOpen(residentId).ifPresent(application -> publish(kind, application));
    }

    private void publish(Kind kind, AdmissionApplication application) {
        IdentityView identity = residents.identity(application.residentId());
        events.publishEvent(new AdmissionHandoffNotice(
                kind,
                application.residentId(),
                application.id(),
                identity.fullName() + " · " + identity.profileCode(),
                time.now()));
    }
}
