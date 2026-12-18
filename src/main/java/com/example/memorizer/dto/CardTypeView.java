package com.example.memorizer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Тип карточки в справочнике (с числом карточек этого типа). */
@Getter
@AllArgsConstructor
public class CardTypeView {

    private final Long id;
    private final String name;
    private final long usage;
    private final boolean protectedType;
}
