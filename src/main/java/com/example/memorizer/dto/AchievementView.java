package com.example.memorizer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

/** Достижение для страницы профиля. */
@Getter
@AllArgsConstructor
public class AchievementView {

    private final String title;
    private final String description;
    private final boolean earned;
    private final Instant earnedAt;
}
