package com.example.memorizer.report;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Формирует отчёт в формате Excel (.xlsx) с помощью Apache POI. */
@Component
public class ExcelReportWriter {

    private static final String SUMMARY_SHEET = "Сводка";

    public byte[] write(ReportData data) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Font boldFont = workbook.createFont();
            boldFont.setBold(true);
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);

            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setFont(titleFont);
            CellStyle boldStyle = workbook.createCellStyle();
            boldStyle.setFont(boldFont);
            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(boldFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);

            writeSummary(workbook.createSheet(SUMMARY_SHEET), data, titleStyle, boldStyle);

            Set<String> usedNames = new HashSet<>();
            usedNames.add(SUMMARY_SHEET);
            for (ReportSection section : data.sections()) {
                Sheet sheet = workbook.createSheet(uniqueName(section.title(), usedNames));
                writeSection(sheet, section, headerStyle);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось сформировать Excel-отчёт", e);
        }
    }

    private void writeSummary(Sheet sheet, ReportData data, CellStyle titleStyle, CellStyle boldStyle) {
        Cell title = sheet.createRow(0).createCell(0);
        title.setCellValue(data.title());
        title.setCellStyle(titleStyle);

        int rowIndex = 2;
        for (MetaLine line : data.meta()) {
            Row row = sheet.createRow(rowIndex++);
            Cell label = row.createCell(0);
            label.setCellValue(line.label());
            label.setCellStyle(boldStyle);
            row.createCell(1).setCellValue(line.value());
        }
        sheet.setColumnWidth(0, 36 * 256);
        sheet.setColumnWidth(1, 50 * 256);
    }

    private void writeSection(Sheet sheet, ReportSection section, CellStyle headerStyle) {
        List<String> headers = section.headers();
        int[] widths = new int[headers.size()];

        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < headers.size(); i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers.get(i));
            cell.setCellStyle(headerStyle);
            widths[i] = headers.get(i).length();
        }

        int rowIndex = 1;
        for (List<Object> values : section.rows()) {
            Row row = sheet.createRow(rowIndex++);
            for (int i = 0; i < values.size(); i++) {
                Object value = values.get(i);
                Cell cell = row.createCell(i);
                if (value instanceof Number number) {
                    cell.setCellValue(number.doubleValue());
                    widths[i] = Math.max(widths[i], String.valueOf(value).length());
                } else {
                    String text = ReportSection.text(value);
                    cell.setCellValue(text);
                    widths[i] = Math.max(widths[i], text.length());
                }
            }
        }

        for (int i = 0; i < widths.length; i++) {
            sheet.setColumnWidth(i, Math.min(60, Math.max(10, widths[i] + 2)) * 256);
        }
        sheet.createFreezePane(0, 1);
        if (!headers.isEmpty()) {
            sheet.setAutoFilter(new CellRangeAddress(0, 0, 0, headers.size() - 1));
        }
    }

    /** Имя листа Excel: до 31 символа, без символов []:*?/\, уникальное в книге. */
    private String uniqueName(String title, Set<String> used) {
        String base = title.replaceAll("[\\[\\]:*?/\\\\]", "").trim();
        if (base.isEmpty()) {
            base = "Лист";
        }
        if (base.length() > 31) {
            base = base.substring(0, 31);
        }
        String name = base;
        int suffix = 2;
        while (!used.add(name)) {
            String tail = " " + suffix++;
            name = base.substring(0, Math.min(base.length(), 31 - tail.length())) + tail;
        }
        return name;
    }
}
