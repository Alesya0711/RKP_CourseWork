package com.example.memorizer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Карточка, показываемая в сессии. Для карточек с вводом ответа поле answer пустое. */
@Getter
@AllArgsConstructor
public class StudyCard {

    private final Long cardId;
    private final String question;
    private final String answer;
    private final boolean typed;
    private final String deckTitle;
    private final int number;
    private final int total;
}
