package com.eldercare.backend.billing;

import static org.assertj.core.api.Assertions.*;

import com.eldercare.backend.administration.shared.api.ResidentModuleStateApi;
import com.eldercare.backend.admission.api.spi.FinalPeriodPort;
import com.eldercare.backend.billing.internal.period.persistence.CostStatementStore;
import com.eldercare.backend.common.error.BusinessException;
import com.eldercare.backend.resident.StatusTestBase;
import com.eldercare.backend.resident.api.dto.*;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 001 và 010 thật; các participant còn lại dùng fixture chung do chủ module khai báo. */
class FinalPeriodStatusIT extends StatusTestBase {
    @Autowired
    FinalPeriodPort finalPeriods;

    @Autowired
    CostStatementStore statements;

    @Autowired
    ResidentModuleStateApi states;

    @Test
    void FR_034a_realResidentCanEndAfterFinalizedPeriod() {
        long resident = residentIn(ResidentStatus.IN_RESIDENCE);
        user.set(office.user());
        long statement = inTransaction(() -> finalPeriods.createDraft(resident, time.today()));
        inTransaction(() -> {
            statements.finalizeStatement(statement, office.accountId(), time.now(), Map.of());
            return null;
        });
        assertThat(statusService
                        .endResidency(target(resident), reason(), noDetails())
                        .status())
                .isEqualTo(ResidentStatus.RESIDENCY_ENDED);
    }

    /** Q-541: điều kiện chi phí kỳ cuối không có ngoại lệ, ngoại lệ đã duyệt cũng không miễn được. */
    @Test
    void Q_541_approvedWaiverDoesNotWaiveFinalPeriodCosts() {
        long resident = residentIn(ResidentStatus.IN_RESIDENCE);
        user.set(office.user());
        inTransaction(() -> finalPeriods.createDraft(resident, time.today()));
        two.waive(new ConditionWaiver(501L, java.util.Set.of("END_A_COSTS")));
        assertThatThrownBy(() -> statusService.endResidency(target(resident), reason(), noDetails()))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat((java.util.List<?>) e.properties().get("unmetConditions"))
                                .map(Condition.class::cast)
                                .filteredOn(c -> c.code().equals("END_A_COSTS"))
                                .singleElement()
                                .satisfies(c -> assertThat(c.waivable()).isFalse()));
    }
}
