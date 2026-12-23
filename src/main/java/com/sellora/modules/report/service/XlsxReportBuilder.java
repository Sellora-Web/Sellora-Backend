package com.sellora.modules.report.service;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

/**
 * Builds clean .xlsx binary payloads using Apache POI XSSFWorkbook.
 */
@Component
public class XlsxReportBuilder {

    public byte[] buildWorkbook(String sheetName, List<String> headers, List<List<Object>> rows) {
        try (var workbook = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(sheetName);
            Row headerRow = sheet.createRow(0);
            for (int c = 0; c < headers.size(); c++) {
                headerRow.createCell(c).setCellValue(headers.get(c));
            }
            for (int r = 0; r < rows.size(); r++) {
                Row dataRow = sheet.createRow(r + 1);
                List<Object> rowValues = rows.get(r);
                for (int c = 0; c < rowValues.size(); c++) {
                    Object value = rowValues.get(c);
                    var cell = dataRow.createCell(c);
                    if (value == null) {
                        cell.setCellValue("");
                    } else if (value instanceof Number num) {
                        cell.setCellValue(num.doubleValue());
                    } else if (value instanceof Boolean b) {
                        cell.setCellValue(b);
                    } else {
                        cell.setCellValue(String.valueOf(value));
                    }
                }
            }
            for (int c = 0; c < headers.size(); c++) {
                sheet.autoSizeColumn(c);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to generate XLSX report", ex);
        }
    }
}
