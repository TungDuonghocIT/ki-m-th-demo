package com.bookshop.service;

import com.bookshop.entity.Order;
import com.bookshop.entity.OrderStatus;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Generates the BOOKSHOP revenue and orders report in .xlsx format via Apache POI.
 */
@Service
public class ExcelExportService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public byte[] exportRevenueReport(List<Order> orders, double actualRevenue) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Doanh thu");

            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setFont(titleFont);
            titleStyle.setAlignment(HorizontalAlignment.CENTER);

            Font boldFont = workbook.createFont();
            boldFont.setBold(true);

            CellStyle subtitleStyle = workbook.createCellStyle();
            subtitleStyle.setFont(boldFont);
            subtitleStyle.setAlignment(HorizontalAlignment.CENTER);

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            applyBorders(headerStyle);

            CellStyle cellStyle = workbook.createCellStyle();
            applyBorders(cellStyle);

            DataFormat dataFormat = workbook.createDataFormat();
            CellStyle currencyStyle = workbook.createCellStyle();
            currencyStyle.cloneStyleFrom(cellStyle);
            currencyStyle.setDataFormat(dataFormat.getFormat("#,##0"));
            currencyStyle.setAlignment(HorizontalAlignment.RIGHT);

            CellStyle totalLabelStyle = workbook.createCellStyle();
            totalLabelStyle.setFont(boldFont);
            totalLabelStyle.setAlignment(HorizontalAlignment.CENTER);
            applyBorders(totalLabelStyle);

            CellStyle totalValueStyle = workbook.createCellStyle();
            totalValueStyle.cloneStyleFrom(currencyStyle);
            totalValueStyle.setFont(boldFont);

            // Row 0: Title
            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("BÁO CÁO DOANH THU & ĐƠN HÀNG - HỆ THỐNG BOOKSHOP");
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 6));

            // Row 1: Timestamp
            Row timeRow = sheet.createRow(1);
            Cell timeCell = timeRow.createCell(0);
            timeCell.setCellValue("Thời gian xuất: " + LocalDateTime.now().format(DATE_FORMATTER));
            timeCell.setCellStyle(subtitleStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 6));

            // Row 3: Table headers (7 columns)
            String[] headers = {
                    "STT", "Mã đơn hàng", "Khách hàng", "Ngày đặt",
                    "Địa chỉ giao hàng", "Tổng tiền (VNĐ)", "Trạng thái"
            };
            Row headerRow = sheet.createRow(3);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // Data rows
            int rowIdx = 4;
            int stt = 1;
            if (orders != null) {
                for (Order order : orders) {
                    Row row = sheet.createRow(rowIdx++);
                    createTextCell(row, 0, String.valueOf(stt++), cellStyle);
                    createTextCell(row, 1, String.format("DH%03d", order.getId()), cellStyle);
                    createTextCell(row, 2, order.getFullname() != null ? order.getFullname() : "", cellStyle);
                    createTextCell(row, 3,
                            order.getOrderDate() != null ? order.getOrderDate().format(DATE_FORMATTER) : "",
                            cellStyle);
                    createTextCell(row, 4, order.getAddress() != null ? order.getAddress() : "", cellStyle);

                    Cell amountCell = row.createCell(5);
                    amountCell.setCellValue(order.getTotalAmount() != null ? order.getTotalAmount() : 0.0);
                    amountCell.setCellStyle(currencyStyle);

                    OrderStatus status = order.getStatus() != null ? order.getStatus() : OrderStatus.PENDING;
                    createTextCell(row, 6, status.getDisplayName(), cellStyle);
                }
            }

            // Summary row
            Row summaryRow = sheet.createRow(rowIdx);
            for (int c = 0; c <= 4; c++) {
                Cell cCell = summaryRow.createCell(c);
                if (c == 0) {
                    cCell.setCellValue("Tổng doanh thu thực tế (đã trừ đơn hủy)");
                }
                cCell.setCellStyle(totalLabelStyle);
            }
            sheet.addMergedRegion(new CellRangeAddress(rowIdx, rowIdx, 0, 4));

            Cell totalAmountCell = summaryRow.createCell(5);
            totalAmountCell.setCellValue(actualRevenue);
            totalAmountCell.setCellStyle(totalValueStyle);

            Cell trailingCell = summaryRow.createCell(6);
            trailingCell.setCellValue("");
            trailingCell.setCellStyle(cellStyle);

            int[] colWidths = {1800, 3800, 5800, 4800, 8500, 4800, 4000};
            for (int i = 0; i < colWidths.length; i++) {
                sheet.setColumnWidth(i, colWidths[i]);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Lỗi khi tạo tệp báo cáo Excel: " + ex.getMessage(), ex);
        }
    }

    private void createTextCell(Row row, int col, String value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private void applyBorders(CellStyle style) {
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }
}
