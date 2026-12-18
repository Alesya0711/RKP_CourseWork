package com.example.memorizer.service;

import com.example.memorizer.dto.ActivityRow;
import com.example.memorizer.dto.DailyStat;
import com.example.memorizer.dto.DeckStat;
import com.example.memorizer.dto.JournalRow;
import com.example.memorizer.dto.StatsReport;
import com.example.memorizer.report.ReportData;
import com.example.memorizer.report.ReportSection;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReportServiceTest {

    private final ReportService service =
            new ReportService(Clock.fixed(Instant.parse("2026-11-02T10:30:00Z"), ZoneOffset.UTC));

    private StatsReport report() {
        return StatsReport.builder()
                .from(LocalDate.of(2026, 11, 1)).to(LocalDate.of(2026, 11, 2))
                .deckTitle("Английский")
                .totalReviews(10).correctReviews(8).accuracy(80).sessions(2).activeDays(2)
                .cardsTotal(5).cardsNew(1).cardsLearning(2).cardsReview(2).learnedPercent(40)
                .daily(List.of(new DailyStat(LocalDate.of(2026, 11, 1), "01.11", 6, 5, 83),
                        new DailyStat(LocalDate.of(2026, 11, 2), "02.11", 4, 3, 75)))
                .byDeck(List.of(new DeckStat("Английский", 10, 8, 80)))
                .journal(List.of(new JournalRow(Instant.parse("2026-11-01T09:00:00Z"), "Английский",
                        "Вопрос", "ответ", true, 5)))
                .deckOptions(List.of()).tagOptions(List.of())
                .build();
    }

    @Test
    void userReport_containsSummaryAndThreeSections() {
        ReportData data = service.userReport("anna", report());

        assertThat(data.title()).isEqualTo("Отчёт об успеваемости");
        assertThat(data.meta()).extracting("label").contains("Пользователь", "Период", "Точность");
        assertThat(data.meta()).filteredOn(m -> m.label().equals("Период"))
                .extracting("value").containsExactly("01.11.2026 – 02.11.2026");
        assertThat(data.meta()).filteredOn(m -> m.label().equals("Колода"))
                .extracting("value").containsExactly("Английский");
        assertThat(data.sections()).extracting(ReportSection::title)
                .containsExactly("По дням", "По колодам", "Журнал ответов");
    }

    @Test
    void userReport_journalIsOnlyForExcel() {
        ReportData data = service.userReport("anna", report());

        assertThat(data.sections().get(0).inPdf()).isTrue();
        assertThat(data.sections().get(1).inPdf()).isTrue();
        assertThat(data.sections().get(2).inPdf()).isFalse();
    }

    @Test
    void userReport_formatsRows() {
        ReportData data = service.userReport("anna", report());

        assertThat(data.sections().get(0).rows().get(0)).containsExactly("01.11.2026", 6L, 5L, 83);
        assertThat(data.sections().get(2).rows().get(0).get(0)).isEqualTo("01.11.2026 09:00");
        assertThat(data.sections().get(2).rows().get(0).get(4)).isEqualTo(true);
    }

    @Test
    void activityReport_isLandscapeAndSummarizesTotals() {
        List<ActivityRow> rows = List.of(
                new ActivityRow("anna", "anna@mail.ru", "ROLE_USER", true, 3, 10, 7, 70, 120, 4,
                        LocalDate.of(2026, 11, 2)),
                new ActivityRow("admin", "a@b.c", "ROLE_ADMIN", true, 0, 0, 0, 0, 0, 0, null));

        ReportData data = service.activityReport(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2), rows);

        assertThat(data.landscape()).isTrue();
        assertThat(data.meta()).filteredOn(m -> m.label().equals("Пользователей"))
                .extracting("value").containsExactly("2");
        assertThat(data.meta()).filteredOn(m -> m.label().equals("Из них занимались в периоде"))
                .extracting("value").containsExactly("1");
        assertThat(data.sections().get(0).rows()).hasSize(2);
        assertThat(data.sections().get(0).rows().get(1).get(10)).isEqualTo("");   // нет последнего занятия
    }
}
