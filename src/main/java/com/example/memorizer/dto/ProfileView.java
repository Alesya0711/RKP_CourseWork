package com.example.memorizer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/** Данные профиля для отображения. */
@Getter
@AllArgsConstructor
public class ProfileView {

    private final String username;
    private final String email;
    private final int currentStreak;
    private final int longestStreak;
    private final int xpPoints;
    private final List<AchievementView> achievements;
}
