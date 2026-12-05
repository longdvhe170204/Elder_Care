package com.eldercare.backend.belongings.internal.belonging.service;

import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.administration.shared.api.CatalogApi;
import com.eldercare.backend.belongings.api.dto.BelongingView;
import com.eldercare.backend.belongings.internal.belonging.persistence.BelongingStore;
import com.eldercare.backend.belongings.internal.catalog.domain.BelongingCatalogs;
import com.eldercare.backend.common.error.NotFoundException;
import com.eldercare.backend.family.api.FamilyRightsApi;
import com.eldercare.backend.family.api.dto.FamilyMemberView;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Phiếu trả đồ, giấy đồng ý tự giữ PDF để in, ký (013 FR-034, Q-503); cùng quyền xem đồ gửi của người cao tuổi. */
@Service
public class BelongingDocuments {

    private final BelongingStore belongings;
    private final BelongingQueries queries;
    private final CatalogApi catalogs;
    private final ResidentApi residents;
    private final FamilyRightsApi family;

    BelongingDocuments(
            BelongingStore belongings,
            BelongingQueries queries,
            CatalogApi catalogs,
            ResidentApi residents,
            FamilyRightsApi family) {
        this.belongings = belongings;
        this.queries = queries;
        this.catalogs = catalogs;
        this.residents = residents;
        this.family = family;
    }

    /** Phiếu trả cho các đồ đã chọn; đồ không có hoặc không thuộc người cao tuổi thì 404. */
    @RequiresPermission(function = Function.BELONGINGS, operation = Operation.VIEW)
    @Transactional(readOnly = true)
    public byte[] returnForm(Target resident, List<Long> belongingIds) {
        long residentId = resident.residentId();
        if (belongingIds == null || belongingIds.isEmpty()) {
            throw new NotFoundException();
        }
        List<BelongingDocumentPdf.Item> items = new LinkedHashSet<>(belongingIds)
                .stream()
                        .map(id -> belongings
                                .find(id)
                                .filter(b -> b.residentId() == residentId)
                                .orElseThrow(NotFoundException::new))
                        .map(this::item)
                        .toList();
        IdentityView who = residents.identity(residentId);
        return BelongingDocumentPdf.returnForm(who.fullName(), who.profileCode(), items);
    }

    /** Giấy đồng ý tự giữ một đồ, in sẵn người đại diện Hiệu lực; không xem được đồ thì 404. */
    @Transactional(readOnly = true)
    public byte[] consentForm(long belongingId) {
        BelongingView b = belongings.find(belongingId).orElseThrow(NotFoundException::new);
        if (!queries.canView(belongingId, b.residentId())) {
            throw new NotFoundException();
        }
        IdentityView who = residents.identity(b.residentId());
        List<String> representatives = family.representatives(b.residentId()).stream()
                .map(FamilyMemberView::fullName)
                .toList();
        return BelongingDocumentPdf.consentForm(who.fullName(), who.profileCode(), item(b), representatives);
    }

    private BelongingDocumentPdf.Item item(BelongingView b) {
        String type =
                catalogs.require(BelongingCatalogs.BELONGING_TYPE, b.typeId()).name();
        String condition = b.conditionLevelId() == null
                ? ""
                : catalogs.require(BelongingCatalogs.CONDITION_LEVEL, b.conditionLevelId())
                        .name();
        return new BelongingDocumentPdf.Item(
                b.description(), type, BelongingDocumentPdf.amount(b.quantity(), b.cashAmount(), b.unit()), condition);
    }
}
