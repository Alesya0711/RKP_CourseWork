package com.example.memorizer.report;

import java.util.List;

/**
 * Таблица отчёта. В Excel каждая секция становится отдельным листом.
 *
 * @param inPdf включать ли секцию в PDF (длинные журналы выгружаются только в Excel)
 */
public record ReportSection(String title, List<String> headers, List<List<Object>> rows, boolean inPdf) {

    /** Текстовое представление значения ячейки. */
    public static String text(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Boolean b) {
            return b ? "да" : "нет";
        }
        return value.toString();
    }
}
