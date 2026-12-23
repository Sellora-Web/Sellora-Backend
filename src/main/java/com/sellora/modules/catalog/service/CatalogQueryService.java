package com.sellora.modules.catalog.service;

import com.sellora.modules.catalog.dto.CatalogDtos.ProductDto;

import java.util.List;
import java.util.Optional;

/**
 * Read-only catalog contract for Member 2 (cart/order) and Member 3 (AI chatbot grounding).
 */
public interface CatalogQueryService {

    record ProductGrounding(
            String storeId,
            String productId,
            String categoryId,
            String name,
            String publishedDescription,
            long priceMinor,
            String currency,
            String availability,
            int availableStock
    ) {
    }

    Optional<ProductDto> findSellableProduct(String storeId, String productId);

    List<ProductGrounding> listVisibleProductsForStore(String storeId);
}
