package com.sellora.modules.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "modifier_groups")
public class ModifierGroupEntity {

    @Id
    @Column(name = "id", length = 64, nullable = false)
    private String id;

    @Column(name = "store_id", length = 64, nullable = false)
    private String storeId;

    @Column(name = "name", length = 80, nullable = false)
    private String name;

    @Column(name = "selection_type", length = 20, nullable = false)
    private String selectionType;

    @Column(name = "min_select", nullable = false)
    private int minSelect;

    @Column(name = "max_select", nullable = false)
    private int maxSelect;

    @Column(name = "required", nullable = false)
    private boolean required;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected ModifierGroupEntity() {
    }

    public ModifierGroupEntity(
            String id,
            String storeId,
            String name,
            String selectionType,
            int minSelect,
            int maxSelect,
            boolean required,
            int sortOrder
    ) {
        this.id = id;
        this.storeId = storeId;
        this.name = name;
        this.selectionType = selectionType;
        this.minSelect = minSelect;
        this.maxSelect = maxSelect;
        this.required = required;
        this.sortOrder = sortOrder;
    }

    public String getId() { return id; }
    public String getStoreId() { return storeId; }
    public String getName() { return name; }
    public String getSelectionType() { return selectionType; }
    public int getMinSelect() { return minSelect; }
    public int getMaxSelect() { return maxSelect; }
    public boolean isRequired() { return required; }
    public int getSortOrder() { return sortOrder; }
}
