package com.example.memorizer.service;

import com.example.memorizer.dto.ActivityRow;
import com.example.memorizer.dto.DailyStat;
import com.example.memorizer.dto.DeckStat;
import com.example.memorizer.dto.JournalRow;
import com.example.memorizer.dto.StatsReport;
import com.example.memorizer.report.MetaLine;
import com.example.memorizer.report.ReportData;
import com.example.memorizer.report.ReportSection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Сервис формирования данных отчётов на основе статистики приложения.
 * Преобразует результаты статистических запросов в универсальную структуру,
 * которая используется при создании отчётов в форматах Excel и PDF.
 */
@Service
@RequiredArgsConstructor
public class ReportService {

    /** Формат отображения даты без указания времени. */
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    /** Формат отображения даты и времени. */
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    /** Источник текущего времени, используемый для указания даты формирования отчёта. */
    private final Clock clock;

    /**
     * Формирует отчёт об успеваемости конкретного пользователя.
     * Включает общую информацию за выбранный период, ежедневную статистику,
     * показатели по колодам и журнал ответов пользователя.
     *
     * @param username имя пользователя, для которого формируется отчёт
     * @param r объект со статистическими данными пользователя
     * @return подготовленные данные отчёта об успеваемости
     */
    public ReportData userReport(String username, StatsReport r) {
        List<MetaLine> meta = new ArrayList<>();
        meta.add(new MetaLine("Пользователь", username));
        meta.add(new MetaLine("Период", period(r.getFrom(), r.getTo())));
        meta.add(new MetaLine("Колода", r.getDeckTitle() == null ? "все" : r.getDeckTitle()));
        meta.add(new MetaLine("Тег", r.getTag() == null ? "все" : r.getTag()));
        meta.add(new MetaLine("Ответов всего", String.valueOf(r.getTotalReviews())));
        meta.add(new MetaLine("Верных ответов", String.valueOf(r.getCorrectReviews())));
        meta.add(new MetaLine("Точность", r.getAccuracy() + "%"));
        meta.add(new MetaLine("Сессий", String.valueOf(r.getSessions())));
        meta.add(new MetaLine("Дней с занятиями", String.valueOf(r.getActiveDays())));
        meta.add(new MetaLine("Карточек в выборке", String.valueOf(r.getCardsTotal())));
        meta.add(new MetaLine("Новых / изучаются / выучено",
                r.getCardsNew() + " / " + r.getCardsLearning() + " / " + r.getCardsReview()));
        meta.add(new MetaLine("Выучено", r.getLearnedPercent() + "%"));
        meta.add(new MetaLine("Сформирован (UTC)", generated()));

        List<List<Object>> dailyRows = new ArrayList<>();
        for (DailyStat d : r.getDaily()) {
            dailyRows.add(List.of(d.getDate().format(DATE), d.getReviews(), d.getCorrect(), d.getAccuracy()));
        }
        List<List<Object>> deckRows = new ArrayList<>();
        for (DeckStat d : r.getByDeck()) {
            deckRows.add(List.of(d.getDeckTitle(), d.getReviews(), d.getCorrect(), d.getAccuracy()));
        }
        List<List<Object>> journalRows = new ArrayList<>();
        for (JournalRow j : r.getJournal()) {
            journalRows.add(List.of(j.getReviewedAt().atZone(ZoneOffset.UTC).format(DATE_TIME),
                    j.getDeckTitle(), j.getQuestion(), j.getUserInput(), j.isCorrect(), j.getQualityGrade()));
        }

        List<ReportSection> sections = List.of(
                new ReportSection("По дням", List.of("Дата", "Ответов", "Верных", "Точность, %"), dailyRows, true),
                new ReportSection("По колодам", List.of("Колода", "Ответов", "Верных", "Точность, %"), deckRows, true),
                new ReportSection("Журнал ответов",
                        List.of("Дата и время (UTC)", "Колода", "Вопрос", "Ответ пользователя", "Верно", "Оценка"),
                        journalRows, false));
        return new ReportData("Отчёт об успеваемости", meta, sections, false);
    }

    /**
     * Формирует административный отчёт об активности пользователей.
     * Содержит сводные показатели за выбранный период и подробную информацию
     * о занятиях, количестве ответов и активности каждого пользователя.
     *
     * @param from начало отчётного периода
     * @param to окончание отчётного периода
     * @param rows список статистических данных об активности пользователей
     * @return подготовленные данные административного отчёта
     */
    public ReportData activityReport(LocalDate from, LocalDate to, List<ActivityRow> rows) {
        long reviews = rows.stream().mapToLong(ActivityRow::getReviews).sum();
        long sessions = rows.stream().mapToLong(ActivityRow::getSessions).sum();
        long activeUsers = rows.stream().filter(r -> r.getReviews() > 0).count();

        List<MetaLine> meta = List.of(
                new MetaLine("Период", period(from, to)),
                new MetaLine("Пользователей", String.valueOf(rows.size())),
                new MetaLine("Из них занимались в периоде", String.valueOf(activeUsers)),
                new MetaLine("Сессий", String.valueOf(sessions)),
                new MetaLine("Ответов", String.valueOf(reviews)),
                new MetaLine("Сформирован (UTC)", generated()));

        List<List<Object>> data = new ArrayList<>();
        for (ActivityRow r : rows) {
            data.add(List.of(r.getUsername(), r.getEmail(), r.getRole(), r.isActive(),
                    r.getSessions(), r.getReviews(), r.getCorrect(), r.getAccuracy(),
                    r.getXpPoints(), r.getStreak(),
                    r.getLastActivity() == null ? "" : r.getLastActivity().format(DATE)));
        }
        List<ReportSection> sections = List.of(new ReportSection("Активность пользователей",
                List.of("Логин", "E-mail", "Роль", "Активен", "Сессий", "Ответов", "Верных",
                        "Точность, %", "XP", "Серия", "Последнее занятие"), data, true));
        return new ReportData("Отчёт по активности пользователей", meta, sections, true);
    }

    /**
     * Формирует строковое представление отчётного периода.
     *
     * @param from дата начала периода
     * @param to дата окончания периода
     * @return период в формате «дд.мм.гггг – дд.мм.гггг»
     */
    private String period(LocalDate from, LocalDate to) {
        return from.format(DATE) + " – " + to.format(DATE);
    }

    /**
     * Получает дату и время формирования отчёта в часовом поясе UTC.
     *
     * @return дата и время в установленном формате
     */
    private String generated() {
        return clock.instant().atZone(ZoneOffset.UTC).format(DATE_TIME);
    }
}