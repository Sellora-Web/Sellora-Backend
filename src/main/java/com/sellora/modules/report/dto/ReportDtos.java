package com.sellora.modules.report.dto;

import java.time.Instant;
import java.util.List;

public final class ReportDtos {
    private ReportDtos() {
    }

    public record TopProductMetricDto(
            String productId,
            String name,
            long unitsSold,
            long revenueMinor
    ) {
    }

    public record TopStoreMetricDto(
            String storeId,
            String name,
            long ordersCount,
            long gmvMinor
    ) {
    }

    public record SellerDashboardDto(
            String storeId,
            Instant from,
            Instant to,
            String currency,
            long totalRevenueMinor,
            long totalOrders,
            long completedOrders,
            long cancelledOrders,
            long lowStockProducts,
            List<TopProductMetricDto> topProducts
    ) {
    }

    public record AdminDashboardDto(
            Instant from,
            Instant to,
            String currency,
            long totalUsers,
            long totalStores,
            long suspendedStores,
            long activeStores,
            long totalOrders,
            long totalGmvMinor,
            List<TopStoreMetricDto> topStores
    ) {
    }
}
