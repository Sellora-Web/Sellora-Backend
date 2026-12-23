package com.sellora.modules.report.api;

import com.sellora.common.SecurityUtils;
import com.sellora.modules.report.dto.ReportDtos.SellerDashboardDto;
import com.sellora.modules.report.service.ReportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/seller/stores/{storeId}")
public class SellerReportController {

    private static final MediaType XLSX_MEDIA_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    );

    private final ReportService reportOps;

    public SellerReportController(ReportService reportOps) {
        this.reportOps = reportOps;
    }

    @GetMapping("/dashboard")
    public SellerDashboardDto storeMetrics(
            @PathVariable String storeId,
            @RequestParam Instant from,
            @RequestParam Instant to
    ) {
        return reportOps.getSellerDashboard(SecurityUtils.currentUserId(), storeId, from, to);
    }

    @GetMapping("/reports/export")
    public ResponseEntity<byte[]> downloadStoreXlsx(
            @PathVariable String storeId,
            @RequestParam String type,
            @RequestParam Instant from,
            @RequestParam Instant to
    ) {
        byte[] bytes = reportOps.exportSellerReport(SecurityUtils.currentUserId(), storeId, type, from, to);
        String filename = "sellora-" + storeId + "-" + type + ".xlsx";
        return ResponseEntity.ok()
                .contentType(XLSX_MEDIA_TYPE)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(bytes);
    }
}
