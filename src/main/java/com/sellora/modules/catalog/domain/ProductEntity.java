package com.sellora.modules.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "products")
public class ProductEntity {

    @Id
    @Column(name = "id", length = 64, nullable = false)
    private String id;

    @Column(name = "store_id", length = 64, nullable = false)
    private String storeId;

    @Column(name = "category_id", length = 64, nullable = false)
    private String categoryId;

    @Column(name = "name", length = 150, nullable = false)
    private String name;

    @Column(name = "published_description", columnDefinition = "TEXT")
    private String publishedDescription;

    @Column(name = "image_url", columnDefinition = "TEXT")
    private String imageUrl;

    @Column(name = "price_minor", nullable = false)
    private long priceMinor;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "currency", length = 3, nullable = false)
    private String currency;

    @Column(name = "stock_quantity", nullable = false)
    private int stockQuantity;

    @Column(name = "reserved_quantity", nullable = false)
    private int reservedQuantity;

    @Column(name = "low_stock_threshold", nullable = false)
    private int lowStockThreshold;

    @Column(name = "allow_note", nullable = false)
    private boolean allowNote;

    @Column(name = "availability", length = 20, nullable = false)
    private String availability;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProductEntity() {
    }

    public ProductEntity(
            String id,
            String storeId,
            String categoryId,
            String name,
            String publishedDescription,
            String imageUrl,
            long priceMinor,
            String currency,
            int stockQuantity,
            int lowStockThreshold,
            boolean allowNote,
            String availability,
            int sortOrder,
            Instant now
    ) {
        this.id = id;
        this.storeId = storeId;
        this.categoryId = categoryId;
        this.name = name;
        this.publishedDescription = publishedDescription;
        this.imageUrl = imageUrl;
        this.priceMinor = priceMinor;
        this.currency = currency;
        this.stockQuantity = stockQuantity;
        this.reservedQuantity = 0;
        this.lowStockThreshold = lowStockThreshold;
        this.allowNote = allowNote;
        this.availability = availability;
        this.sortOrder = sortOrder;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public String getId() { return id; }
    public String getStoreId() { return storeId; }
    public String getCategoryId() { return categoryId; }
    public String getName() { return name; }
    public String getPublishedDescription() { return publishedDescription; }
    public String getImageUrl() { return imageUrl; }
    public long getPriceMinor() { return priceMinor; }
    public String getCurrency() { return currency; }
    public int getStockQuantity() { return stockQuantity; }
    public int getReservedQuantity() { return reservedQuantity; }
    public int getAvailableStock() { return Math.max(0, stockQuantity - reservedQuantity); }
    public int getLowStockThreshold() { return lowStockThreshold; }
    public boolean isAllowNote() { return allowNote; }
    public String getAvailability() { return availability; }
    public int getSortOrder() { return sortOrder; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void updateDetails(
            String categoryId,
            String name,
            String publishedDescription,
            String imageUrl,
            Long priceMinor,
            Integer lowStockThreshold,
            Boolean allowNote,
            String availability,
            Integer sortOrder,
            Instant now
    ) {
        if (categoryId != null) this.categoryId = categoryId;
        if (name != null) this.name = name;
        if (publishedDescription != null) this.publishedDescription = publishedDescription;
        if (imageUrl != null) this.imageUrl = imageUrl;
        if (priceMinor != null) this.priceMinor = priceMinor;
        if (lowStockThreshold != null) this.lowStockThreshold = lowStockThreshold;
        if (allowNote != null) this.allowNote = allowNote;
        if (availability != null) this.availability = availability;
        if (sortOrder != null) this.sortOrder = sortOrder;
        this.updatedAt = now;
    }

    public void applyInventory(int stockQuantity, String availability, Integer lowStockThreshold, Instant now) {
        this.stockQuantity = stockQuantity;
        if (availability != null) this.availability = availability;
        if (lowStockThreshold != null) this.lowStockThreshold = lowStockThreshold;
        this.updatedAt = now;
    }

    public void archive(Instant now) {
        this.availability = "archived";
        this.updatedAt = now;
    }
}
