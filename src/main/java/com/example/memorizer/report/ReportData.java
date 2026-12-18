package com.example.memorizer.report;

import java.util.List;

/** Содержимое отчёта, не зависящее от формата (Excel или PDF). */
public record ReportData(String title, List<MetaLine> meta, List<ReportSection> sections, boolean landscape) {
}
