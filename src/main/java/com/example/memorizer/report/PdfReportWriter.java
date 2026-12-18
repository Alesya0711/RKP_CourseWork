package com.example.memorizer.report;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Формирует отчёт в формате PDF с помощью Apache PDFBox.
 * Для русского текста используется встроенный в приложение шрифт DejaVu Sans.
 */
@Component
public class PdfReportWriter {

    private static final float MARGIN = 40f;
    private static final float BODY_SIZE = 9f;
    private static final float ROW_HEIGHT = 16f;
    private static final int MAX_COLUMN_WEIGHT = 28;

    public byte[] write(ReportData data) {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDFont regular = loadFont(document, "/fonts/DejaVuSans.ttf");
            PDFont bold = loadFont(document, "/fonts/DejaVuSans-Bold.ttf");
            PDRectangle pageSize = data.landscape()
                    ? new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth())
                    : PDRectangle.A4;

            try (Canvas canvas = new Canvas(document, pageSize, regular, bold)) {
                canvas.line(data.title(), bold, 15f);
                canvas.gap(6f);
                for (MetaLine meta : data.meta()) {
                    canvas.line(meta.label() + ": " + meta.value(), regular, 10f);
                }
                for (ReportSection section : data.sections()) {
                    if (!section.inPdf()) {
                        continue;
                    }
                    canvas.gap(12f);
                    canvas.ensure(60f);
                    canvas.line(section.title(), bold, 11f);
                    canvas.gap(4f);
                    canvas.table(section);
                }
            }
            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось сформировать PDF-отчёт", e);
        }
    }

    private PDFont loadFont(PDDocument document, String path) throws IOException {
        try (InputStream in = PdfReportWriter.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Не найден шрифт " + path);
            }
            return PDType0Font.load(document, in);
        }
    }

    /** Вспомогательный класс: хранит текущую страницу и позицию, переносит содержимое на новые страницы. */
    private static final class Canvas implements AutoCloseable {

        private final PDDocument document;
        private final PDRectangle pageSize;
        private final PDFont regular;
        private final PDFont bold;
        private PDPageContentStream stream;
        private float y;

        Canvas(PDDocument document, PDRectangle pageSize, PDFont regular, PDFont bold) throws IOException {
            this.document = document;
            this.pageSize = pageSize;
            this.regular = regular;
            this.bold = bold;
            newPage();
        }

        void newPage() throws IOException {
            if (stream != null) {
                stream.close();
            }
            PDPage page = new PDPage(pageSize);
            document.addPage(page);
            stream = new PDPageContentStream(document, page);
            y = pageSize.getHeight() - MARGIN;
        }

        void ensure(float height) throws IOException {
            if (y - height < MARGIN) {
                newPage();
            }
        }

        void gap(float height) {
            y -= height;
        }

        void line(String text, PDFont font, float size) throws IOException {
            ensure(size + 6f);
            draw(fit(text, font, size, pageSize.getWidth() - 2 * MARGIN), font, size, MARGIN, y - size);
            y -= size + 6f;
        }

        void table(ReportSection section) throws IOException {
            List<String> headers = section.headers();
            float available = pageSize.getWidth() - 2 * MARGIN;
            float[] widths = columnWidths(section, available);

            drawRow(headers, widths, available, true);
            for (List<Object> row : section.rows()) {
                if (y - ROW_HEIGHT < MARGIN) {
                    newPage();
                    drawRow(headers, widths, available, true);
                }
                List<String> cells = new ArrayList<>();
                for (Object value : row) {
                    cells.add(ReportSection.text(value));
                }
                drawRow(cells, widths, available, false);
            }
        }

        private void drawRow(List<String> cells, float[] widths, float available, boolean header) throws IOException {
            if (header) {
                stream.setNonStrokingColor(0.9f, 0.9f, 0.9f);
                stream.addRect(MARGIN, y - ROW_HEIGHT, available, ROW_HEIGHT);
                stream.fill();
                stream.setNonStrokingColor(0f, 0f, 0f);
            }
            PDFont font = header ? bold : regular;
            float x = MARGIN;
            for (int i = 0; i < widths.length; i++) {
                String text = i < cells.size() ? cells.get(i) : "";
                draw(fit(text, font, BODY_SIZE, widths[i] - 6f), font, BODY_SIZE, x + 3f, y - ROW_HEIGHT + 5f);
                x += widths[i];
            }
            stream.setStrokingColor(0.75f, 0.75f, 0.75f);
            stream.setLineWidth(0.4f);
            stream.moveTo(MARGIN, y - ROW_HEIGHT);
            stream.lineTo(MARGIN + available, y - ROW_HEIGHT);
            stream.stroke();
            y -= ROW_HEIGHT;
        }

        /** Ширина столбцов пропорциональна длине самого длинного текста в столбце (но не более предела). */
        private float[] columnWidths(ReportSection section, float available) {
            int n = section.headers().size();
            double[] weights = new double[n];
            for (int i = 0; i < n; i++) {
                weights[i] = section.headers().get(i).length();
            }
            for (List<Object> row : section.rows()) {
                for (int i = 0; i < n && i < row.size(); i++) {
                    weights[i] = Math.max(weights[i], ReportSection.text(row.get(i)).length());
                }
            }
            double sum = 0;
            for (int i = 0; i < n; i++) {
                weights[i] = Math.min(Math.max(weights[i], 4), MAX_COLUMN_WEIGHT);
                sum += weights[i];
            }
            float[] widths = new float[n];
            for (int i = 0; i < n; i++) {
                widths[i] = (float) (available * weights[i] / sum);
            }
            return widths;
        }

        private void draw(String text, PDFont font, float size, float x, float baseline) throws IOException {
            stream.beginText();
            stream.setFont(font, size);
            stream.newLineAtOffset(x, baseline);
            stream.showText(text);
            stream.endText();
        }

        /** Подгоняет текст под ширину: убирает управляющие символы и добавляет «…», если не помещается. */
        private String fit(String text, PDFont font, float size, float maxWidth) throws IOException {
            String clean = sanitize(text, font);
            if (width(clean, font, size) <= maxWidth) {
                return clean;
            }
            String cut = clean;
            while (!cut.isEmpty() && width(cut + "…", font, size) > maxWidth) {
                cut = cut.substring(0, cut.length() - 1);
            }
            return cut + "…";
        }

        private float width(String text, PDFont font, float size) throws IOException {
            return font.getStringWidth(text) / 1000f * size;
        }

        /** Заменяет символы, которых нет в шрифте, и управляющие символы. */
        private String sanitize(String text, PDFont font) {
            if (text == null) {
                return "";
            }
            StringBuilder result = new StringBuilder();
            text.codePoints().forEach(cp -> {
                if (cp < 32 || cp == 127) {
                    result.append(' ');
                    return;
                }
                String symbol = new String(Character.toChars(cp));
                try {
                    font.encode(symbol);
                    result.append(symbol);
                } catch (IOException | IllegalArgumentException e) {
                    result.append('?');
                }
            });
            return result.toString();
        }

        @Override
        public void close() throws IOException {
            if (stream != null) {
                stream.close();
            }
        }
    }
}
