package com.example.memorizer.repository;

import com.example.memorizer.domain.entity.UserAchievement;
import com.example.memorizer.domain.entity.UserAchievementId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Репозиторий для работы с полученными пользователями достижениями.
 * Использует составной первичный ключ UserAchievementId
 * и предоставляет методы поиска и подсчёта достижений.
 */
public interface UserAchievementRepository
        extends JpaRepository<UserAchievement, UserAchievementId> {

    /**
     * Находит все достижения, полученные указанным пользователем.
     *
     * @param userId идентификатор пользователя
     * @return список достижений пользователя
     */
    List<UserAchievement> findByUserId(Long userId);

    /**
     * Подсчитывает количество пользователей, получивших указанное достижение.
     *
     * @param achievementId идентификатор достижения
     * @return количество пользователей, получивших достижение
     */
    long countByAchievementId(Long achievementId);
}