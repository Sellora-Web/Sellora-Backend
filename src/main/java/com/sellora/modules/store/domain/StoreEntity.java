package com.sellora.modules.store.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "stores")
public class StoreEntity {

    @Id
    @Column(name = "id", length = 64, nullable = false)
    private String id;

    @Column(name = "name", length = 120, nullable = false)
    private String name;

    @Column(name = "slug", length = 150, nullable = false, unique = true)
    private String slug;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "public_policy", columnDefinition = "TEXT")
    private String publicPolicy;

    @Column(name = "logo_url", columnDefinition = "TEXT")
    private String logoUrl;

    @Column(name = "banner_url", columnDefinition = "TEXT")
    private String bannerUrl;

    @Column(name = "phone", length = 20, nullable = false)
    private String phone;

    @Column(name = "address_line", length = 300, nullable = false)
    private String addressLine;

    @Column(name = "latitude", nullable = false)
    private double latitude;

    @Column(name = "longitude", nullable = false)
    private double longitude;

    @Column(name = "max_delivery_radius_km", precision = 5, scale = 2, nullable = false)
    private BigDecimal maxDeliveryRadiusKm;

    @Column(name = "base_delivery_fee_minor", nullable = false)
    private long baseDeliveryFeeMinor;

    @Column(name = "per_km_fee_minor", nullable = false)
    private long perKmFeeMinor;

    @Column(name = "min_order_amount_minor", nullable = false)
    private long minOrderAmountMinor;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "currency", length = 3, nullable = false)
    private String currency;

    @Column(name = "delivery_mode", length = 20, nullable = false)
    private String deliveryMode;

    @Column(name = "timezone", length = 64, nullable = false)
    private String timezone;

    @Column(name = "temporarily_closed", nullable = false)
    private boolean temporarilyClosed;

    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @Column(name = "status_reason", length = 500)
    private String statusReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected StoreEntity() {
    }

    public StoreEntity(
            String id,
            String name,
            String slug,
            String description,
            String publicPolicy,
            String logoUrl,
            String bannerUrl,
            String phone,
            String addressLine,
            double latitude,
            double longitude,
            BigDecimal maxDeliveryRadiusKm,
            long baseDeliveryFeeMinor,
            long perKmFeeMinor,
            long minOrderAmountMinor,
            String currency,
            String deliveryMode,
            String timezone,
            Instant now
    ) {
        this.id = id;
        this.name = name;
        this.slug = slug;
        this.description = description;
        this.publicPolicy = publicPolicy;
        this.logoUrl = logoUrl;
        this.bannerUrl = bannerUrl;
        this.phone = phone;
        this.addressLine = addressLine;
        this.latitude = latitude;
        this.longitude = longitude;
        this.maxDeliveryRadiusKm = maxDeliveryRadiusKm;
        this.baseDeliveryFeeMinor = baseDeliveryFeeMinor;
        this.perKmFeeMinor = perKmFeeMinor;
        this.minOrderAmountMinor = minOrderAmountMinor;
        this.currency = currency;
        this.deliveryMode = deliveryMode;
        this.timezone = timezone;
        this.temporarilyClosed = false;
        this.status = "active";
        this.createdAt = now;
        this.updatedAt = now;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public String getDescription() { return description; }
    public String getPublicPolicy() { return publicPolicy; }
    public String getLogoUrl() { return logoUrl; }
    public String getBannerUrl() { return bannerUrl; }
    public String getPhone() { return phone; }
    public String getAddressLine() { return addressLine; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public BigDecimal getMaxDeliveryRadiusKm() { return maxDeliveryRadiusKm; }
    public long getBaseDeliveryFeeMinor() { return baseDeliveryFeeMinor; }
    public long getPerKmFeeMinor() { return perKmFeeMinor; }
    public long getMinOrderAmountMinor() { return minOrderAmountMinor; }
    public String getCurrency() { return currency; }
    public String getDeliveryMode() { return deliveryMode; }
    public String getTimezone() { return timezone; }
    public boolean isTemporarilyClosed() { return temporarilyClosed; }
    public String getStatus() { return status; }
    public String getStatusReason() { return statusReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void updateDetails(
            String name,
            String description,
            String publicPolicy,
            String logoUrl,
            String bannerUrl,
            String phone,
            String addressLine,
            Double latitude,
            Double longitude,
            BigDecimal maxDeliveryRadiusKm,
            Long baseDeliveryFeeMinor,
            Long perKmFeeMinor,
            Long minOrderAmountMinor,
            String deliveryMode,
            Boolean temporarilyClosed,
            Instant now
    ) {
        if (name != null) this.name = name;
        if (description != null) this.description = description;
        if (publicPolicy != null) this.publicPolicy = publicPolicy;
        if (logoUrl != null) this.logoUrl = logoUrl;
        if (bannerUrl != null) this.bannerUrl = bannerUrl;
        if (phone != null) this.phone = phone;
        if (addressLine != null) this.addressLine = addressLine;
        if (latitude != null) this.latitude = latitude;
        if (longitude != null) this.longitude = longitude;
        if (maxDeliveryRadiusKm != null) this.maxDeliveryRadiusKm = maxDeliveryRadiusKm;
        if (baseDeliveryFeeMinor != null) this.baseDeliveryFeeMinor = baseDeliveryFeeMinor;
        if (perKmFeeMinor != null) this.perKmFeeMinor = perKmFeeMinor;
        if (minOrderAmountMinor != null) this.minOrderAmountMinor = minOrderAmountMinor;
        if (deliveryMode != null) this.deliveryMode = deliveryMode;
        if (temporarilyClosed != null) this.temporarilyClosed = temporarilyClosed;
        this.updatedAt = now;
    }

    public void setTimezone(String timezone, Instant now) {
        this.timezone = timezone;
        this.updatedAt = now;
    }

    public void updateStatus(String status, String reason, Instant now) {
        this.status = status;
        this.statusReason = reason;
        this.updatedAt = now;
    }
}
