package com.example.memorizer.domain.entity;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

/**
 * Составной первичный ключ сущности UserAchievement.
 * Формируется из идентификаторов пользователя и достижения.
 *
 * Реализует Serializable и использует equals() и hashCode()
 * для корректного сравнения ключей.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class UserAchievementId implements Serializable {
    /**
     * Идентификатор пользователя.
     */
    private Long userId;

    /**
     * Идентификатор достижения.
     */
    private Long achievementId;
}
