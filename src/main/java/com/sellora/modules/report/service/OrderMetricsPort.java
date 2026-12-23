package com.sellora.modules.report.service;

import com.sellora.modules.report.dto.ReportDtos.TopProductMetricDto;
import com.sellora.modules.report.dto.ReportDtos.TopStoreMetricDto;

import java.time.Instant;
import java.util.List;

/**
 * Integration port implemented by Member 2 once the orders module and schema are ready.
 */
public interface OrderMetricsPort {

    record SellerOrderMetrics(
            long totalRevenueMinor,
            long totalOrders,
            long completedOrders,
            long cancelledOrders,
            List<TopProductMetricDto> topProducts
    ) {
    }

    record PlatformOrderMetrics(
            long totalOrders,
            long totalGmvMinor,
            List<TopStoreMetricDto> topStores
    ) {
    }

    SellerOrderMetrics sellerMetrics(String storeId, Instant from, Instant to);

    PlatformOrderMetrics platformMetrics(Instant from, Instant to);
}
