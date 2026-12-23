package com.sellora.modules.catalog.service;

import java.util.List;

/**
 * Atomic inventory contract for Member 2 checkout and Member 3 10-minute QR expiry scheduler.
 */
public interface InventoryService {

    record StockItemRequest(String storeId, String productId, int quantity) {
    }

    /**
     * Atomically reserves stock for an unpaid order (fails with 409 if any line lacks available stock).
     */
    void reserveStock(String orderId, List<StockItemRequest> items);

    /**
     * Idempotently releases stock previously reserved for an order (e.g. QR expired or order cancelled).
     */
    void releaseStock(String orderId, List<StockItemRequest> items);

    /**
     * Idempotently commits reserved stock when payment succeeds or COD order is confirmed.
     */
    void commitStock(String orderId, List<StockItemRequest> items);
}
