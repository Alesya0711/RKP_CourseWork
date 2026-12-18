package com.example.memorizer.repository;

import com.example.memorizer.domain.entity.UserFavorite;
import com.example.memorizer.domain.entity.UserFavoriteId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Репозиторий для работы с избранными учебными карточками пользователей.
 * Использует составной первичный ключ UserFavoriteId и предоставляет
 * методы поиска сохранённых пользователями карточек.
 */
public interface UserFavoriteRepository extends JpaRepository<UserFavorite, UserFavoriteId> {

    /**
     * Находит все карточки, добавленные указанным пользователем в избранное.
     *
     * @param userId идентификатор пользователя
     * @return список избранных карточек пользователя
     */
    List<UserFavorite> findByUserId(Long userId);
}