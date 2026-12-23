package com.sellora.modules.report.service;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * Safe empty metrics provider until Member 2 integrates the orders table.
 */
@Component
public class DefaultOrderMetricsPort implements OrderMetricsPort {

    @Override
    public SellerOrderMetrics sellerMetrics(String storeId, Instant from, Instant to) {
        return new SellerOrderMetrics(0, 0, 0, 0, List.of());
    }

    @Override
    public PlatformOrderMetrics platformMetrics(Instant from, Instant to) {
        return new PlatformOrderMetrics(0, 0, List.of());
    }
}
