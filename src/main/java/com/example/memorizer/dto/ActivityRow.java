package com.example.memorizer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;

/** Строка отчёта администратора об активности пользователя. */
@Getter
@AllArgsConstructor
public class ActivityRow {

    private final String username;
    private final String email;
    private final String role;
    private final boolean active;
    private final long sessions;
    private final long reviews;
    private final long correct;
    private final int accuracy;
    private final int xpPoints;
    private final int streak;
    private final LocalDate lastActivity;
}
