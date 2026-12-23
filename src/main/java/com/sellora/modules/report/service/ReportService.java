package com.sellora.modules.report.service;

import com.sellora.common.ApiException;
import com.sellora.common.ErrorResponse.FieldErrorItem;
import com.sellora.modules.report.dto.ReportDtos.AdminDashboardDto;
import com.sellora.modules.report.dto.ReportDtos.SellerDashboardDto;
import com.sellora.modules.store.service.StoreQueryService;
import com.sellora.modules.store.service.StoreQueryService.StoreSnapshot;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class ReportService {

    private final JdbcTemplate jdbcTemplate;
    private final StoreQueryService storeQueryService;
    private final OrderMetricsPort orderMetricsPort;
    private final XlsxReportBuilder xlsxReportBuilder;

    public ReportService(
            JdbcTemplate jdbcTemplate,
            StoreQueryService storeQueryService,
            OrderMetricsPort orderMetricsPort,
            XlsxReportBuilder xlsxReportBuilder
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.storeQueryService = storeQueryService;
        this.orderMetricsPort = orderMetricsPort;
        this.xlsxReportBuilder = xlsxReportBuilder;
    }

    @Transactional(readOnly = true)
    public SellerDashboardDto getSellerDashboard(String userId, String storeId, Instant from, Instant to) {
        validateRange(from, to);
        StoreSnapshot store = requireSellerStore(userId, storeId);
        long lowStock = countLong("""
                SELECT COUNT(*) FROM products
                WHERE store_id = ? AND availability <> 'archived'
                  AND (stock_quantity - reserved_quantity) <= low_stock_threshold
                """, storeId);
        var orderMetrics = orderMetricsPort.sellerMetrics(storeId, from, to);

        return new SellerDashboardDto(
                storeId,
                from,
                to,
                store.currency(),
                orderMetrics.totalRevenueMinor(),
                orderMetrics.totalOrders(),
                orderMetrics.completedOrders(),
                orderMetrics.cancelledOrders(),
                lowStock,
                orderMetrics.topProducts()
        );
    }

    @Transactional(readOnly = true)
    public AdminDashboardDto getAdminDashboard(Instant from, Instant to) {
        validateRange(from, to);
        long totalUsers = countLong("SELECT COUNT(*) FROM users");
        long totalStores = countLong("SELECT COUNT(*) FROM stores");
        long activeStores = countLong("SELECT COUNT(*) FROM stores WHERE status = 'active'");
        long suspendedStores = countLong("SELECT COUNT(*) FROM stores WHERE status = 'suspended'");
        var orderMetrics = orderMetricsPort.platformMetrics(from, to);

        return new AdminDashboardDto(
                from,
                to,
                "VND",
                totalUsers,
                totalStores,
                suspendedStores,
                activeStores,
                orderMetrics.totalOrders(),
                orderMetrics.totalGmvMinor(),
                orderMetrics.topStores()
        );
    }

    @Transactional(readOnly = true)
    public byte[] exportSellerReport(String userId, String storeId, String type, Instant from, Instant to) {
        validateRange(from, to);
        StoreSnapshot store = requireSellerStore(userId, storeId);
        return switch (type) {
            case "inventory" -> {
                List<List<Object>> rows = jdbcTemplate.query("""
                        SELECT id, name, availability, stock_quantity, reserved_quantity,
                               (stock_quantity - reserved_quantity) AS available_stock,
                               low_stock_threshold, price_minor, currency
                        FROM products
                        WHERE store_id = ? AND availability <> 'archived'
                        ORDER BY sort_order ASC, name ASC
                        """, (rs, i) -> List.of(
                        rs.getString("id"),
                        rs.getString("name"),
                        rs.getString("availability"),
                        rs.getInt("stock_quantity"),
                        rs.getInt("reserved_quantity"),
                        rs.getInt("available_stock"),
                        rs.getInt("low_stock_threshold"),
                        rs.getLong("price_minor"),
                        rs.getString("currency")
                ), storeId);
                yield xlsxReportBuilder.buildWorkbook(
                        "Inventory",
                        List.of("Product ID", "Name", "Availability", "Stock", "Reserved", "Available", "Low Stock Threshold", "Price (Minor)", "Currency"),
                        rows
                );
            }
            case "revenue", "orders" -> {
                var dash = getSellerDashboard(userId, storeId, from, to);
                List<List<Object>> rows = List.of(List.of(
                        store.storeId(),
                        store.name(),
                        from.toString(),
                        to.toString(),
                        dash.totalOrders(),
                        dash.completedOrders(),
                        dash.cancelledOrders(),
                        dash.totalRevenueMinor(),
                        dash.currency()
                ));
                yield xlsxReportBuilder.buildWorkbook(
                        type.equals("revenue") ? "Revenue" : "Orders",
                        List.of("Store ID", "Store Name", "From", "To", "Total Orders", "Completed", "Cancelled", "Revenue (Minor)", "Currency"),
                        rows
                );
            }
            default -> throw invalidTypeError("type", "Must be orders, revenue or inventory.");
        };
    }

    @Transactional(readOnly = true)
    public byte[] exportAdminReport(String type, Instant from, Instant to) {
        validateRange(from, to);
        return switch (type) {
            case "stores" -> {
                List<List<Object>> rows = jdbcTemplate.query("""
                        SELECT id, name, status, delivery_mode, max_delivery_radius_km,
                               base_delivery_fee_minor, per_km_fee_minor, currency
                        FROM stores
                        ORDER BY created_at DESC
                        """, (rs, i) -> List.of(
                        rs.getString("id"),
                        rs.getString("name"),
                        rs.getString("status"),
                        rs.getString("delivery_mode"),
                        rs.getBigDecimal("max_delivery_radius_km"),
                        rs.getLong("base_delivery_fee_minor"),
                        rs.getLong("per_km_fee_minor"),
                        rs.getString("currency")
                ));
                yield xlsxReportBuilder.buildWorkbook(
                        "Stores",
                        List.of("Store ID", "Name", "Status", "Delivery Mode", "Max Radius (km)", "Base Fee (Minor)", "Per-km Fee (Minor)", "Currency"),
                        rows
                );
            }
            case "revenue", "orders" -> {
                var dash = getAdminDashboard(from, to);
                List<List<Object>> rows = List.of(List.of(
                        from.toString(),
                        to.toString(),
                        dash.totalUsers(),
                        dash.totalStores(),
                        dash.activeStores(),
                        dash.suspendedStores(),
                        dash.totalOrders(),
                        dash.totalGmvMinor(),
                        dash.currency()
                ));
                yield xlsxReportBuilder.buildWorkbook(
                        type.equals("revenue") ? "Revenue" : "Orders",
                        List.of("From", "To", "Total Users", "Total Stores", "Active Stores", "Suspended Stores", "Total Orders", "GMV (Minor)", "Currency"),
                        rows
                );
            }
            default -> throw invalidTypeError("type", "Must be stores, orders or revenue.");
        };
    }

    private StoreSnapshot requireSellerStore(String userId, String storeId) {
        if (!storeQueryService.hasActiveStoreAccess(userId, storeId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "not_found", "Store not found.");
        }
        return storeQueryService.findStore(storeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "Store not found."));
    }

    private void validateRange(Instant from, Instant to) {
        if (from == null || to == null || !to.isAfter(from)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "invalid_date_range",
                    "'to' must be strictly after 'from'.",
                    List.of(new FieldErrorItem("to", "Must follow 'from'."))
            );
        }
    }

    private ApiException invalidTypeError(String field, String message) {
        return new ApiException(
                HttpStatus.BAD_REQUEST,
                "invalid_report_type",
                message,
                List.of(new FieldErrorItem(field, message))
        );
    }

    private long countLong(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value != null ? value : 0L;
    }
}
