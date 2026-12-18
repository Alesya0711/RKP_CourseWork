package com.example.memorizer.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.util.List;

/** Результаты статистики пользователя за период с учётом фильтра. */
@Getter
@Builder
public class StatsReport {

    private final LocalDate from;
    private final LocalDate to;
    private final Long deckId;
    private final String deckTitle;
    private final String tag;

    private final long totalReviews;
    private final long correctReviews;
    private final int accuracy;
    private final long sessions;
    private final long activeDays;

    private final long cardsTotal;
    private final long cardsNew;
    private final long cardsLearning;
    private final long cardsReview;
    private final int learnedPercent;

    private final List<DailyStat> daily;
    private final List<DeckStat> byDeck;
    private final List<JournalRow> journal;
    private final List<DeckOption> deckOptions;
    private final List<String> tagOptions;
}
