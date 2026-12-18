package com.example.memorizer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Сколько карточек доступно для повторения сейчас. */
@Getter
@AllArgsConstructor
public class StudyOverview {

    private final long dueCount;
    private final long newCount;
}
