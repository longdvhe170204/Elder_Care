package com.eldercare.backend.admission.internal.contract.service;

import com.eldercare.backend.admission.api.dto.RepresentativeDetails;
import com.eldercare.backend.admission.api.spi.RepresentativePort;
import com.eldercare.backend.admission.internal.contract.domain.Contract;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent.ArrivalLine;
import com.eldercare.backend.admission.internal.contract.domain.ContractContent.ServiceLine;
import com.eldercare.backend.admission.internal.contract.persistence.ContractStore;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import com.eldercare.backend.roombedallocation.api.LocationStructureApi;
import com.eldercare.backend.roombedallocation.api.ResidentLocationApi;
import com.eldercare.backend.roombedallocation.api.dto.LocationView;
import com.eldercare.backend.roombedallocation.api.dto.RoomTypeRef;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** Gom số liệu cho bản hợp đồng PDF (Q-482): người đại diện, người cao tuổi, dịch vụ, giường. */
@Component
class ContractDocumentData {

    private static final String[] WEEKDAYS = {"Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ nhật"};

    private final ContractStore store;
    private final ResidentApi residents;
    private final ObjectProvider<RepresentativePort> representatives;
    private final ObjectProvider<ResidentLocationApi> locations;
    private final ObjectProvider<LocationStructureApi> structure;

    ContractDocumentData(
            ContractStore store,
            ResidentApi residents,
            ObjectProvider<RepresentativePort> representatives,
            ObjectProvider<ResidentLocationApi> locations,
            ObjectProvider<LocationStructureApi> structure) {
        this.store = store;
        this.residents = residents;
        this.representatives = representatives;
        this.locations = locations;
        this.structure = structure;
    }

    /** @param prices đơn giá áp dụng của từng dịch vụ (đơn giá riêng hoặc đơn giá tại ngày bắt đầu) */
    ContractDocument.Data of(Contract contract, Map<Long, BigDecimal> prices) {
        ContractContent c = contract.content();
        long residentId = contract.residentId();
        IdentityView identity = residents.identity(residentId);
        List<String> levelTasks = new ArrayList<>();
        List<ContractDocument.ServiceRow> rows = new ArrayList<>();
        for (ServiceLine line : c.services()) {
            var service = store.service(line.serviceId()).orElseThrow();
            var attributes = service.attributes();
            if (attributes.includedTasks() != null && attributes.careLevelCode() == c.careLevel()) {
                Arrays.stream(attributes.includedTasks().split("\\R"))
                        .map(String::strip)
                        .filter(task -> !task.isEmpty())
                        .forEach(levelTasks::add);
            }
            rows.add(new ContractDocument.ServiceRow(
                    service.name(),
                    attributes.unit(),
                    attributes.billingPeriod(),
                    prices.get(line.serviceId()),
                    line.quantity()));
        }
        RepresentativePort port = representatives.getIfAvailable();
        List<RepresentativeDetails> signers = port == null ? List.of() : port.activeRepresentatives(residentId);
        Optional<Long> bedId = Optional.ofNullable(c.bedId())
                .or(() -> Optional.ofNullable(locations.getIfAvailable())
                        .flatMap(api -> api.currentOrFutureAllocation(residentId))
                        .map(allocation -> allocation.bedId()));
        LocationStructureApi rooms = structure.getIfAvailable();
        String roomType = rooms == null
                ? null
                : bedId.flatMap(rooms::roomTypeOfBed).map(RoomTypeRef::name).orElse(null);
        String bedLocation = rooms == null
                ? null
                : bedId.flatMap(rooms::bed).map(ContractDocumentData::location).orElse(null);
        return new ContractDocument.Data(
                contract.contractNumber(),
                contract.signedDate(),
                signers,
                identity.fullName(),
                identity.profileCode(),
                residents.dateOfBirth(residentId).orElse(null),
                residents.gender(residentId).orElse(null),
                c.residenceType(),
                c.startDate(),
                c.endDate(),
                c.careLevel(),
                levelTasks,
                roomType,
                bedLocation,
                c.arrivalSchedule().stream().map(ContractDocumentData::arrival).toList(),
                rows,
                c.noDepositRequired() ? BigDecimal.ZERO : c.depositAmount(),
                c.bedHoldPolicy(),
                c.terminationCondition());
    }

    private static String location(LocationView view) {
        return (view.floorName() == null ? "" : view.floorName() + ", ") + "phòng " + view.roomName() + ", giường "
                + view.bedCode();
    }

    private static String arrival(ArrivalLine line) {
        String day = line.dayOfWeek() != null
                ? WEEKDAYS[line.dayOfWeek() - 1]
                : line.date().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        return day + " " + line.arrivalTime() + " - " + line.departureTime();
    }
}
