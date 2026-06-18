package com.example.test_nodo.common.util;

import com.example.test_nodo.exception.AppException;
import com.example.test_nodo.exception.ErrorCode;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class ExcelExportUtils {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int MIN_COLUMN_WIDTH = 12 * 256;
    private static final int MAX_COLUMN_WIDTH = 40 * 256;

    private ExcelExportUtils() {
    }

    public static byte[] export(String sheetName, List<String> headers, List<List<Object>> rows) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(sheetName);
            writeHeader(sheet, headers, createHeaderStyle(workbook));
            writeRows(sheet, rows);
            formatSheet(sheet, headers.size());
            workbook.write(outputStream);
            return outputStream.toByteArray();
        } catch (IOException exception) {
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION);
        }
    }

    private static CellStyle createHeaderStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());

        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private static void writeHeader(Sheet sheet, List<String> headers, CellStyle headerStyle) {
        Row row = sheet.createRow(0);
        for (int columnIndex = 0; columnIndex < headers.size(); columnIndex++) {
            Cell cell = row.createCell(columnIndex);
            cell.setCellValue(headers.get(columnIndex));
            cell.setCellStyle(headerStyle);
        }
    }

    private static void writeRows(Sheet sheet, List<List<Object>> rows) {
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            Row row = sheet.createRow(rowIndex + 1);
            List<Object> values = rows.get(rowIndex);
            for (int columnIndex = 0; columnIndex < values.size(); columnIndex++) {
                writeCell(row.createCell(columnIndex), values.get(columnIndex));
            }
        }
    }

    private static void writeCell(Cell cell, Object value) {
        if (value == null) {
            cell.setBlank();
            return;
        }
        if (value instanceof Number number) {
            cell.setCellValue(number.doubleValue());
            return;
        }
        if (value instanceof LocalDateTime dateTime) {
            cell.setCellValue(DATE_TIME_FORMATTER.format(dateTime));
            return;
        }
        cell.setCellValue(String.valueOf(value));
    }

    private static void formatSheet(Sheet sheet, int columnCount) {
        if (columnCount > 0) {
            sheet.setAutoFilter(new CellRangeAddress(0, 0, 0, columnCount - 1));
        }
        sheet.createFreezePane(0, 1);
        for (int columnIndex = 0; columnIndex < columnCount; columnIndex++) {
            sheet.autoSizeColumn(columnIndex);
            int width = Math.max(sheet.getColumnWidth(columnIndex), MIN_COLUMN_WIDTH);
            sheet.setColumnWidth(columnIndex, Math.min(width, MAX_COLUMN_WIDTH));
        }
    }
}
