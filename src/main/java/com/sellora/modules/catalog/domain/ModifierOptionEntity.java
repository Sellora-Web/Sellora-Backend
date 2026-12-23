package com.sellora.modules.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "modifier_options")
public class ModifierOptionEntity {

    @Id
    @Column(name = "id", length = 64, nullable = false)
    private String id;

    @Column(name = "modifier_group_id", length = 64, nullable = false)
    private String modifierGroupId;

    @Column(name = "name", length = 80, nullable = false)
    private String name;

    @Column(name = "price_delta_minor", nullable = false)
    private long priceDeltaMinor;

    @Column(name = "available", nullable = false)
    private boolean available;

    @Column(name = "is_default", nullable = false)
    private boolean isDefault;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected ModifierOptionEntity() {
    }

    public ModifierOptionEntity(
            String id,
            String modifierGroupId,
            String name,
            long priceDeltaMinor,
            boolean available,
            boolean isDefault,
            int sortOrder
    ) {
        this.id = id;
        this.modifierGroupId = modifierGroupId;
        this.name = name;
        this.priceDeltaMinor = priceDeltaMinor;
        this.available = available;
        this.isDefault = isDefault;
        this.sortOrder = sortOrder;
    }

    public String getId() { return id; }
    public String getModifierGroupId() { return modifierGroupId; }
    public String getName() { return name; }
    public long getPriceDeltaMinor() { return priceDeltaMinor; }
    public boolean isAvailable() { return available; }
    public boolean isDefault() { return isDefault; }
    public int getSortOrder() { return sortOrder; }
}
