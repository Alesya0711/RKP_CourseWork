package com.example.memorizer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;

/** Статистика за один день. */
@Getter
@AllArgsConstructor
public class DailyStat {

    private final LocalDate date;
    private final String label;
    private final long reviews;
    private final long correct;
    private final int accuracy;
}
