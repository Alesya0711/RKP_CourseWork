package com.example.memorizer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.io.Serializable;
import java.util.List;

/** Итоги завершённой сессии повторения. */
@Getter
@AllArgsConstructor
public class SessionSummary implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int answered;
    private final int correct;
    private final int xpEarned;
    private final int streak;
    private final List<String> newAchievements;
}
