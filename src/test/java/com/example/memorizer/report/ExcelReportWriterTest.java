package com.example.memorizer.report;

import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExcelReportWriterTest {

    private final ExcelReportWriter writer = new ExcelReportWriter();

    private ReportData data() {
        List<List<Object>> rows = List.of(
                List.of("01.11.2026", 5L, 4L, 80),
                List.of("02.11.2026", 3L, 3L, 100));
        return new ReportData("Отчёт об успеваемости",
                List.of(new MetaLine("Период", "01.11.2026 – 02.11.2026"), new MetaLine("Точность", "88%")),
                List.of(new ReportSection("По дням", List.of("Дата", "Ответов", "Верных", "Точность, %"), rows, true),
                        new ReportSection("Журнал: ответы/тест?", List.of("Верно"), List.of(List.of(true)), false)),
                false);
    }

    @Test
    void createsSummarySheetAndOneSheetPerSection() throws IOException {
        byte[] bytes = writer.write(data());

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertThat(workbook.getNumberOfSheets()).isEqualTo(3);
            assertThat(workbook.getSheetName(0)).isEqualTo("Сводка");
            assertThat(workbook.getSheetName(1)).isEqualTo("По дням");
            // запрещённые в имени листа символы убраны
            assertThat(workbook.getSheetName(2)).isEqualTo("Журнал ответытест");

            Sheet summary = workbook.getSheetAt(0);
            assertThat(summary.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Отчёт об успеваемости");
            assertThat(summary.getRow(2).getCell(0).getStringCellValue()).isEqualTo("Период");
            assertThat(summary.getRow(3).getCell(1).getStringCellValue()).isEqualTo("88%");
        }
    }

    @Test
    void writesHeadersTextAndNumericCells() throws IOException {
        byte[] bytes = writer.write(data());

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheet("По дням");
            assertThat(sheet.getRow(0).getCell(1).getStringCellValue()).isEqualTo("Ответов");
            assertThat(sheet.getRow(1).getCell(0).getStringCellValue()).isEqualTo("01.11.2026");
            assertThat(sheet.getRow(1).getCell(1).getCellType()).isEqualTo(CellType.NUMERIC);
            assertThat(sheet.getRow(1).getCell(1).getNumericCellValue()).isEqualTo(5.0);
            assertThat(sheet.getRow(2).getCell(3).getNumericCellValue()).isEqualTo(100.0);
        }
    }

    @Test
    void booleanValuesAreWrittenAsYesNo() throws IOException {
        byte[] bytes = writer.write(data());

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheetAt(2);
            assertThat(sheet.getRow(1).getCell(0).getStringCellValue()).isEqualTo("да");
        }
    }
}
