package com.example.memorizer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Статистика по одной колоде. */
@Getter
@AllArgsConstructor
public class DeckStat {

    private final String deckTitle;
    private final long reviews;
    private final long correct;
    private final int accuracy;
}
