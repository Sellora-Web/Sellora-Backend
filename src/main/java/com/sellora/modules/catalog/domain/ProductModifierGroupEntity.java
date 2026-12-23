package com.sellora.modules.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "product_modifier_groups")
@IdClass(ProductModifierGroupEntity.ProductModifierGroupId.class)
public class ProductModifierGroupEntity {

    @Id
    @Column(name = "product_id", length = 64, nullable = false)
    private String productId;

    @Id
    @Column(name = "modifier_group_id", length = 64, nullable = false)
    private String modifierGroupId;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected ProductModifierGroupEntity() {
    }

    public ProductModifierGroupEntity(String productId, String modifierGroupId, int sortOrder) {
        this.productId = productId;
        this.modifierGroupId = modifierGroupId;
        this.sortOrder = sortOrder;
    }

    public String getProductId() { return productId; }
    public String getModifierGroupId() { return modifierGroupId; }
    public int getSortOrder() { return sortOrder; }

    public static class ProductModifierGroupId implements Serializable {
        private String productId;
        private String modifierGroupId;

        public ProductModifierGroupId() {
        }

        public ProductModifierGroupId(String productId, String modifierGroupId) {
            this.productId = productId;
            this.modifierGroupId = modifierGroupId;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ProductModifierGroupId that)) return false;
            return Objects.equals(productId, that.productId)
                    && Objects.equals(modifierGroupId, that.modifierGroupId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(productId, modifierGroupId);
        }
    }
}
