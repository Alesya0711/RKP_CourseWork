package com.example.memorizer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Данные колоды для отображения (собираются в сервисе, чтобы шаблон не обращался к базе). */
@Getter
@AllArgsConstructor
public class DeckView {

    private final Long id;
    private final String title;
    private final String description;
    private final boolean publicDeck;
    private final boolean systemDeck;
    private final String ownerName;
    private final boolean owned;
    private final boolean subscribed;
    private final long cardCount;
}
