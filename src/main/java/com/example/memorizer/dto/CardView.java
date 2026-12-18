package com.example.memorizer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/** Данные карточки для отображения. */
@Getter
@AllArgsConstructor
public class CardView {

    private final Long id;
    private final Long deckId;
    private final String deckTitle;
    private final String question;
    private final String answer;
    private final String expectedAnswer;
    private final String typeName;
    private final boolean typed;
    private final List<String> tags;
    private final boolean favorite;
}
