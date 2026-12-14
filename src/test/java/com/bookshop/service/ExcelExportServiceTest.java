package com.bookshop.service;

import com.bookshop.entity.Order;
import com.bookshop.entity.OrderStatus;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExcelExportServiceTest {

    private final ExcelExportService excelExportService = new ExcelExportService();

    @Test
    void exportsOrderRowsAndRevenueSummaryAsAnXlsxWorkbook() throws Exception {
        Order order = new Order();
        order.setId(12L);
        order.setFullname("Reader");
        order.setOrderDate(LocalDateTime.of(2026, 12, 14, 12, 30));
        order.setAddress("Hanoi");
        order.setTotalAmount(250.0);
        order.setStatus(OrderStatus.COMPLETED);

        byte[] report = excelExportService.exportRevenueReport(List.of(order), 250.0);
        assertTrue(report.length > 0);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(report))) {
            var sheet = workbook.getSheet("Doanh thu");
            assertNotNull(sheet);
            assertEquals("Mã đơn hàng", sheet.getRow(3).getCell(1).getStringCellValue());
            assertEquals("DH012", sheet.getRow(4).getCell(1).getStringCellValue());
            assertEquals("Reader", sheet.getRow(4).getCell(2).getStringCellValue());
            assertEquals(250.0, sheet.getRow(4).getCell(5).getNumericCellValue());
            assertEquals("Đã giao", sheet.getRow(4).getCell(6).getStringCellValue());
            assertEquals(250.0, sheet.getRow(5).getCell(5).getNumericCellValue());
        }
    }

    @Test
    void exportsAnEmptyReportWithoutFailing() throws Exception {
        byte[] report = excelExportService.exportRevenueReport(null, 0.0);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(report))) {
            assertEquals("Doanh thu", workbook.getSheetAt(0).getSheetName());
            assertEquals(0.0, workbook.getSheetAt(0).getRow(4).getCell(5).getNumericCellValue());
        }
    }
}
