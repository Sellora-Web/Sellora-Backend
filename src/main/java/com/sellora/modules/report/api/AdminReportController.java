package com.sellora.modules.report.api;

import com.sellora.modules.report.dto.ReportDtos.AdminDashboardDto;
import com.sellora.modules.report.service.ReportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminReportController {

    private static final MediaType XLSX_MEDIA_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    );

    private final ReportService reportOps;

    public AdminReportController(ReportService reportOps) {
        this.reportOps = reportOps;
    }

    @GetMapping("/dashboard")
    public AdminDashboardDto platformMetrics(
            @RequestParam Instant from,
            @RequestParam Instant to
    ) {
        return reportOps.getAdminDashboard(from, to);
    }

    @GetMapping("/reports/export")
    public ResponseEntity<byte[]> downloadPlatformXlsx(
            @RequestParam String type,
            @RequestParam Instant from,
            @RequestParam Instant to
    ) {
        byte[] bytes = reportOps.exportAdminReport(type, from, to);
        String filename = "sellora-admin-" + type + ".xlsx";
        return ResponseEntity.ok()
                .contentType(XLSX_MEDIA_TYPE)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(bytes);
    }
}
