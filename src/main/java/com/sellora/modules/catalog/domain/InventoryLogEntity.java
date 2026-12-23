package com.sellora.modules.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "inventory_logs")
public class InventoryLogEntity {

    public static final String REASON_MANUAL_ADJUST = "manual_adjust";
    public static final String REASON_ORDER_RESERVE = "order_reserve";
    public static final String REASON_ORDER_RELEASE = "order_release";
    public static final String REASON_ORDER_COMMIT = "order_commit";

    @Id
    @Column(name = "id", length = 64, nullable = false)
    private String id;

    @Column(name = "product_id", length = 64, nullable = false)
    private String productId;

    @Column(name = "actor_user_id", length = 64)
    private String actorUserId;

    @Column(name = "delta_quantity", nullable = false)
    private int deltaQuantity;

    @Column(name = "balance_after", nullable = false)
    private int balanceAfter;

    @Column(name = "reason", length = 32, nullable = false)
    private String reason;

    @Column(name = "reference_id", length = 64)
    private String referenceId;

    @Column(name = "note", length = 255)
    private String note;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected InventoryLogEntity() {
    }

    public InventoryLogEntity(
            String id,
            String productId,
            String actorUserId,
            int deltaQuantity,
            int balanceAfter,
            String reason,
            String referenceId,
            String note,
            Instant createdAt
    ) {
        this.id = id;
        this.productId = productId;
        this.actorUserId = actorUserId;
        this.deltaQuantity = deltaQuantity;
        this.balanceAfter = balanceAfter;
        this.reason = reason;
        this.referenceId = referenceId;
        this.note = note;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getProductId() { return productId; }
    public String getActorUserId() { return actorUserId; }
    public int getDeltaQuantity() { return deltaQuantity; }
    public int getBalanceAfter() { return balanceAfter; }
    public String getReason() { return reason; }
    public String getReferenceId() { return referenceId; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
}
