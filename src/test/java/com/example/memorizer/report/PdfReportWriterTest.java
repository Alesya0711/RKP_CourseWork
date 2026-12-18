package com.example.memorizer.report;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PdfReportWriterTest {

    private final PdfReportWriter writer = new PdfReportWriter();

    private ReportData data(int rowCount, boolean landscape) {
        List<List<Object>> rows = new ArrayList<>();
        for (int i = 1; i <= rowCount; i++) {
            rows.add(List.of("Строка " + i, (long) i, (long) i / 2, 50));
        }
        return new ReportData("Отчёт об успеваемости",
                List.of(new MetaLine("Период", "01.11.2026 – 02.11.2026")),
                List.of(new ReportSection("Таблица дней", List.of("Дата", "Ответов", "Верных", "Точность, %"), rows, true),
                        new ReportSection("Секция только для Excel", List.of("Колонка"),
                                List.of(List.of("секретное")), false)),
                landscape);
    }

    @Test
    void createsValidPdfWithRussianText() throws IOException {
        byte[] bytes = writer.write(data(5, false));

        assertThat(new String(bytes, 0, 5)).isEqualTo("%PDF-");
        try (PDDocument document = Loader.loadPDF(bytes)) {
            assertThat(document.getNumberOfPages()).isEqualTo(1);
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains("успеваемости");
            assertThat(text).contains("Строка 3");
        }
    }

    @Test
    void longTablesContinueOnNextPages() throws IOException {
        byte[] bytes = writer.write(data(120, false));

        try (PDDocument document = Loader.loadPDF(bytes)) {
            assertThat(document.getNumberOfPages()).isGreaterThan(1);
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains("Строка 120");
        }
    }

    @Test
    void sectionsMarkedAsExcelOnlyAreSkipped() throws IOException {
        byte[] bytes = writer.write(data(3, false));

        try (PDDocument document = Loader.loadPDF(bytes)) {
            String text = new PDFTextStripper().getText(document);
            assertThat(text).doesNotContain("секретное");
        }
    }

    @Test
    void landscapeOrientationIsApplied() throws IOException {
        byte[] bytes = writer.write(data(3, true));

        try (PDDocument document = Loader.loadPDF(bytes)) {
            assertThat(document.getPage(0).getMediaBox().getWidth())
                    .isGreaterThan(document.getPage(0).getMediaBox().getHeight());
        }
    }

    @Test
    void unsupportedCharactersDoNotBreakGeneration() throws IOException {
        List<List<Object>> rows = List.of(List.of("Смайлик \uD83D\uDE00 и текст", 1L));
        ReportData data = new ReportData("Тест", List.of(),
                List.of(new ReportSection("Секция", List.of("Текст", "Число"), rows, true)), false);

        byte[] bytes = writer.write(data);

        assertThat(bytes).isNotEmpty();
    }
}
