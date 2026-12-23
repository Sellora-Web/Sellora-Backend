package com.sellora.modules.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "categories")
public class CategoryEntity {

    @Id
    @Column(name = "id", length = 64, nullable = false)
    private String id;

    @Column(name = "store_id", length = 64, nullable = false)
    private String storeId;

    @Column(name = "name", length = 100, nullable = false)
    private String name;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CategoryEntity() {
    }

    public CategoryEntity(
            String id,
            String storeId,
            String name,
            String description,
            int sortOrder,
            boolean active,
            Instant now
    ) {
        this.id = id;
        this.storeId = storeId;
        this.name = name;
        this.description = description;
        this.sortOrder = sortOrder;
        this.active = active;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public String getId() { return id; }
    public String getStoreId() { return storeId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getSortOrder() { return sortOrder; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void edit(String name, String description, Integer sortOrder, Boolean active, Instant now) {
        if (name != null) this.name = name;
        if (description != null) this.description = description;
        if (sortOrder != null) this.sortOrder = sortOrder;
        if (active != null) this.active = active;
        this.updatedAt = now;
    }
}
