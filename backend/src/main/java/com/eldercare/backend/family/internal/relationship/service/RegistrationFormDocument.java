package com.eldercare.backend.family.internal.relationship.service;

import com.eldercare.backend.administration.account.api.RequiresPermission;
import com.eldercare.backend.administration.account.api.dto.Function;
import com.eldercare.backend.administration.account.api.dto.Operation;
import com.eldercare.backend.administration.account.api.dto.Target;
import com.eldercare.backend.family.internal.relationship.domain.FamilyMember;
import com.eldercare.backend.family.internal.relationship.domain.FamilyRelationship;
import com.eldercare.backend.family.internal.relationship.persistence.FamilyRelationshipStore;
import com.eldercare.backend.resident.api.ResidentApi;
import com.eldercare.backend.resident.api.dto.IdentityView;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Mẫu phiếu đăng ký người thân PDF (012 FR-087, Q-504); cùng quyền ghi phiếu đăng ký (FR-008). */
@Service
public class RegistrationFormDocument {

    private final FamilyRelationshipStore store;
    private final ResidentApi residents;

    RegistrationFormDocument(FamilyRelationshipStore store, ResidentApi residents) {
        this.store = store;
        this.residents = residents;
    }

    @RequiresPermission(function = Function.FAMILY_MEMBER_PERMISSION, operation = Operation.CREATE)
    @Transactional(readOnly = true)
    public byte[] form(Target target) {
        long residentId = target.residentId();
        List<FamilyRelationship> active = store.ofResident(residentId).stream()
                .filter(FamilyRelationship::active)
                .sorted(Comparator.comparingInt(FamilyRelationship::contactOrder))
                .toList();
        List<RegistrationFormPdf.Line> lines = active.stream()
                .map(r -> {
                    FamilyMember m = store.familyMember(r.familyMemberId()).orElseThrow();
                    return new RegistrationFormPdf.Line(
                            m.fullName(), r.relationship(), m.phoneNumber(), r.representative());
                })
                .toList();
        List<String> representatives = lines.stream()
                .filter(RegistrationFormPdf.Line::representative)
                .map(RegistrationFormPdf.Line::fullName)
                .toList();
        IdentityView who = residents.identity(residentId);
        return RegistrationFormPdf.form(who.fullName(), who.profileCode(), lines, representatives);
    }
}
