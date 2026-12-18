package com.example.memorizer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;

/** Пользователь в списке администратора. */
@Getter
@AllArgsConstructor
public class AdminUserView {

    private final Long id;
    private final String username;
    private final String email;
    private final String role;
    private final boolean admin;
    private final boolean active;
    private final int xpPoints;
    private final int streak;
    private final LocalDate lastActivity;
}
