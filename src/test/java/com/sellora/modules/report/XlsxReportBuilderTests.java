package com.sellora.modules.report;

import com.sellora.modules.report.service.XlsxReportBuilder;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XlsxReportBuilderTests {

    @Test
    void generatesReadableXlsxWorkbook() throws Exception {
        var builder = new XlsxReportBuilder();
        byte[] bytes = builder.buildWorkbook(
                "Inventory",
                List.of("Product ID", "Name", "Stock"),
                List.of(List.of("prd-1", "Bun Bo Hue", 25))
        );
        assertTrue(bytes.length > 0);

        try (var wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            var sheet = wb.getSheet("Inventory");
            assertEquals("Product ID", sheet.getRow(0).getCell(0).getStringCellValue());
            assertEquals("Bun Bo Hue", sheet.getRow(1).getCell(1).getStringCellValue());
            assertEquals(25.0, sheet.getRow(1).getCell(2).getNumericCellValue());
        }
    }
}
