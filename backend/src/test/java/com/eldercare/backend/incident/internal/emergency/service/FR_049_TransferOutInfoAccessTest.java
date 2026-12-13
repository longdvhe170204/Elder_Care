package com.eldercare.backend.incident.internal.emergency.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.eldercare.backend.administration.account.api.AccountApi;
import com.eldercare.backend.administration.account.api.CurrentUser;
import com.eldercare.backend.administration.account.api.PermissionApi;
import com.eldercare.backend.administration.account.api.dto.PermissionBasis;
import com.eldercare.backend.administration.account.api.dto.PermissionResult;
import com.eldercare.backend.administration.auditlog.api.AuditLogApi;
import com.eldercare.backend.common.Role;
import com.eldercare.backend.common.error.PermissionDeniedException;
import com.eldercare.backend.common.file.FileApi;
import com.eldercare.backend.common.file.FileService;
import com.eldercare.backend.common.time.BusinessTime;
import com.eldercare.backend.incident.internal.emergency.domain.EmergencyCard;
import com.eldercare.backend.incident.internal.emergency.persistence.EmergencyStore;
import com.eldercare.backend.incident.internal.incident.domain.IncidentView;
import com.eldercare.backend.incident.internal.incident.persistence.IncidentProgressionStore;
import com.eldercare.backend.incident.internal.incident.persistence.IncidentStore;
import com.eldercare.backend.incident.internal.incident.service.IncidentProgressionService;
import com.eldercare.backend.resident.api.EndOfLifeWishApi;
import com.eldercare.backend.resident.api.ResidentStatusApi;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/** Thông tin chuyển viện (nguyện vọng, người liên hệ) chỉ cho người được xem bản tóm tắt chuyển viện (FR-049, FR-050). */
class FR_049_TransferOutInfoAccessTest {
    private final IncidentStore incidents = mock(IncidentStore.class);
    private final PermissionApi permissions = mock(PermissionApi.class);
    private final EndOfLifeWishApi wishes = mock(EndOfLifeWishApi.class);
    private final EmergencyCardService cards = mock(EmergencyCardService.class);
    private final CurrentUser user = mock(CurrentUser.class);
    private final TransferOutService service = new TransferOutService(
            incidents,
            mock(IncidentProgressionStore.class),
            mock(IncidentProgressionService.class),
            mock(EmergencyStore.class),
            cards,
            permissions,
            mock(ResidentStatusApi.class),
            wishes,
            mock(FileApi.class),
            mock(FileService.class),
            mock(EmergencyFacilityInfo.class),
            mock(AccountApi.class),
            mock(AuditLogApi.class),
            mock(BusinessTime.class),
            null,
            null,
            mock(ApplicationEventPublisher.class));

    @BeforeEach
    void incidentVisibleByMatrix() {
        var incident = mock(IncidentView.class);
        when(incident.residentId()).thenReturn(101L);
        when(incidents.view(41)).thenReturn(Optional.of(incident));
        when(permissions.hasPermission(any(), any(), any())).thenReturn(PermissionResult.allowed(PermissionBasis.ROLE));
        when(cards.build(anyLong(), any())).thenReturn(mock(EmergencyCard.class));
    }

    @Test
    void FR_049_staffOutsideCareMayNotReadWishesAndContacts() {
        for (var role : Set.of(Role.KITCHEN_STAFF, Role.OFFICE_STAFF, Role.CAREGIVER)) {
            when(user.roles()).thenReturn(Set.of(role));
            assertThatThrownBy(() -> service.info(41, user))
                    .as(role.name())
                    .isInstanceOf(PermissionDeniedException.class);
        }
        verifyNoInteractions(wishes, cards);
    }

    @Test
    void FR_049_careRolesAndManagerStillRead() {
        for (var role : Set.of(Role.DOCTOR, Role.NURSING_STAFF, Role.FLOOR_MANAGER, Role.NURSING_HOME_MANAGER)) {
            when(user.roles()).thenReturn(Set.of(role));
            assertThatCode(() -> service.info(41, user)).as(role.name()).doesNotThrowAnyException();
        }
    }
}
