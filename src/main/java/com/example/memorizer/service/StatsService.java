package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Flashcard;
import com.example.memorizer.domain.entity.SessionLog;
import com.example.memorizer.domain.entity.Tag;
import com.example.memorizer.domain.entity.UserCardProgress;
import com.example.memorizer.domain.enums.CardStatus;
import com.example.memorizer.dto.DailyStat;
import com.example.memorizer.dto.DeckOption;
import com.example.memorizer.dto.DeckStat;
import com.example.memorizer.dto.JournalRow;
import com.example.memorizer.dto.StatsFilter;
import com.example.memorizer.dto.StatsReport;
import com.example.memorizer.repository.SessionLogRepository;
import com.example.memorizer.repository.UserCardProgressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Сервис формирования статистики обучения пользователя за выбранный период.
 * Поддерживает фильтрацию результатов по учебной колоде и тегу,
 * а также подготовку данных для отображения статистики и построения отчётов.
 */
@Service
@RequiredArgsConstructor
public class StatsService {

    /** Максимальная длина периода статистики в днях. */
    static final int MAX_DAYS = 366;

    /** Продолжительность периода по умолчанию в днях. */
    private static final int DEFAULT_DAYS = 30;

    /** Специальный идентификатор для группировки ответов на удалённые карточки. */
    private static final Long DELETED_CARDS_KEY = -1L;

    /** Формат отображения даты в ежедневной статистике. */
    private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("dd.MM");

    /** Репозиторий для получения записей журнала ответов пользователя. */
    private final SessionLogRepository logRepository;

    /** Репозиторий для получения данных о прогрессе изучения карточек. */
    private final UserCardProgressRepository progressRepository;

    /** Источник текущего времени для определения периода статистики. */
    private final Clock clock;

    /**
     * Нормализует параметры фильтра статистики.
     * Если даты не указаны, устанавливает период по умолчанию — последние 30 дней.
     * Исправляет некорректный диапазон дат и ограничивает его максимальной
     * допустимой продолжительностью.
     *
     * @param input исходные параметры фильтра
     * @return нормализованный фильтр с установленными датами и очищенным тегом
     */
    public StatsFilter normalize(StatsFilter input) {
        LocalDate to = input.getTo() == null ? LocalDate.now(clock) : input.getTo();
        LocalDate from = input.getFrom() == null ? to.minusDays(DEFAULT_DAYS - 1L) : input.getFrom();
        if (from.isAfter(to)) {
            from = to;
        }
        if (ChronoUnit.DAYS.between(from, to) >= MAX_DAYS) {
            from = to.minusDays(MAX_DAYS - 1L);
        }
        StatsFilter result = new StatsFilter();
        result.setFrom(from);
        result.setTo(to);
        result.setDeckId(input.getDeckId());
        String tag = input.getTag() == null ? null : input.getTag().trim();
        result.setTag(tag == null || tag.isEmpty() ? null : tag);
        return result;
    }

    /**
     * Формирует полный отчёт о статистике обучения пользователя.
     * Собирает доступные колоды и теги для фильтров, определяет состояние
     * карточек, обрабатывает ответы за выбранный период и рассчитывает
     * ежедневные показатели, статистику по колодам и журнал ответов.
     *
     * @param userId идентификатор пользователя
     * @param rawFilter исходные параметры фильтрации статистики
     * @return отчёт со сводными показателями, статистикой и журналом ответов
     */
    @Transactional(readOnly = true)
    public StatsReport build(Long userId, StatsFilter rawFilter) {
        StatsFilter filter = normalize(rawFilter);
        Instant fromInstant = filter.getFrom().atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant toInstant = filter.getTo().plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<UserCardProgress> allProgress = progressRepository.findAllWithCard(userId);

        // Варианты для выпадающих списков фильтра
        Map<Long, String> decks = new LinkedHashMap<>();
        TreeSet<String> tags = new TreeSet<>();
        for (UserCardProgress p : allProgress) {
            Flashcard card = p.getCard();
            decks.putIfAbsent(card.getDeck().getId(), card.getDeck().getTitle());
            card.getTags().forEach(t -> tags.add(t.getName()));
        }
        List<DeckOption> deckOptions = decks.entrySet().stream()
                .map(e -> new DeckOption(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(DeckOption::getTitle))
                .toList();

        // Состояние карточек (не зависит от периода)
        long cardsNew = 0;
        long cardsLearning = 0;
        long cardsReview = 0;
        for (UserCardProgress p : allProgress) {
            if (!matches(p.getCard(), filter)) {
                continue;
            }
            if (p.getStatus() == CardStatus.NEW) {
                cardsNew++;
            } else if (p.getStatus() == CardStatus.LEARNING) {
                cardsLearning++;
            } else {
                cardsReview++;
            }
        }
        long cardsTotal = cardsNew + cardsLearning + cardsReview;

        // Ответы за период
        List<SessionLog> logs = logRepository.findForReport(userId, fromInstant, toInstant).stream()
                .filter(l -> matches(l.getCard(), filter))
                .toList();

        Map<LocalDate, long[]> daily = new TreeMap<>();
        for (LocalDate d = filter.getFrom(); !d.isAfter(filter.getTo()); d = d.plusDays(1)) {
            daily.put(d, new long[2]);
        }
        Map<Long, long[]> byDeck = new LinkedHashMap<>();
        Map<Long, String> deckTitles = new LinkedHashMap<>();
        List<JournalRow> journal = new java.util.ArrayList<>();
        long correct = 0;

        for (SessionLog log : logs) {
            LocalDate day = log.getReviewedAt().atZone(ZoneOffset.UTC).toLocalDate();
            long[] dayCounters = daily.get(day);
            long[] deckCounters;
            String deckTitle;
            if (log.getCard() == null) {
                deckCounters = byDeck.computeIfAbsent(DELETED_CARDS_KEY, k -> new long[2]);
                deckTitles.putIfAbsent(DELETED_CARDS_KEY, "Удалённые карточки");
                deckTitle = "Удалённые карточки";
            } else {
                Long deckId = log.getCard().getDeck().getId();
                deckCounters = byDeck.computeIfAbsent(deckId, k -> new long[2]);
                deckTitle = log.getCard().getDeck().getTitle();
                deckTitles.putIfAbsent(deckId, deckTitle);
            }
            if (dayCounters != null) {
                dayCounters[0]++;
            }
            deckCounters[0]++;
            if (log.isCorrect()) {
                correct++;
                if (dayCounters != null) {
                    dayCounters[1]++;
                }
                deckCounters[1]++;
            }
            journal.add(new JournalRow(log.getReviewedAt(), deckTitle,
                    log.getCard() == null ? "(карточка удалена)" : log.getCard().getQuestion(),
                    log.getUserInput() == null ? "" : log.getUserInput(),
                    log.isCorrect(), log.getQualityGrade()));
        }

        List<DailyStat> dailyStats = daily.entrySet().stream()
                .map(e -> new DailyStat(e.getKey(), e.getKey().format(DAY_LABEL),
                        e.getValue()[0], e.getValue()[1], percent(e.getValue()[1], e.getValue()[0])))
                .toList();
        List<DeckStat> deckStats = byDeck.entrySet().stream()
                .map(e -> new DeckStat(deckTitles.get(e.getKey()), e.getValue()[0], e.getValue()[1],
                        percent(e.getValue()[1], e.getValue()[0])))
                .sorted(Comparator.comparingLong(DeckStat::getReviews).reversed())
                .toList();

        long sessions = logs.stream().map(l -> l.getSession().getId()).distinct().count();
        long activeDays = dailyStats.stream().filter(d -> d.getReviews() > 0).count();
        String selectedDeckTitle = filter.getDeckId() == null ? null : decks.get(filter.getDeckId());

        return StatsReport.builder()
                .from(filter.getFrom()).to(filter.getTo())
                .deckId(filter.getDeckId()).deckTitle(selectedDeckTitle).tag(filter.getTag())
                .totalReviews(logs.size()).correctReviews(correct).accuracy(percent(correct, logs.size()))
                .sessions(sessions).activeDays(activeDays)
                .cardsTotal(cardsTotal).cardsNew(cardsNew).cardsLearning(cardsLearning).cardsReview(cardsReview)
                .learnedPercent(percent(cardsReview, cardsTotal))
                .daily(dailyStats).byDeck(deckStats).journal(journal)
                .deckOptions(deckOptions).tagOptions(List.copyOf(tags))
                .build();
    }

    /**
     * Проверяет, соответствует ли карточка заданным параметрам фильтрации.
     * Ответы на удалённые карточки учитываются только при отсутствии фильтра
     * по колоде и тегу.
     *
     * @param card карточка, для которой выполняется проверка
     * @param filter параметры фильтрации статистики
     * @return true, если карточка соответствует фильтру, иначе false
     */
    private boolean matches(Flashcard card, StatsFilter filter) {
        boolean filtered = filter.getDeckId() != null || filter.getTag() != null;
        if (card == null) {
            return !filtered;
        }
        if (filter.getDeckId() != null && !filter.getDeckId().equals(card.getDeck().getId())) {
            return false;
        }
        if (filter.getTag() == null) {
            return true;
        }
        for (Tag tag : card.getTags()) {
            if (tag.getName().equals(filter.getTag())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Вычисляет процентное соотношение части от общего количества.
     *
     * @param part количество элементов, составляющих часть от общего числа
     * @param total общее количество элементов
     * @return процентное значение, округлённое до целого числа;
     *         если общее количество равно нулю, возвращается 0
     */
    static int percent(long part, long total) {
        return total == 0 ? 0 : (int) Math.round(part * 100.0 / total);
    }
}