package com.example.memorizer.domain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

/**
 * Связь между пользователем и полученным им достижением.
 * Для идентификации записи используется составной ключ,
 * включающий идентификаторы пользователя и достижения.
 */
@Entity
@Table(name = "user_achievements")
@IdClass(UserAchievementId.class)
@Getter
@Setter
@NoArgsConstructor
public class UserAchievement {

    /**
     * Идентификатор пользователя, получившего достижение.
     * Является частью составного первичного ключа.
     */
    @Id
    @Column(name = "user_id")
    private Long userId;

    /**
     * Идентификатор полученного достижения.
     * Является частью составного первичного ключа.
     */
    @Id
    @Column(name = "achievement_id")
    private Long achievementId;

    /**
     * Дата и время получения достижения.
     * Автоматически устанавливается Hibernate при создании записи
     * и не изменяется после сохранения.
     */
    @CreationTimestamp
    @Column(name = "earned_at", nullable = false, updatable = false)
    private Instant earnedAt;

    /**
     * Создаёт запись о получении достижения пользователем.
     *
     * @param userId идентификатор пользователя
     * @param achievementId идентификатор полученного достижения
     */
    public UserAchievement(Long userId, Long achievementId) {
        this.userId = userId;
        this.achievementId = achievementId;
    }
}
