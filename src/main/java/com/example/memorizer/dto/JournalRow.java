package com.example.memorizer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

/** Строка журнала ответов для отчёта. */
@Getter
@AllArgsConstructor
public class JournalRow {

    private final Instant reviewedAt;
    private final String deckTitle;
    private final String question;
    private final String userInput;
    private final boolean correct;
    private final int qualityGrade;
}
