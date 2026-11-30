package com.eldercare.backend.roombedallocation.internal.structure.domain;

import com.eldercare.backend.common.data.CatalogBase;
import com.eldercare.backend.common.data.DataGroup;
import com.eldercare.backend.roombedallocation.api.spi.CareLevelCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/** T014/FR-001–FR-007: dữ liệu danh mục Floor; quyền và tham chiếu kiểm ở service. */
@Entity
@Table(name = "floor")
@DataGroup(DataGroup.Group.CATALOG)
public class Floor extends CatalogBase {
    @Column(name = "area_id")
    private long areaId;

    @Column(name = "code")
    private String code;

    @Column(name = "building_name")
    private String buildingName;

    /** Q-480: mức chăm sóc của tầng; null chỉ ở tầng có sẵn chưa được gắn mức (V003_96). */
    @Enumerated(EnumType.STRING)
    @Column(name = "care_level")
    private CareLevelCode careLevel;

    protected Floor() {}

    public Floor(long areaId, String code, String name, String buildingName, CareLevelCode careLevel) {
        super(name);
        this.areaId = areaId;
        this.code = code;
        this.buildingName = buildingName;
        this.careLevel = careLevel;
    }

    public long areaId() {
        return areaId;
    }

    public String code() {
        return code;
    }

    public String buildingName() {
        return buildingName;
    }

    public CareLevelCode careLevel() {
        return careLevel;
    }

    public void revise(long areaId, String code, String name, String buildingName, CareLevelCode careLevel) {
        this.areaId = areaId;
        this.code = code;
        this.buildingName = buildingName;
        this.careLevel = careLevel;
        rename(name);
    }
}
