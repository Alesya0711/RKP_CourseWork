package com.example.memorizer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Колода для выпадающего списка фильтра. */
@Getter
@AllArgsConstructor
public class DeckOption {

    private final Long id;
    private final String title;
}
