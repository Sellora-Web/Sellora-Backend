package com.sellora.modules.store.service;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Public read-only contract exposed to catalog, storefront, cart, order and chatbot modules.
 */
public interface StoreQueryService {

    record StoreSnapshot(
            String storeId,
            String name,
            String status,
            boolean isOpenNow,
            double latitude,
            double longitude,
            BigDecimal maxDeliveryRadiusKm,
            long baseDeliveryFeeMinor,
            long perKmFeeMinor,
            long minOrderAmountMinor,
            String currency,
            String deliveryMode,
            String publicPolicy
    ) {
    }

    Optional<StoreSnapshot> findStore(String storeId);

    boolean isActiveStore(String storeId);

    boolean hasActiveStoreAccess(String userId, String storeId);
}
