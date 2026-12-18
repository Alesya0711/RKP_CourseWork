package com.example.memorizer.dto;

import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Параметры фильтра статистики: период, колода, тег. Пустые значения означают «без ограничения». */
@Getter
@Setter
public class StatsFilter {

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate to;

    private Long deckId;

    private String tag;
}
