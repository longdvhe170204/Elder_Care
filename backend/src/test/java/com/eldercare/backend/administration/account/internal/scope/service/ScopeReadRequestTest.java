package com.eldercare.backend.administration.account.internal.scope.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.account.api.spi.AssignmentApi;
import com.eldercare.backend.administration.account.api.spi.BedAllocationApi;
import com.eldercare.backend.administration.account.api.spi.DutyApi;
import com.eldercare.backend.administration.account.api.spi.FamilyRelationshipApi;
import com.eldercare.backend.administration.account.api.spi.ResidencyEndApi;
import com.eldercare.backend.administration.account.internal.permission.service.RolePermissionCalculator;
import com.eldercare.backend.administration.account.internal.persistence.AccountStore;
import com.eldercare.backend.administration.parameter.api.ParameterApi;
import com.eldercare.backend.administration.parameter.api.dto.*;
import com.eldercare.backend.common.time.BusinessTime;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.databind.json.JsonMapper;

/**
 * FR-029, FR-031: kiểm phạm vi cho từng dòng của danh sách. Trong một yêu cầu đọc (GET) mốc "bây giờ" lấy một lần và
 * người cao tuổi trên chuyến của nhân viên tra một lần (đo 2026-12-02: Điều dưỡng {@code GET /residents} 2 hồ sơ, 25 lần
 * tra chuyến, mỗi lần một transaction, 25 lần đọc phân bổ ở các mốc lệch vài mili giây); yêu cầu kế tiếp tra lại (FR-033).
 */
class ScopeReadRequestTest {
    private final BedAllocationApi beds = mock(BedAllocationApi.class);
    private final DutyApi duties = mock(DutyApi.class);
    private final CurrentUser nurse = mock(CurrentUser.class);
    private final ScopeService scope;

    ScopeReadRequestTest() {
        var parameters = mock(ParameterApi.class);
        when(parameters.read(ParameterCode.CFG_M15_07))
                .thenReturn(new ParameterValue(
                        ParameterCode.CFG_M15_07,
                        ParameterKind.DURATION,
                        JsonMapper.builder().build().readTree("{\"value\":2,\"unit\":\"HOURS\"}")));
        var beans = new StaticListableBeanFactory(Map.of("beds", beds, "duties", duties));
        var time = new BusinessTime(Clock.systemUTC());
        scope = new ScopeService(
                time,
                new ActiveAssignments(
                        new StaticListableBeanFactory().getBeanProvider(AssignmentApi.class),
                        beans.getBeanProvider(BedAllocationApi.class),
                        parameters),
                mock(RolePermissionCalculator.class),
                mock(AccountStore.class),
                beans.getBeanProvider(BedAllocationApi.class),
                beans.getBeanProvider(DutyApi.class),
                new StaticListableBeanFactory().getBeanProvider(FamilyRelationshipApi.class),
                new StaticListableBeanFactory().getBeanProvider(ResidencyEndApi.class),
                parameters);
        when(nurse.staffId()).thenReturn(Optional.of(7L));
        when(nurse.familyMemberId()).thenReturn(Optional.empty());
        when(nurse.residentId()).thenReturn(Optional.empty());
        when(duties.tripResidents(7L)).thenReturn(List.of());
        when(beds.openAt(anyLong(), any())).thenReturn(Optional.empty());
        when(beds.dayCareFloorAt(anyLong(), any())).thenReturn(Optional.empty());
    }

    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    private static void request(String method) {
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(new MockHttpServletRequest(method, "/api/v1/residents")));
    }

    private boolean check(long resident) {
        return scope.inScope(nurse, new Target("M01.RESIDENT", Long.toString(resident), resident, null));
    }

    @Test
    void FR_033_readRequest_oneNowAndOneTripLookup_nextRequestLooksAgain() throws Exception {
        var instants = new ArrayList<Instant>();
        when(beds.openAt(anyLong(), any())).thenAnswer(i -> {
            instants.add(i.getArgument(1));
            return Optional.empty();
        });
        request("GET");
        check(1);
        Thread.sleep(2);
        check(2);
        check(1);
        assertThat(instants).hasSize(3).allMatch(instants.getFirst()::equals);
        verify(duties, times(1)).tripResidents(7L);

        request("GET");
        Thread.sleep(2);
        check(1);
        assertThat(instants.getLast()).isAfter(instants.getFirst());
        verify(duties, times(2)).tripResidents(7L);

        request("POST");
        check(1);
        check(2);
        verify(duties, times(4)).tripResidents(7L);
    }
}
